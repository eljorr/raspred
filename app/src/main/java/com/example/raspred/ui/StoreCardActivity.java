package com.example.raspred.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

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
import com.example.raspred.data.Supervisor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class StoreCardActivity extends BaseNavActivity {

    private App app;
    private AppDatabase db;

    private EditText etName, etAddress;
    private AutoCompleteTextView actSv;
    private Button btnSave, btnDelete, btnHistory;
    private RecyclerView list;
    private View historyBlock;
    private SimpleAdapter adapter;
    private List<Record> recs = new ArrayList<>();
    private List<Status> statuses = new ArrayList<>();
    private List<Supervisor> sups = new ArrayList<>();

    private Store cur;
    private long storeId;
    private boolean historyShown = false;
    private final java.text.DateFormat df = new java.text.SimpleDateFormat("dd.MM.yyyy",
            java.util.Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_store_card);
        setTitle("Магазин");

        app = (App) getApplication();
        db = AppDatabase.get(this);

        etName = findViewById(R.id.etName);
        etAddress = findViewById(R.id.etAddress);
        actSv = findViewById(R.id.actSv);
        btnSave = findViewById(R.id.btnSave);
        btnDelete = findViewById(R.id.btnDelete);
        btnHistory = findViewById(R.id.btnHistory);
        list = findViewById(R.id.list);
        historyBlock = findViewById(R.id.historyBlock);

        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SimpleAdapter(this, new SimpleAdapter.Binder() {
            @Override
            public int count() {
                return recs.size();
            }

            @Override
            public void bind(SimpleAdapter.VH h, int pos) {
                Record r = recs.get(pos);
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
                if (r.defect != null && !r.defect.isEmpty()) sb.append("Дефект: ").append(r.defect);
                if (r.supervisor != null && !r.supervisor.isEmpty()) sb.append("\nСВ: ").append(r.supervisor);
                if (r.fixedDate != 0)
                    sb.append("\nДата фиксации: ")
                            .append(df.format(new java.util.Date(r.fixedDate)));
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
        list.setAdapter(adapter);

        adapter.setOnClick(pos -> {
            Intent i = new Intent(this, RecordEditActivity.class);
            i.putExtra("id", recs.get(pos).id);
            startActivity(i);
        });

        btnSave.setOnClickListener(v -> save());
        btnDelete.setOnClickListener(v -> confirmDelete());
        btnHistory.setOnClickListener(v -> {
            historyShown = !historyShown;
            historyBlock.setVisibility(historyShown ? View.VISIBLE : View.GONE);
            btnHistory.setText(historyShown ? "Скрыть историю" : "История распредов");
            if (historyShown) loadHistory();
        });

        storeId = getIntent().getLongExtra("id", -1);
        if (storeId == -1) {
            cur = new Store();
            setTitle("Новый магазин");
            btnDelete.setVisibility(View.GONE);
        } else {
            load();
        }
        loadSupervisors();
        loadStatuses();

    }

    @Override
    protected void onResume() {
        super.onResume();
        if (storeId != -1) {
            load();
            if (historyShown) loadHistory();
        }
    }

    private void load() {
        app.io.execute(() -> {
            Store s = db.storeDao().byId(storeId);
            List<Status> st = db.statusDao().all();
            runOnUiThread(() -> {
                if (s == null) {          // магазин только что удалили
                    finish();
                    return;
                }
                cur = s;
                statuses = st;
                etName.setText(s.name == null ? "" : s.name);
                etAddress.setText(s.address == null ? "" : s.address);
                actSv.setText(s.sv == null ? "" : s.sv);
            });
        });
    }

    private void loadSupervisors() {
        app.io.execute(() -> {
            sups = db.supervisorDao().all();
            final List<String> names = new ArrayList<>();
            for (Supervisor s : sups) names.add(s.name);
            runOnUiThread(() -> {
                ArrayAdapter<String> ad = new ArrayAdapter<String>(this,
                        android.R.layout.simple_dropdown_item_1line, names) {
                    @Override
                    public android.widget.Filter getFilter() {
                        return new android.widget.Filter() {
                            @Override
                            protected FilterResults performFiltering(CharSequence constraint) {
                                FilterResults res = new FilterResults();
                                res.values = names;
                                res.count = names.size();
                                return res;
                            }

                            @Override
                            protected void publishResults(CharSequence constraint,
                                                          FilterResults results) {
                                if (results.count > 0) notifyDataSetChanged();
                                else notifyDataSetInvalidated();
                            }
                        };
                    }
                };
                actSv.setAdapter(ad);
                actSv.setThreshold(1);
                actSv.setOnClickListener(v -> actSv.showDropDown());
            });
        });
    }


    private void loadStatuses() {
        app.io.execute(() -> {
            List<Status> st = db.statusDao().all();
            runOnUiThread(() -> {
                statuses = st;
                adapter.notifyDataSetChanged();
            });
        });
    }

    private void loadHistory() {
        app.io.execute(() -> {
            List<Record> rs = db.recordDao().byStore(cur == null ? "" : cur.name);
            List<Status> st = db.statusDao().all();
            runOnUiThread(() -> {
                statuses = st;
                recs = rs;
                java.util.Collections.sort(rs, (a, b) -> {
                    boolean ac = "Завершен".equals(a.status);
                    boolean bc = "Завершен".equals(b.status);
                    if (ac != bc) return ac ? 1 : -1;              // активные сверху
                    if (ac) return Long.compare(a.date, b.date);   // завершённые: от ранних к поздним
                    return Long.compare(b.date, a.date);           // активные: свежие выше
                });
                adapter.notifyDataSetChanged();
            });
        });
    }

    private int colorFor(String s) {
        for (Status st : statuses)
            if (s != null && st.name != null && st.name.equals(s)) return st.color;
        return androidx.core.content.ContextCompat.getColor(this, R.color.status_default);
    }

    private void save() {
        String nm = etName.getText().toString().trim();
        if (nm.isEmpty()) {
            Toast.makeText(this, "Укажите название", Toast.LENGTH_SHORT).show();
            return;
        }
        cur.name = nm;
        cur.address = etAddress.getText().toString().trim();
        cur.sv = actSv.getText().toString().trim();
        final boolean isNew = cur.id == 0;
        app.io.execute(() -> {
            if (isNew) {
                storeId = db.storeDao().insert(cur);
                cur.id = storeId;
            } else {
                db.storeDao().update(cur);
            }
            runOnUiThread(() -> {
                Toast.makeText(this, "Сохранено", Toast.LENGTH_SHORT).show();
                setTitle("Магазин");
                btnDelete.setVisibility(View.VISIBLE);
                if (historyShown) loadHistory();
            });
        });
    }


    private void confirmDelete() {
        if (cur == null) return;
        new AlertDialog.Builder(this)
                .setMessage("Удалить магазин «" + cur.name + "»?")
                .setPositiveButton("Удалить", (d, w) -> app.io.execute(() -> {
                    db.storeDao().delete(cur);
                    runOnUiThread(this::finish);
                }))
                .setNegativeButton("Отмена", null)
                .show();
    }
}
