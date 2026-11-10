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
import com.example.raspred.data.Tmc;

import java.util.ArrayList;
import java.util.List;

public class TmcActivity extends AppCompatActivity {

    private App app;
    private AppDatabase db;
    private RecyclerView list;
    private SimpleAdapter adapter;
    private List<Tmc> tmcs = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tmc);
        setTitle("ТМЦ");

        app = (App) getApplication();
        db = AppDatabase.get(this);

        list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SimpleAdapter(this, new SimpleAdapter.Binder() {
            @Override
            public int count() {
                return tmcs.size();
            }

            @Override
            public void bind(SimpleAdapter.VH h, int pos) {
                Tmc t = tmcs.get(pos);
                h.tvTitle.setText(t.code);
                h.tvSub.setText(t.name == null ? "" : t.name);
            }
        });
        adapter.setOnClick(pos -> dialog(tmcs.get(pos)));
        adapter.setOnLongClick(pos -> {
            Tmc t = tmcs.get(pos);
            new AlertDialog.Builder(this)
                    .setTitle(t.code)
                    .setItems(new CharSequence[]{"Редактировать", "Удалить"}, (d, which) -> {
                        if (which == 0) dialog(t);
                        else new AlertDialog.Builder(this)
                                .setMessage("Удалить ТМЦ «" + t.code + "»?")
                                .setPositiveButton("Удалить", (d2, w3) -> app.io.execute(() -> {
                                    db.tmcDao().delete(t);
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
            List<Tmc> ts = db.tmcDao().all();
            runOnUiThread(() -> {
                tmcs = ts;
                adapter.notifyDataSetChanged();
            });
        });
    }

    private void dialog(final Tmc t) {
        View v = LayoutInflater.from(this).inflate(R.layout.dialog_tmc, null);
        final EditText eCode = v.findViewById(R.id.dCode);
        final EditText eName = v.findViewById(R.id.dName);
        if (t != null) {
            eCode.setText(t.code);
            eName.setText(t.name == null ? "" : t.name);
        }

        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(t == null ? "Новый ТМЦ" : "ТМЦ")
                .setView(v)
                .setPositiveButton("Сохранить", (d, w2) -> {
                    String code = eCode.getText().toString().trim();
                    String nm = eName.getText().toString().trim();
                    if (code.isEmpty() || nm.isEmpty()) {
                        Toast.makeText(this, "Заполните код и наименование", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    app.io.execute(() -> {
                        Tmc ex = db.tmcDao().findByCode(code);
                        if (ex != null && (t == null || ex.id != t.id)) {
                            runOnUiThread(() -> Toast.makeText(this,
                                    "Такой код уже есть", Toast.LENGTH_SHORT).show());
                            return;
                        }
                        if (t == null) {
                            db.tmcDao().insert(new Tmc(code, nm));
                        } else {
                            t.code = code;
                            t.name = nm;
                            db.tmcDao().update(t);
                        }
                        runOnUiThread(this::reload);
                    });
                })
                .setNegativeButton("Отмена", null);
        if (t != null) {
            b.setNeutralButton("Удалить", (d, w2) -> new AlertDialog.Builder(this)
                    .setMessage("Удалить ТМЦ «" + t.code + "»?")
                    .setPositiveButton("Удалить", (d2, w3) -> app.io.execute(() -> {
                        db.tmcDao().delete(t);
                        runOnUiThread(this::reload);
                    }))
                    .setNegativeButton("Отмена", null)
                    .show());
        }
        b.show();
    }
}
