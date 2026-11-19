package com.example.raspred.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.raspred.App;
import com.example.raspred.R;
import com.example.raspred.data.Afhn;
import com.example.raspred.data.AppDatabase;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AfhnActivity extends BaseNavActivity {

    private App app;
    private AppDatabase db;
    private RecyclerView list;
    private AfhnAdapter adapter;
    private final List<Afhn> items = new ArrayList<>();
    private final java.text.DateFormat df = new SimpleDateFormat("dd.MM.yyyy",
            Locale.getDefault());

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        setContentView(R.layout.activity_afhn);
        setTitle("АФН");

        app = (App) getApplication();
        db = AppDatabase.get(this);
        list = findViewById(R.id.afList);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AfhnAdapter();
        list.setAdapter(adapter);

        findViewById(R.id.afFab).setOnClickListener(v ->
                startActivity(new Intent(this, AfhnEditActivity.class)));

        findViewById(R.id.afEmpty).setOnClickListener(v ->
                Toast.makeText(this, "Нажмите «+», чтобы создать акт",
                        Toast.LENGTH_SHORT).show());
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    private void reload() {
        app.io.execute(() -> {
            List<Afhn> rs = db.afhnDao().all();
            runOnUiThread(() -> {
                items.clear();
                items.addAll(rs);
                adapter.notifyDataSetChanged();
                findViewById(R.id.afEmpty)
                        .setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
                list.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
            });
        });
    }

    private class AfhnAdapter extends RecyclerView.Adapter<VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new VH(LayoutInflater.from(AfhnActivity.this)
                    .inflate(R.layout.item_afhn, p, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            final Afhn a = items.get(pos);
            h.tvTitle.setText(a.storeName == null ? "" : a.storeName);
            StringBuilder sb = new StringBuilder();
            sb.append(a.tmcCode == null ? "" : a.tmcCode);
            if (a.tmcName != null && !a.tmcName.isEmpty())
                sb.append(" · ").append(a.tmcName);
            if (a.fixedDate != 0)
                sb.append("\n").append(df.format(new Date(a.fixedDate)));
            if (a.defect != null && !a.defect.isEmpty())
                sb.append("\n").append(a.defect);
            h.tvSub.setText(sb.toString());

            h.itemView.setOnClickListener(v -> {
                Intent i = new Intent(AfhnActivity.this, AfhnEditActivity.class);
                i.putExtra("id", a.id);
                startActivity(i);
            });
            h.itemView.setOnLongClickListener(x -> {
                new AlertDialog.Builder(AfhnActivity.this)
                        .setTitle(a.storeName)
                        .setItems(new CharSequence[]{"Редактировать", "Удалить"},
                                (d, which) -> {
                                    if (which == 0) {
                                        Intent i = new Intent(AfhnActivity.this,
                                                AfhnEditActivity.class);
                                        i.putExtra("id", a.id);
                                        startActivity(i);
                                    } else {
                                        new AlertDialog.Builder(AfhnActivity.this)
                                                .setTitle("Удалить акт?")
                                                .setPositiveButton("Удалить",
                                                        (d2, w2) -> app.io.execute(() -> {
                                                            db.afhnDao().delete(a);
                                                            runOnUiThread(
                                                                    AfhnActivity.this::reload);
                                                        }))
                                                .setNegativeButton("Отмена", null)
                                                .show();
                                    }
                                })
                        .show();
                return true;
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }

    private static class VH extends RecyclerView.ViewHolder {
        final TextView tvTitle, tvSub;
        VH(View v) {
            super(v);
            tvTitle = v.findViewById(R.id.tvTitle);
            tvSub = v.findViewById(R.id.tvSub);
        }
    }
}
