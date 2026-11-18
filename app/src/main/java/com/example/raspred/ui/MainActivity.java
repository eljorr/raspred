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

import com.example.raspred.App;
import com.example.raspred.R;
import com.example.raspred.data.AppDatabase;
import com.example.raspred.data.Record;
import com.example.raspred.data.Status;
import com.example.raspred.data.Store;
import com.example.raspred.data.Photo;

import java.util.ArrayList;
import java.util.List;
import java.io.File;

public class MainActivity extends AppCompatActivity {

    private App app;
    private AppDatabase db;
    private RecyclerView list;
    private GroupedAdapter adapter;
    private boolean doneExpanded = false;
    private final List<Object> rows = new ArrayList<>();
    private List<Status> statuses = new ArrayList<>();
    private final java.text.DecimalFormat amountFmt =
            new java.text.DecimalFormat("#,##0.00");
    private final java.text.DateFormat df = new java.text.SimpleDateFormat("dd.MM.yyyy",
            java.util.Locale.getDefault());

    private static class Section {
        final String storeName;
        final String title;
        Section(String storeName, String title) {
            this.storeName = storeName;
            this.title = title;
        }
    }
    private static class Toggle {
        final int count;
        Toggle(int count) {
            this.count = count;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        setTitle("Распреды");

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
            // «Завершен» обязан существовать всегда: если исчез — воссоздаём
            boolean hasFinal = false;
            for (Status s : db.statusDao().all()) {
                if ("Завершен".equals(s.name)) {
                    hasFinal = true;
                    break;
                }
            }
            if (!hasFinal) {
                Status s = new Status("Завершен",
                        android.graphics.Color.parseColor("#64748B"));
                s.pos = db.statusDao().count();
                db.statusDao().insert(s);
            }
        });


