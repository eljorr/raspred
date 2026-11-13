package com.example.raspred.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import androidx.appcompat.widget.SwitchCompat;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.example.raspred.App;
import com.example.raspred.R;
import com.example.raspred.data.AppDatabase;
import com.example.raspred.io.ImportHelper;
import com.example.raspred.io.ReportHelper;
import com.example.raspred.data.Record;

import java.io.File;


import java.io.InputStream;
import java.util.List;

public class SettingsActivity extends BaseNavActivity {

    private App app;
    private AppDatabase db;
    private int importCode = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        setTitle("Настройки");

        app = (App) getApplication();
        db = AppDatabase.get(this);

        findViewById(R.id.rowImport).setOnClickListener(v ->
                requestImport(ImportHelper.TARGET_STORES));

        findViewById(R.id.rowReport).setOnClickListener(v -> {
            Toast.makeText(this, "Готовлю отчёт…", Toast.LENGTH_SHORT).show();
            app.io.execute(() -> {
                try {
                    List<Record> all = db.recordDao().all();
                    final File f = ReportHelper.build(SettingsActivity.this,
                            ReportHelper.filterReport(all));
                    runOnUiThread(() -> ReportHelper.share(SettingsActivity.this, f));
                } catch (Exception e) {
                    runOnUiThread(() -> Toast.makeText(this,
                            "Ошибка отчёта: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                }
            });
        });

        SwitchCompat sw = findViewById(R.id.swTheme);
        sw.setChecked(getSharedPreferences("app", MODE_PRIVATE)
                .getBoolean("dark_theme", false));
        sw.setOnCheckedChangeListener((b, checked) -> {
            getSharedPreferences("app", MODE_PRIVATE).edit()
                    .putBoolean("dark_theme", checked).apply();
            AppCompatDelegate.setDefaultNightMode(checked
                    ? AppCompatDelegate.MODE_NIGHT_YES
                    : AppCompatDelegate.MODE_NIGHT_NO);
        });
    }

    private void requestImport(int code) {
        importCode = code;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        try {
            startActivityForResult(Intent.createChooser(i, "Выберите файл"), code);
        } catch (Exception e) {
            Toast.makeText(this, "Нет файлового менеджера", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        try {
            InputStream is = getContentResolver().openInputStream(data.getData());
            List<List<String>> rows = ImportHelper.parse(is, data.getData().toString());
            app.io.execute(() -> {
                final int n = ImportHelper.importRows(db, rows, requestCode);
                runOnUiThread(() -> Toast.makeText(this,
                        "Загружено строк: " + n, Toast.LENGTH_SHORT).show());
            });
        } catch (Exception e) {
            Toast.makeText(this, "Ошибка чтения файла: " + e.getMessage(),
                    Toast.LENGTH_SHORT).show();
        }
    }
}
