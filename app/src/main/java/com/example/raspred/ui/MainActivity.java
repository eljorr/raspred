package com.example.raspred.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.appcompat.app.AppCompatDelegate;

import com.example.raspred.App;
import com.example.raspred.R;
import com.example.raspred.data.AppDatabase;
import com.example.raspred.data.Record;
import com.example.raspred.io.ImportHelper;
import com.example.raspred.data.Status;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private App app;
    private AppDatabase db;
    private RecyclerView list;
    private SimpleAdapter adapter;
    private List<Record> records = new ArrayList<>();
    private final java.text.DateFormat df = new java.text.SimpleDateFormat("dd.MM.yyyy",
            java.util.Locale.getDefault());
    private List<Status> statuses = new ArrayList<>();


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        setTitle("Распределения");

        app = (App) getApplication();
        db = AppDatabase.get(this);
        app.io.execute(() -> {
            if (db.statusDao().count() == 0) {
                String[] names = {"Запрос стоимости", "Передан СВ", "Заказана замена",
                        "Отправлен на РЦ", "Наклеена бирка", "Завершен"};
                String[] cols = {"#F97316", "#2563EB", "#D97706", "#7C3AED", "#0D9488", "#64748B"};
                for (int i = 0; i < names.length; i++) {
                    Status s = new Status(names[i], android.graphics.Color.parseColor(cols[i]));
                    s.pos = i;
                    db.statusDao().insert(s);
                }
            }
        });


        list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));

        adapter = new SimpleAdapter(this, new SimpleAdapter.Binder() {
            @Override
            public int count() {
                return records.size();
            }

            @Override
            public void bind(SimpleAdapter.VH h, int pos) {
                Record r = records.get(pos);

                h.stripe.setVisibility(View.VISIBLE);
                h.badge.setVisibility(View.VISIBLE);
                int color = colorFor(r.status);
                h.stripe.setBackgroundColor(color);
                h.badge.setText(r.status == null ? "" : r.status);
                android.graphics.drawable.GradientDrawable bgd =
                        new android.graphics.drawable.GradientDrawable();
                bgd.setColor(color);
                bgd.setCornerRadius(10 * getResources().getDisplayMetrics().density);
                h.badge.setBackground(bgd);

                String title = r.storeName == null ? "" : r.storeName;
                if (r.storeAddress != null && !r.storeAddress.isEmpty())
                    title += " · " + r.storeAddress;
                h.tvTitle.setText(title);

                StringBuilder sb = new StringBuilder();
                sb.append(r.tmcCode == null ? "" : r.tmcCode);
                if (r.tmcName != null && !r.tmcName.isEmpty()) sb.append(" ").append(r.tmcName);
                if (r.defect != null && !r.defect.isEmpty()) sb.append("\nДефект: ").append(r.defect);
                if (r.supervisor != null && !r.supervisor.isEmpty()) sb.append("\nСВ: ").append(r.supervisor);
                if (r.fixedDate != 0)
                    sb.append("\nДата фиксации: ").append(df.format(new java.util.Date(r.fixedDate)));
                h.tvSub.setText(sb.toString());
            }
        });

        adapter.setOnClick(pos -> {
            Intent i = new Intent(this, RecordEditActivity.class);
            i.putExtra("id", records.get(pos).id);
            startActivity(i);
        });
        adapter.setOnLongClick(pos -> {
            Record rec = records.get(pos);
            new AlertDialog.Builder(this)
                    .setTitle(rec.storeName)
                    .setItems(new CharSequence[]{"Редактировать", "Удалить", "Завершить"}, (d, which) -> {
                        if (which == 0) {
                            Intent i = new Intent(this, RecordEditActivity.class);
                            i.putExtra("id", rec.id);
                            startActivity(i);
                        } else if (which == 1) {
                            new AlertDialog.Builder(this)
                                    .setTitle("Удалить запись?")
                                    .setPositiveButton("Удалить", (d2, w2) ->
                                            app.io.execute(() -> {
                                                db.recordDao().delete(rec);
                                                runOnUiThread(this::reload);
                                            }))
                                    .setNegativeButton("Отмена", null)
                                    .show();
                        } else {
                            rec.status = "Завершен";
                            app.io.execute(() -> {
                                db.recordDao().update(rec);
                                runOnUiThread(this::reload);
                            });
                        }
                    })
                    .show();
        });
        list.setAdapter(adapter);

        findViewById(R.id.fab).setOnClickListener(v ->
                startActivity(new Intent(this, RecordEditActivity.class)));

        reload();
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }
    private int colorFor(String s) {
        for (Status st : statuses)
            if (s != null && st.name != null && st.name.equals(s)) return st.color;
        return androidx.core.content.ContextCompat.getColor(this, R.color.status_default);
    }

    private void reload() {
        app.io.execute(() -> {
            List<Record> rs = db.recordDao().all();
            List<Status> st = db.statusDao().all();
            java.util.Collections.sort(rs, (a, b) -> {
                boolean ac = "Завершен".equals(a.status);
                boolean bc = "Завершен".equals(b.status);
                if (ac != bc) return ac ? 1 : -1;              // активные сверху
                if (ac) return Long.compare(a.date, b.date);   // завершённые: от ранних к поздним
                return Long.compare(b.date, a.date);           // активные: свежие выше
            });
            runOnUiThread(() -> {
                records = rs;
                statuses = st;
                adapter.notifyDataSetChanged();
            });
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.miStores) {
            startActivity(new Intent(this, StoresActivity.class));
            return true;
        }
        if (id == R.id.miSupervisors) {
            startActivity(new Intent(this, SupervisorsActivity.class));
            return true;
        }
        if (id == R.id.miTmc) {
            startActivity(new Intent(this, TmcActivity.class));
            return true;
        }
        if (id == R.id.miImport) {
            chooseImport();
            return true;
        }
        if (id == R.id.miStatuses) {
            startActivity(new Intent(this, StatusActivity.class));
            return true;
        }
        if (id == R.id.miTheme) {
            boolean dark = getSharedPreferences("app", MODE_PRIVATE)
                    .getBoolean("dark_theme", false);
            getSharedPreferences("app", MODE_PRIVATE).edit()
                    .putBoolean("dark_theme", !dark).apply();
            AppCompatDelegate.setDefaultNightMode(!dark
                    ? AppCompatDelegate.MODE_NIGHT_YES
                    : AppCompatDelegate.MODE_NIGHT_NO);
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    private void chooseImport() {
        final String[] names = {"Магазины", "Супервайзеры", "ТМЦ"};
        new AlertDialog.Builder(this)
                .setTitle("Что импортируем?")
                .setItems(names, (d, w) -> requestImport(
                        w == 0 ? ImportHelper.TARGET_STORES :
                        w == 1 ? ImportHelper.TARGET_SUPERVISORS : ImportHelper.TARGET_TMC))
                .show();
    }

    private void requestImport(int code) {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        try {
            startActivityForResult(Intent.createChooser(i, "Выберите файл"), code);
        } catch (Exception e) {
            Toast.makeText(this, "Нет файлового менеджера", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        try {
            InputStream is = getContentResolver().openInputStream(data.getData());
            List<List<String>> rows = ImportHelper.parse(is, data.getData().toString());
            app.io.execute(() -> {
                final int n = ImportHelper.importRows(db, rows, requestCode);
                runOnUiThread(() -> Toast.makeText(this, "Загружено строк: " + n, Toast.LENGTH_SHORT).show());
            });
        } catch (Exception e) {
            Toast.makeText(this, "Ошибка чтения файла: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}