        list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));

        adapter = new GroupedAdapter(this, new GroupedAdapter.Binder() {
            @Override
            public int count() {
                return rows.size();
            }

            @Override
            public boolean isSection(int pos) {
                return rows.get(pos) instanceof Section;
            }

            @Override
            public void bindSection(GroupedAdapter.SectionVH h, int pos) {
                h.tvSection.setText(((Section) rows.get(pos)).title);
            }
            @Override
            public boolean isToggle(int pos) {
                return rows.get(pos) instanceof Toggle;
            }

            @Override
            public void bindToggle(GroupedAdapter.ToggleVH h, int pos) {
                Toggle t = (Toggle) rows.get(pos);
                h.tvToggle.setText(doneExpanded
                        ? "Скрыть завершённые"
                        : "Завершённые (" + t.count + ")");
            }


            @Override
            public void bindRecord(GroupedAdapter.RecordVH h, int pos) {
                Record r = (Record) rows.get(pos);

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

                String title = r.tmcCode == null ? "" : r.tmcCode;
                if (r.tmcName != null && !r.tmcName.isEmpty()) title += " · " + r.tmcName;
                h.tvTitle.setText(title);

                StringBuilder sb = new StringBuilder();
                if (r.defect != null && !r.defect.isEmpty())
                    sb.append("Дефект: ").append(r.defect);
                if (r.supervisor != null && !r.supervisor.isEmpty())
                    sb.append(sb.length() == 0 ? "" : "\n")
                            .append("СВ: ").append(r.supervisor);
                if (r.damage != null && r.damage != 0) {
                    if (sb.length() > 0) sb.append("\n");
                    sb.append("Ущерб: ").append(amountFmt.format(r.damage));
                }
                if (r.fixedDate != 0) {
                    if (sb.length() > 0) sb.append("\n");
                    sb.append("Дата фиксации: ")
                            .append(df.format(new java.util.Date(r.fixedDate)));
                }
                if (r.internalNo != null && !r.internalNo.isEmpty()) {
                    if (sb.length() > 0) sb.append("\n");
                    sb.append("Внутренний №: ").append(r.internalNo);
                }
                if (r.docDate != 0) {
                    if (sb.length() > 0) sb.append("\n");
                    sb.append("Дата документа: ")
                            .append(df.format(new java.util.Date(r.docDate)));
                }
                h.tvSub.setText(sb.toString());
            }
        });

        adapter.setOnRecordClick(pos -> {
            Record r = (Record) rows.get(pos);
            Intent i = new Intent(this, RecordEditActivity.class);
            i.putExtra("id", r.id);
            startActivity(i);
        });

        adapter.setOnSectionClick(pos -> {
            final String name = ((Section) rows.get(pos)).storeName;
            app.io.execute(() -> {
                Store s = db.storeDao().byName(name);
                if (s == null) return;
                runOnUiThread(() -> {
                    Intent i = new Intent(this, StoreCardActivity.class);
                    i.putExtra("id", s.id);
                    startActivity(i);
                });
            });
        });
        adapter.setOnToggleClick(pos -> {
            doneExpanded = !doneExpanded;
            reload();
        });


        adapter.setOnRecordLongClick(pos -> {
            Record rec = (Record) rows.get(pos);
            new AlertDialog.Builder(this)
                    .setTitle(rec.storeName)
                    .setItems(new CharSequence[]{"Редактировать", "Сменить статус", "Удалить"},
                            (d, which) -> {
                                if (which == 0) {
                                    Intent i = new Intent(this, RecordEditActivity.class);
                                    i.putExtra("id", rec.id);
                                    startActivity(i);
                                } else if (which == 1) {
                                    showStatusPicker(rec);
                                } else {
                                    new AlertDialog.Builder(this)
                                            .setTitle("Удалить запись?")
                                            .setPositiveButton("Удалить", (d2, w2) ->
                                                    app.io.execute(() -> {
                                                        List<Photo> ph = db.photoDao().byRecord(rec.id);
                                                        for (Photo p : ph) new File(p.path).delete();
                                                        db.photoDao().deleteByRecord(rec.id);
                                                        db.recordDao().delete(rec);
                                                        runOnUiThread(this::reload);
                                                    }))
                                            .setNegativeButton("Отмена", null)
                                            .show();
                                }
                            })
                    .show();
        });

        adapter.setOnBadgeClick(pos -> showStatusPicker((Record) rows.get(pos)));

        list.setAdapter(adapter);

        findViewById(R.id.fab).setOnClickListener(v ->
                startActivity(new Intent(this, RecordEditActivity.class)));

        reload();
    }

    private void showStatusPicker(Record r) {
        List<Status> sts = statuses;
        if (sts == null || sts.isEmpty()) {
            Toast.makeText(this, "Справочник статусов пуст", Toast.LENGTH_SHORT).show();
            return;
        }
        CharSequence[] names = new CharSequence[sts.size()];
        for (int i = 0; i < sts.size(); i++) names[i] = sts.get(i).name;
        new AlertDialog.Builder(this)
                .setTitle("Сменить статус")
                .setItems(names, (d, w) -> {
                    r.status = sts.get(w).name;
                    app.io.execute(() -> {
                        db.recordDao().update(r);
                        runOnUiThread(this::reload);
                    });
                })
                .setNegativeButton("Отмена", null)
                .show();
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

            java.util.Comparator<Record> cmp = (a, b) -> {
                boolean ac = "Завершен".equals(a.status);
                boolean bc = "Завершен".equals(b.status);
                if (ac != bc) return ac ? 1 : -1;              // активные сверху
                if (ac) return Long.compare(a.date, b.date);   // завершённые: от ранних
                return Long.compare(b.date, a.date);           // активные: свежие выше
            };
            java.util.Collections.sort(rs, cmp);

            java.util.Map<String, List<Record>> byStore = new java.util.LinkedHashMap<>();
            for (Record r : rs) {
                String key = r.storeName == null || r.storeName.isEmpty()
                        ? "Без магазина" : r.storeName;
                List<Record> lst = byStore.get(key);
                if (lst == null) {
                    lst = new ArrayList<>();
                    byStore.put(key, lst);
                }
                lst.add(r);
            }
            for (List<Record> lst : byStore.values())
                java.util.Collections.sort(lst, cmp);

            final List<Object> newRows = new ArrayList<>();
            java.util.Map<String, String> titles = new java.util.LinkedHashMap<>();

            // Активные: секции только для магазинов с активными записями
            for (java.util.Map.Entry<String, List<Record>> e : byStore.entrySet()) {
                List<Record> active = new ArrayList<>();
                for (Record r : e.getValue())
                    if (!"Завершен".equals(r.status)) active.add(r);
                if (active.isEmpty()) continue;
                titles.put(e.getKey(), sectionTitle(e.getKey(), active.get(0).storeAddress));
                newRows.add(new Section(e.getKey(), titles.get(e.getKey())));
                newRows.addAll(active);
            }

            // Завершённые — одним блоком в самом конце
            List<Record> allDone = new ArrayList<>();
            for (List<Record> lst : byStore.values())
                for (Record r : lst)
                    if ("Завершен".equals(r.status)) allDone.add(r);

            if (!allDone.isEmpty()) {
                newRows.add(new Toggle(allDone.size()));
                if (doneExpanded) {
                    for (java.util.Map.Entry<String, List<Record>> e : byStore.entrySet()) {
                        List<Record> done = new ArrayList<>();
                        for (Record r : e.getValue())
                            if ("Завершен".equals(r.status)) done.add(r);
                        if (done.isEmpty()) continue;
                        // если секция уже показана выше — заголовок тот же
                        String title = titles.containsKey(e.getKey())
                                ? titles.get(e.getKey())
                                : sectionTitle(e.getKey(), done.get(0).storeAddress);
                        newRows.add(new Section(e.getKey(), title));
                        newRows.addAll(done);
                    }
                }
            }

            runOnUiThread(() -> {
                statuses = st;
                rows.clear();
                rows.addAll(newRows);
                adapter.notifyDataSetChanged();
            });
        });
    }

    private static String sectionTitle(String name, String addr) {
        return name + (addr == null || addr.isEmpty() ? "" : " · " + addr);
    }


    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.miRecords) {
            // мы уже на главном экране — просто закрываем меню
            return true;
        }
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
        if (id == R.id.miStatuses) {
            startActivity(new Intent(this, StatusActivity.class));
            return true;
        }
        if (id == R.id.miSettings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
