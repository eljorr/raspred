package com.example.raspred.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.raspred.App;
import com.example.raspred.R;
import com.example.raspred.data.AppDatabase;
import com.example.raspred.data.Supervisor;
import com.example.raspred.data.Store;


import java.util.ArrayList;
import java.util.List;

public class SupervisorsActivity extends BaseNavActivity {

    private App app;
    private AppDatabase db;
    private RecyclerView list;
    private SimpleAdapter adapter;
    private List<Supervisor> sups = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_supervisors);
        setTitle("Супервайзеры");

        app = (App) getApplication();
        db = AppDatabase.get(this);

        list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SimpleAdapter(this, new SimpleAdapter.Binder() {
            @Override
            public int count() {
                return sups.size();
            }

            @Override
            public void bind(SimpleAdapter.VH h, int pos) {
                h.tvTitle.setText(sups.get(pos).name);
                h.tvSub.setText("");
            }
        });
        adapter.setOnClick(pos -> dialog(sups.get(pos)));
        adapter.setOnLongClick(pos -> {
            Supervisor s = sups.get(pos);
            new AlertDialog.Builder(this)
                    .setTitle(s.name)
                    .setItems(new CharSequence[]{"Редактировать", "Удалить"}, (d, which) -> {
                        if (which == 0) dialog(s);
                        else new AlertDialog.Builder(this)
                                .setMessage("Удалить супервайзера «" + s.name + "»?")
                                .setPositiveButton("Удалить", (d2, w3) -> app.io.execute(() -> {
                                    db.supervisorDao().delete(s);
                                    runOnUiThread(this::reload);
                                }))
                                .setNegativeButton("Отмена", null)
                                .show();
                    })
                    .show();
        });

        list.setAdapter(adapter);

        findViewById(R.id.fab).setOnClickListener(v -> dialog(null));
        reload();
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    private void reload() {
        app.io.execute(() -> {
            List<Supervisor> ls = db.supervisorDao().all();
            runOnUiThread(() -> {
                sups = ls;
                adapter.notifyDataSetChanged();
            });
        });
    }
    private void showAssignDialog(final Supervisor sup) {
        app.io.execute(() -> {
            final List<Store> stores = db.storeDao().all();
            runOnUiThread(() -> {
                final String svName = sup.name == null ? "" : sup.name;
                String[] names = new String[stores.size()];
                final boolean[] checked = new boolean[stores.size()];
                for (int i = 0; i < stores.size(); i++) {
                    names[i] = stores.get(i).name == null ? "" : stores.get(i).name;
                    checked[i] = svName.equals(stores.get(i).sv == null ? "" : stores.get(i).sv);
                }
                new AlertDialog.Builder(this)
                        .setTitle("Магазины «" + svName + "»")
                        .setMultiChoiceItems(names, checked,
                                (d, which, isChecked) -> checked[which] = isChecked)
                        .setPositiveButton("Сохранить", (d, w) -> app.io.execute(() -> {
                            for (int i = 0; i < stores.size(); i++) {
                                Store st = stores.get(i);
                                boolean was = svName.equals(st.sv == null ? "" : st.sv);
                                if (checked[i] == was) continue;
                                if (checked[i]) st.sv = svName;
                                else st.sv = "";
                                db.storeDao().update(st);
                            }
                            runOnUiThread(() -> Toast.makeText(this,
                                    "Магазины обновлены", Toast.LENGTH_SHORT).show());
                        }))
                        .setNegativeButton("Отмена", null)
                        .show();
            });
        });
    }

    private void dialog(final Supervisor s) {
        View v = LayoutInflater.from(this).inflate(R.layout.dialog_simple, null);
        final EditText eName = v.findViewById(R.id.dName);
        android.widget.Button bAssign = v.findViewById(R.id.btnAssignStores);
        if (s != null) {
            bAssign.setVisibility(View.VISIBLE);
            bAssign.setOnClickListener(v2 -> showAssignDialog(s));
        }
        if (s != null) eName.setText(s.name);

        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(s == null ? "Новый супервайзер" : "Супервайзер")
                .setView(v)
                .setPositiveButton("Сохранить", (d, w2) -> {
                    String nm = eName.getText().toString().trim();
                    if (nm.isEmpty()) {
                        Toast.makeText(this, "Укажите наименование", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    app.io.execute(() -> {
                        if (s == null) {
                            if (db.supervisorDao().findByName(nm) == null) {
                                db.supervisorDao().insert(new Supervisor(nm));
                            }
                        } else {
                            s.name = nm;
                            db.supervisorDao().update(s);
                        }
                        runOnUiThread(this::reload);
                    });
                })
                .setNegativeButton("Отмена", null);
        if (s != null) {
            b.setNeutralButton("Удалить", (d, w2) -> new AlertDialog.Builder(this)
                    .setMessage("Удалить супервайзера «" + s.name + "»?")
                    .setPositiveButton("Удалить", (d2, w3) -> app.io.execute(() -> {
                        db.supervisorDao().delete(s);
                        runOnUiThread(this::reload);
                    }))
                    .setNegativeButton("Отмена", null)
                    .show());
        }
        b.show();
    }
}
