package com.example.raspred.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.raspred.App;
import com.example.raspred.R;
import com.example.raspred.data.AppDatabase;
import com.example.raspred.data.Defect;

import java.util.ArrayList;
import java.util.List;

public class DefectsActivity extends BaseNavActivity {

    private App app;
    private AppDatabase db;
    private RecyclerView list;
    private SimpleAdapter adapter;
    private List<Defect> defects = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_supervisors);
        setTitle("Дефекты");

        app = (App) getApplication();
        db = AppDatabase.get(this);

        list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SimpleAdapter(this, new SimpleAdapter.Binder() {
            @Override
            public int count() {
                return defects.size();
            }

            @Override
            public void bind(SimpleAdapter.VH h, int pos) {
                h.tvTitle.setText(defects.get(pos).name);
                h.tvSub.setText("");
            }
        });
        adapter.setOnClick(pos -> dialog(defects.get(pos)));
        adapter.setOnLongClick(pos -> {
            Defect d = defects.get(pos);
            new AlertDialog.Builder(this)
                    .setTitle(d.name)
                    .setItems(new CharSequence[]{"Редактировать", "Удалить"}, (dg, which) -> {
                        if (which == 0) dialog(d);
                        else new AlertDialog.Builder(this)
                                .setMessage("Удалить дефект «" + d.name + "»?")
                                .setPositiveButton("Удалить", (d2, w3) -> app.io.execute(() -> {
                                    db.defectDao().delete(d);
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
            List<Defect> ls = db.defectDao().all();
            runOnUiThread(() -> {
                defects = ls;
                adapter.notifyDataSetChanged();
            });
        });
    }

    private void dialog(final Defect d) {
        View v = LayoutInflater.from(this).inflate(R.layout.dialog_simple, null);
        final EditText eName = v.findViewById(R.id.dName);
        android.widget.Button bAssign = v.findViewById(R.id.btnAssignStores);
        bAssign.setVisibility(View.GONE);   // кнопка привязки магазинов здесь не нужна
        if (d != null) eName.setText(d.name);

        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(d == null ? "Новый дефект" : "Дефект")
                .setView(v)
                .setPositiveButton("Сохранить", (dg, w2) -> {
                    String nm = eName.getText().toString().trim();
                    if (nm.isEmpty()) {
                        Toast.makeText(this, "Укажите наименование", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    app.io.execute(() -> {
                        if (d == null) {
                            if (db.defectDao().findByName(nm) == null)
                                db.defectDao().insert(new Defect(nm));
                        } else {
                            d.name = nm;
                            db.defectDao().update(d);
                        }
                        runOnUiThread(this::reload);
                    });
                })
                .setNegativeButton("Отмена", null);
        if (d != null) {
            b.setNeutralButton("Удалить", (dg, w2) -> new AlertDialog.Builder(this)
                    .setMessage("Удалить дефект «" + d.name + "»?")
                    .setPositiveButton("Удалить", (d2, w3) -> app.io.execute(() -> {
                        db.defectDao().delete(d);
                        runOnUiThread(this::reload);
                    }))
                    .setNegativeButton("Отмена", null)
                    .show());
        }
        b.show();
    }
}
