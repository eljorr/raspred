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
import com.example.raspred.data.AfhnStatus;

import java.util.ArrayList;
import java.util.List;

public class AfhnStatusActivity extends BaseNavActivity {

    private static final String[] PALETTE = {
            "#F97316", "#2563EB", "#D97706", "#7C3AED", "#0D9488",
            "#64748B", "#E11D48", "#059669", "#0EA5E9", "#9E9E9E"};
    private static final String FINAL_STATUS = "Завершен";

    private App app;
    private AppDatabase db;
    private SimpleAdapter adapter;
    private List<AfhnStatus> items = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_status);
        setTitle("Статусы актов");

        app = (App) getApplication();
        db = AppDatabase.get(this);

        RecyclerView list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));

        adapter = new SimpleAdapter(this, new SimpleAdapter.Binder() {
            @Override
            public int count() {
                return items.size();
            }

            @Override
            public void bind(SimpleAdapter.VH h, int pos) {
                AfhnStatus s = items.get(pos);
                h.stripe.setVisibility(View.VISIBLE);
                h.badge.setVisibility(View.GONE);
                h.stripe.setBackgroundColor(s.color);
                h.tvTitle.setText(s.name == null ? "" : s.name);
                h.tvSub.setText("");
            }
        });
        adapter.setOnClick(pos -> {
            AfhnStatus s = items.get(pos);
            if (FINAL_STATUS.equals(s.name)) {
                Toast.makeText(this, "Статус «Завершен» заблокирован для изменения",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            editDialog(s);
        });
        adapter.setOnLongClick(pos -> {
            AfhnStatus s = items.get(pos);
            if (FINAL_STATUS.equals(s.name)) {
                Toast.makeText(this, "Статус «Завершен» заблокирован: его нельзя изменить или удалить",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            new AlertDialog.Builder(this)
                    .setTitle(s.name)
                    .setItems(new CharSequence[]{"Редактировать", "Удалить"}, (d, which) -> {
                        if (which == 0) editDialog(s);
                        else app.io.execute(() -> {
                            db.afhnStatusDao().delete(s);
                            runOnUiThread(this::reload);
                        });
                    })
                    .show();
        });

        list.setAdapter(adapter);

        findViewById(R.id.fab).setOnClickListener(v -> editDialog(null));
        reload();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // «Завершен» актов воссоздаётся, если исчез из базы
        app.io.execute(() -> {
            if (db.afhnStatusDao().byName(FINAL_STATUS) == null) {
                AfhnStatus s = new AfhnStatus();
                s.name = FINAL_STATUS;
                s.color = android.graphics.Color.parseColor("#9E9E9E");
                s.pos = db.afhnStatusDao().all().size();
                db.afhnStatusDao().insert(s);
            }
            reload();
        });
    }

    private void reload() {
        app.io.execute(() -> {
            List<AfhnStatus> rs = db.afhnStatusDao().all();
            runOnUiThread(() -> {
                items = rs;
                adapter.notifyDataSetChanged();
            });
        });
    }

    private void editDialog(final AfhnStatus exist) {
        View v = LayoutInflater.from(this).inflate(R.layout.dialog_status, null);
        final EditText eName = v.findViewById(R.id.dName);
        final android.widget.LinearLayout rowColors = v.findViewById(R.id.dColors);

        int startIdx = 0;
        if (exist != null) {
            eName.setText(exist.name);
            String hex = String.format("#%06X", 0xFFFFFF & exist.color);
            for (int i = 0; i < PALETTE.length; i++)
                if (PALETTE[i].equalsIgnoreCase(hex)) { startIdx = i; break; }
        }
        final int[] sel = {startIdx};

        final List<View> swatches = new ArrayList<>();
        for (int i = 0; i < PALETTE.length; i++) {
            final int idx = i;
            View sw = new View(this);
            android.widget.LinearLayout.LayoutParams lp =
                    new android.widget.LinearLayout.LayoutParams(0, dp(36), 1f);
            lp.setMarginStart(dp(3));
            lp.setMarginEnd(dp(3));
            sw.setLayoutParams(lp);
            sw.setBackground(swatchBg(PALETTE[i], i == sel[0]));
            sw.setOnClickListener(vv -> {
                sel[0] = idx;
                for (int j = 0; j < swatches.size(); j++)
                    swatches.get(j).setBackground(swatchBg(PALETTE[j], j == idx));
            });
            swatches.add(sw);
            rowColors.addView(sw);
        }

        new AlertDialog.Builder(this)
                .setTitle(exist == null ? "Новый статус" : "Редактировать статус")
                .setView(v)
                .setPositiveButton("Сохранить", (d, w) -> {
                    String nm = eName.getText().toString().trim();
                    if (nm.isEmpty()) {
                        Toast.makeText(this, "Укажите название", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    boolean finalExists = false;
                    for (AfhnStatus st : items) {
                        if (FINAL_STATUS.equals(st.name)
                                && (exist == null || st.id != exist.id)) {
                            finalExists = true;
                            break;
                        }
                    }
                    if (FINAL_STATUS.equals(nm) && finalExists) {
                        Toast.makeText(this, "Имя «Завершен» зарезервировано за финальным статусом",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    int col = android.graphics.Color.parseColor(PALETTE[sel[0]]);
                    app.io.execute(() -> {
                        if (exist == null) {
                            AfhnStatus s = new AfhnStatus();
                            s.name = nm;
                            s.color = col;
                            s.pos = items.size();
                            db.afhnStatusDao().insert(s);
                        } else {
                            exist.name = nm;
                            exist.color = col;
                            db.afhnStatusDao().update(exist);
                        }
                        runOnUiThread(this::reload);
                    });
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private android.graphics.drawable.GradientDrawable swatchBg(String hex, boolean selected) {
        android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable();
        gd.setColor(android.graphics.Color.parseColor(hex));
        gd.setCornerRadius(dp(6));
        gd.setStroke(dp(selected ? 3 : 1),
                selected ? 0xFF1E293B : 0x33000000);
        return gd;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
