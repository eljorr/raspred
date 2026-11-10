package com.example.raspred.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.Toast;
import android.content.Intent;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.raspred.App;
import com.example.raspred.R;
import com.example.raspred.data.AppDatabase;
import com.example.raspred.data.Store;
import com.example.raspred.data.Supervisor;

import java.util.ArrayList;
import java.util.List;

public class StoresActivity extends AppCompatActivity {

    private App app;
    private AppDatabase db;
    private RecyclerView list;
    private SimpleAdapter adapter;
    private List<Store> stores = new ArrayList<>();
    private List<Supervisor> sups = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stores);
        setTitle("Магазины");

        app = (App) getApplication();
        db = AppDatabase.get(this);

        list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SimpleAdapter(this, new SimpleAdapter.Binder() {
            @Override
            public int count() {
                return stores.size();
            }

            @Override
            public void bind(SimpleAdapter.VH h, int pos) {
                Store st = stores.get(pos);
                h.tvTitle.setText(st.name);
                String sv = st.sv == null ? "" : st.sv;
                h.tvSub.setText((st.address == null ? "" : st.address)
                        + (sv.isEmpty() ? "" : " · СВ: " + sv));
            }
        });
        adapter.setOnClick(pos -> {
            Intent i = new Intent(this, StoreCardActivity.class);
            i.putExtra("id", stores.get(pos).id);
            startActivity(i);
        });
        adapter.setOnLongClick(pos -> {
            Store st = stores.get(pos);
            new AlertDialog.Builder(this)
                    .setTitle(st.name)
                    .setItems(new CharSequence[]{"Открыть карточку", "Удалить"}, (d, which) -> {
                        if (which == 0) {
                            Intent i = new Intent(this, StoreCardActivity.class);
                            i.putExtra("id", st.id);
                            startActivity(i);
                        } else new AlertDialog.Builder(this)
                                .setMessage("Удалить магазин «" + st.name + "»?")
                                .setPositiveButton("Удалить", (d2, w3) -> app.io.execute(() -> {
                                    db.storeDao().delete(st);
                                    runOnUiThread(this::reload);
                                }))
                                .setNegativeButton("Отмена", null)
                                .show();
                    })
                    .show();
        });


        list.setAdapter(adapter);

        findViewById(R.id.fab).setOnClickListener(v ->
                startActivity(new Intent(this, StoreCardActivity.class)));

        reload();
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    private void reload() {
        app.io.execute(() -> {
            List<Store> ss = db.storeDao().all();
            List<Supervisor> sp = db.supervisorDao().all();
            runOnUiThread(() -> {
                stores = ss;
                sups = sp;
                adapter.notifyDataSetChanged();
            });
        });
    }

}
