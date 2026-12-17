package com.example.raspred.ui;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.raspred.App;
import com.example.raspred.R;
import com.example.raspred.data.AppDatabase;
import com.example.raspred.data.Note;
import com.example.raspred.data.Store;

import java.util.ArrayList;
import java.util.List;

public class NoteEditActivity extends AppCompatActivity {

    /** Пастельная палитра фона заметок; 0-й элемент = «без цвета» */
    private static final int[] COLORS = {
            0x00000000,
            0xFFFFF8B8, 0xFFFFD8A8, 0xFFFFB3B3, 0xFFC8F7C5,
            0xFFB5E3F5, 0xFFD6C9F0, 0xFFF8C8DC, 0xFFE0E0E0};
    private static final String[] COLOR_NAMES = {
            "Без цвета", "Жёлтый", "Оранжевый", "Красный", "Зелёный",
            "Голубой", "Фиолетовый", "Розовый", "Серый"};

    private App app;
    private AppDatabase db;
    private EditText etText;
    private Spinner spStore;
    private TextView tvColor;
    private List<Store> stores = new ArrayList<>();

    private Note cur;
    private int color = 0;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        setContentView(R.layout.activity_note_edit);
        setTitle("Заметка");

        app = (App) getApplication();
        db = AppDatabase.get(this);
        etText = findViewById(R.id.etText);
        spStore = findViewById(R.id.spStore);
        tvColor = findViewById(R.id.tvColor);
        findViewById(R.id.btnSave).setOnClickListener(v -> save());
        findViewById(R.id.btnCancel).setOnClickListener(v -> cancel());

        tvColor.setOnClickListener(v -> pickColor());
        applyColor();

        app.io.execute(() -> {
            stores = db.storeDao().all();
            List<String> names = new ArrayList<>();
            names.add("Общая");
            for (Store st : stores) names.add(st.name);
            runOnUiThread(() -> {
                ArrayAdapter<String> ad = new ArrayAdapter<>(this,
                        android.R.layout.simple_spinner_item, names);
                ad.setDropDownViewResource(
                        android.R.layout.simple_spinner_dropdown_item);
                spStore.setAdapter(ad);
                if (cur != null) selectStore();
            });
        });

        long recId = getIntent().getLongExtra("id", -1);
        if (recId > 0) {
            app.io.execute(() -> {
                Note n = db.noteDao().byId(recId);
                runOnUiThread(() -> {
                    cur = n;
                    if (cur != null) fill();
                });
            });
        }
    }

    private void fill() {
        if (cur == null) return;
        etText.setText(cur.text == null ? "" : cur.text);
        color = cur.color;
        applyColor();
        selectStore();
    }

    private void selectStore() {
        if (cur.storeName == null) {
            spStore.setSelection(0);
            return;
        }
        for (int i = 0; i < stores.size(); i++)
            if (stores.get(i).name != null
                    && stores.get(i).name.equals(cur.storeName)) {
                spStore.setSelection(i + 1);   // +1 из-за пункта «Общая»
                return;
            }
        spStore.setSelection(0);
    }

    private int colorIndex() {
        for (int i = 0; i < COLORS.length; i++)
            if (COLORS[i] == color) return i;
        return 0;
    }

    private void applyColor() {
        tvColor.setText(COLOR_NAMES[colorIndex()]);
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(color == 0 ? android.graphics.Color.WHITE : color);
        gd.setCornerRadius(8 * getResources().getDisplayMetrics().density);
        tvColor.setBackground(gd);
    }

    private void pickColor() {
        new AlertDialog.Builder(this)
                .setTitle("Цвет фона")
                .setItems(COLOR_NAMES, (d, w) -> {
                    color = COLORS[w];
                    applyColor();
                })
                .show();
    }

    private void save() {
        String text = etText.getText().toString().trim();
        if (text.isEmpty()) {
            Toast.makeText(this, "Введите текст заметки",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        final int pos = spStore.getSelectedItemPosition();
        final String store = pos <= 0
                ? null
                : (pos - 1 < stores.size() ? stores.get(pos - 1).name : null);

        final Note r = cur == null ? new Note() : cur;
        r.text = text;
        r.storeName = store;
        r.color = color;
        if (cur == null) {
            r.date = System.currentTimeMillis();
            r.pinned = 0;
            r.id = 0;
        }
        app.io.execute(() -> {
            if (cur == null) {
                db.noteDao().insert(r);
            } else {
                db.noteDao().update(r);
            }
            runOnUiThread(() -> {
                Toast.makeText(this, "Сохранено", Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }

    private static String txt(String s) {
        return s == null ? "" : s.trim();
    }

    private boolean isDirty() {
        if (cur == null) {
            return !txt(etText.getText().toString()).isEmpty()
                    || color != 0;
        }
        int pos = spStore.getSelectedItemPosition();
        String store = pos <= 0 ? null
                : (pos - 1 < stores.size() ? stores.get(pos - 1).name : null);
        boolean sameStore = store == null
                ? cur.storeName == null
                : store.equals(cur.storeName);
        return !txt(etText.getText().toString()).equals(txt(cur.text))
                || color != cur.color
                || !sameStore;
    }

    private void cancel() {
        if (isDirty()) {
            new AlertDialog.Builder(this)
                    .setMessage("Закрыть без сохранения?")
                    .setPositiveButton("Не сохранять", (d, w) -> finish())
                    .setNegativeButton("Остаться", null)
                    .show();
        } else {
            finish();
        }
    }
}
