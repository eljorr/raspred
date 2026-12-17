package com.example.raspred.ui;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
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
import com.example.raspred.data.AppDatabase;
import com.example.raspred.data.Note;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class NotesActivity extends BaseNavActivity {

    private App app;
    private AppDatabase db;
    private RecyclerView list;
    private NoteAdapter adapter;
    private List<Note> rows = new ArrayList<>();
    private final java.text.DateFormat df = new SimpleDateFormat("dd.MM.yyyy",
            Locale.getDefault());

    @Override
    protected void onCreate(Bundle s) {
        isRootScreen = true;
        super.onCreate(s);
        setContentView(R.layout.activity_notes);
        setTitle("Заметки");

        app = (App) getApplication();
        db = AppDatabase.get(this);
        list = findViewById(R.id.ntList);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NoteAdapter();
        list.setAdapter(adapter);

        findViewById(R.id.ntFab).setOnClickListener(v ->
                startActivity(new Intent(this, NoteEditActivity.class)));
        findViewById(R.id.ntEmpty).setOnClickListener(v ->
                Toast.makeText(this, "Нажмите «+», чтобы создать заметку",
                        Toast.LENGTH_SHORT).show());
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    private void reload() {
        app.io.execute(() -> {
            List<Note> rs = db.noteDao().all();
            Collections.sort(rs, (x, y) -> {
                boolean xp = x.pinned != 0, yp = y.pinned != 0;
                if (xp != yp) return xp ? -1 : 1;   // закреплённые сверху
                return Long.compare(y.date, x.date); // далее свежие выше
            });
            runOnUiThread(() -> {
                rows = rs;
                adapter.notifyDataSetChanged();
                findViewById(R.id.ntEmpty)
                        .setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
                list.setVisibility(rows.isEmpty() ? View.GONE : View.VISIBLE);
            });
        });
    }

    private class NoteAdapter extends RecyclerView.Adapter<VH> {

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new VH(LayoutInflater.from(NotesActivity.this)
                    .inflate(R.layout.item_note, p, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            final Note n = rows.get(pos);
            h.tvStore.setText(n.storeName == null ? "Общая" : n.storeName);
            h.tvDate.setText(df.format(new Date(n.date)));
            h.tvText.setText(n.text == null ? "" : n.text);
            h.tvPin.setVisibility(n.pinned != 0 ? View.VISIBLE : View.GONE);

            GradientDrawable bg = new GradientDrawable();
            bg.setColor(n.color == 0 ? Color.WHITE : n.color);
            bg.setCornerRadius(12 * getResources().getDisplayMetrics().density);
            h.itemView.setBackground(bg);

            h.itemView.setOnClickListener(v -> {
                Intent i = new Intent(NotesActivity.this, NoteEditActivity.class);
                i.putExtra("id", n.id);
                startActivity(i);
            });
            h.itemView.setOnLongClickListener(x -> {
                String[] items = n.pinned != 0
                        ? new String[]{"Редактировать", "Открепить", "Удалить"}
                        : new String[]{"Редактировать", "Закрепить", "Удалить"};
                new AlertDialog.Builder(NotesActivity.this)
                        .setTitle(n.storeName == null ? "Общая" : n.storeName)
                        .setItems(items, (d, w) -> {
                            if (w == 0) {
                                Intent i = new Intent(NotesActivity.this,
                                        NoteEditActivity.class);
                                i.putExtra("id", n.id);
                                startActivity(i);
                            } else if (w == 1) {
                                n.pinned = n.pinned != 0 ? 0 : 1;
                                app.io.execute(() -> {
                                    db.noteDao().update(n);
                                    runOnUiThread(NotesActivity.this::reload);
                                });
                            } else {
                                new AlertDialog.Builder(NotesActivity.this)
                                        .setTitle("Удалить заметку?")
                                        .setPositiveButton("Удалить",
                                                (d2, w2) -> app.io.execute(() -> {
                                                    db.noteDao().delete(n);
                                                    runOnUiThread(
                                                            NotesActivity.this::reload);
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
            return rows.size();
        }
    }

    private static class VH extends RecyclerView.ViewHolder {
        final TextView tvStore, tvDate, tvText, tvPin;
        VH(View v) {
            super(v);
            tvStore = v.findViewById(R.id.tvStore);
            tvDate = v.findViewById(R.id.tvDate);
            tvText = v.findViewById(R.id.tvText);
            tvPin = v.findViewById(R.id.tvPin);
        }
    }
}
