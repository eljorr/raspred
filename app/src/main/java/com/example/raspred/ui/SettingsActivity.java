package com.example.raspred.ui;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.widget.SwitchCompat;

import android.view.View;
import android.widget.Toast;
import android.widget.EditText;
import android.text.Editable;
import android.text.TextWatcher;
import android.graphics.BitmapFactory;
import android.widget.ImageView;
import android.widget.Button;
import android.widget.LinearLayout;

import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;

import com.example.raspred.App;
import com.example.raspred.R;
import com.example.raspred.data.AppDatabase;
import com.example.raspred.io.ImportHelper;
import com.example.raspred.BuildConfig;
import com.example.raspred.io.UpdateChecker;
import android.widget.TextView;

import java.io.File;
import androidx.appcompat.app.AlertDialog;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

import java.util.List;

public class SettingsActivity extends BaseNavActivity {

    private App app;
    private AppDatabase db;
    private static final int REQ_BACKUP = 201;
    private static final int REQ_RESTORE = 202;
    private static final int REQ_SIGNATURE = 401;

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

        findViewById(R.id.rowBackup).setOnClickListener(v -> {
            String fn = "raspred_backup_"
                    + new java.text.SimpleDateFormat("dd.MM.yyyy",
                    java.util.Locale.getDefault()).format(new java.util.Date())
                    + ".db";
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("application/octet-stream");
            i.putExtra(Intent.EXTRA_TITLE, fn);
            try {
                startActivityForResult(i, REQ_BACKUP);
            } catch (Exception e) {
                Toast.makeText(this, "Нет файлового менеджера", Toast.LENGTH_SHORT).show();
            }
        });

        findViewById(R.id.rowRestore).setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle("Восстановить из копии")
                        .setMessage("Текущие данные будут заменены содержимым "
                                + "файла копии. Продолжить?")
                        .setPositiveButton("Восстановить", (d, w) -> requestRestore())
                        .setNegativeButton("Отмена", null)
                        .show());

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
        final android.content.SharedPreferences prefs =
                getSharedPreferences("app", MODE_PRIVATE);
        EditText etStName = findViewById(R.id.etStName);
        EditText etStPhone = findViewById(R.id.etStPhone);
        etStName.setText(prefs.getString("st_name", ""));
        etStPhone.setText(prefs.getString("st_phone", ""));
        etStName.addTextChangedListener(savePrefs(prefs, "st_name"));
        etStPhone.addTextChangedListener(savePrefs(prefs, "st_phone"));
        findViewById(R.id.btnSignature).setOnClickListener(v ->
                startActivityForResult(new Intent(this, SignatureActivity.class),
                        REQ_SIGNATURE));

        EditText etEngPos = findViewById(R.id.etEngPos);
        EditText etEngName = findViewById(R.id.etEngName);
        EditText etZgiPos = findViewById(R.id.etZgiPos);
        EditText etZgiName = findViewById(R.id.etZgiName);
        // показываем сохранённое или дефолт
        etEngPos.setText(orDefault(prefs, "afhn_eng_pos", "Инженер ДТО"));
        etEngName.setText(orDefault(prefs, "afhn_eng_name", "Попов С. А."));
        etZgiPos.setText(orDefault(prefs, "afhn_zgi_pos", "ЗГИ ДТО"));
        etZgiName.setText(orDefault(prefs, "afhn_zgi_name", "Прончило Е. В."));

        etEngPos.addTextChangedListener(savePrefs(prefs, "afhn_eng_pos"));
        etEngName.addTextChangedListener(savePrefs(prefs, "afhn_eng_name"));
        etZgiPos.addTextChangedListener(savePrefs(prefs, "afhn_zgi_pos"));
        etZgiName.addTextChangedListener(savePrefs(prefs, "afhn_zgi_name"));

        TextView tvCommissionToggle = findViewById(R.id.tvCommissionToggle);
        final LinearLayout llCommission = findViewById(R.id.llCommission);
        tvCommissionToggle.setOnClickListener(v -> {
            boolean show = llCommission.getVisibility() != View.VISIBLE;
            llCommission.setVisibility(show ? View.VISIBLE : View.GONE);
            tvCommissionToggle.setText(show
                    ? "Состав комиссии АФН ▴" : "Состав комиссии АФН ▾");
        });

        findViewById(R.id.rowUpdate).setOnClickListener(v -> {
            Toast.makeText(this, "Проверяю обновления…", Toast.LENGTH_SHORT).show();
            app.io.execute(() -> UpdateChecker.fetch((info, err) -> {
                if (err != null) {
                    runOnUiThread(() -> Toast.makeText(this,
                            "Не удалось проверить обновления: " + err,
                            Toast.LENGTH_LONG).show());
                    return;
                }
                runOnUiThread(() -> {
                    if (info.versionCode <= BuildConfig.VERSION_CODE) {
                        Toast.makeText(this,
                                "У вас последняя версия (" + BuildConfig.VERSION_NAME + ")",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    new AlertDialog.Builder(this)
                            .setTitle("Доступно обновление " + info.versionName)
                            .setMessage(info.notes.isEmpty()
                                    ? "Установить обновление?" : info.notes)
                            .setPositiveButton("Установить", (d, w) -> startDownload(info))
                            .setNegativeButton("Позже", null)
                            .show();
                });
            }));
        });

        TextView tvVersion = findViewById(R.id.tvVersion);
        tvVersion.setText("Версия " + BuildConfig.VERSION_NAME);
    }

    private void install(Context c, File apk) {
        if (android.os.Build.VERSION.SDK_INT >= 26
                && !getPackageManager().canRequestPackageInstalls()) {
            Toast.makeText(this,
                    "Разрешите установку для этого приложения и повторите",
                    Toast.LENGTH_LONG).show();
            Intent s = new Intent(android.provider.Settings
                    .ACTION_MANAGE_UNKNOWN_APP_SOURCES);
            s.setData(android.net.Uri.parse("package:" + getPackageName()));
            try { startActivity(s); } catch (Exception ignored) { }
            return;
        }
        try {
            android.net.Uri uri = androidx.core.content.FileProvider.getUriForFile(c,
                    c.getPackageName() + ".fileprovider", apk);
            Intent i = new Intent(Intent.ACTION_INSTALL_PACKAGE);
            i.setDataAndType(uri, "application/vnd.android.package-archive");
            i.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "Ошибка запуска установки: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    /** Окно прогресса + скачивание; вызывается после подтверждения «Установить» */
    private void startDownload(UpdateChecker.Info info) {
        final java.util.concurrent.atomic.AtomicBoolean cancelled =
                new java.util.concurrent.atomic.AtomicBoolean(false);
        final int pad = (int) (20 * getResources().getDisplayMetrics().density);
        final LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad, pad, pad);
        final android.widget.ProgressBar bar = new android.widget.ProgressBar(
                this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        final TextView tvP = new TextView(this);
        tvP.setText("Подготовка…");
        tvP.setPadding(0, pad / 2, 0, 0);
        box.addView(bar);
        box.addView(tvP);
        final android.app.AlertDialog pd =
                new android.app.AlertDialog.Builder(this)
                        .setTitle("Загрузка обновления")
                        .setView(box)
                        .setCancelable(false)
                        .setNegativeButton("Отмена",
                                (dd, ww) -> cancelled.set(true))
                        .create();
        pd.show();
        app.io.execute(() -> {
            try {
                final File apk = UpdateChecker.download(this, info,
                        (read, total) -> runOnUiThread(() -> {
                            if (total > 0) {
                                int pct = (int) (read * 100 / total);
                                bar.setIndeterminate(false);
                                bar.setProgress(pct);
                                tvP.setText(String.format(java.util.Locale.US,
                                        "%.1f из %.1f МБ (%d%%)",
                                        read / 1048576.0,
                                        total / 1048576.0, pct));
                            } else {
                                bar.setIndeterminate(true);
                                tvP.setText(String.format(java.util.Locale.US,
                                        "%.1f МБ", read / 1048576.0));
                            }
                        }), cancelled);
                if (cancelled.get()) return;
                runOnUiThread(() -> {
                    pd.dismiss();
                    install(this, apk);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    pd.dismiss();
                    if (!cancelled.get())
                        Toast.makeText(this,
                                "Ошибка загрузки: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void requestRestore() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        try {
            startActivityForResult(Intent.createChooser(i, "Выберите файл копии"),
                    REQ_RESTORE);
        } catch (Exception e) {
            Toast.makeText(this, "Нет файлового менеджера", Toast.LENGTH_SHORT).show();
        }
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
    private static String orDefault(android.content.SharedPreferences p,
                                    String key, String def) {
        String v = p.getString(key, "").trim();
        return v.isEmpty() ? def : v;
    }
    private static void putEntry(java.util.zip.ZipOutputStream zo, String name,
                                 InputStream in) throws Exception {
        zo.putNextEntry(new java.util.zip.ZipEntry(name));
        copyStream(in, zo);
        zo.closeEntry();
    }

    private static void copyStream(InputStream in, OutputStream out) throws Exception {
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
    }

    private TextWatcher savePrefs(final android.content.SharedPreferences prefs,
                                  final String key) {
        return new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                prefs.edit().putString(key, s.toString().trim()).apply();
            }
        };
    }

    @Override
    protected void onResume() {
        super.onResume();
        ImageView iv = findViewById(R.id.ivSignature);
        Button b = findViewById(R.id.btnSignature);
        File f = new File(getFilesDir(), "signature.png");
        if (f.exists()) {
            iv.setImageBitmap(BitmapFactory.decodeFile(f.getAbsolutePath()));
            b.setText("Заменить подпись");
        } else {
            iv.setImageBitmap(null);
            b.setText("Нарисовать подпись");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        if (requestCode == REQ_BACKUP) {
            Toast.makeText(this, "Сохраняю копию…", Toast.LENGTH_SHORT).show();
            app.io.execute(() -> {
                try {
                    // переносим всё из WAL в основной файл, чтобы копия была полной
                    android.database.Cursor ck =
                            db.getOpenHelper().getWritableDatabase()
                                    .query("PRAGMA wal_checkpoint(FULL)");
                    ck.moveToFirst();
                    ck.close();
                    try (java.util.zip.ZipOutputStream zo =
                                 new java.util.zip.ZipOutputStream(
                                         getContentResolver().openOutputStream(data.getData()))) {
                        putEntry(zo, "raspred.db",
                                new FileInputStream(getDatabasePath("raspred.db")));
                        // все настройки приложения одним файлом
                        org.json.JSONObject jp = new org.json.JSONObject();
                        for (java.util.Map.Entry<String, ?> e : getSharedPreferences(
                                "app", MODE_PRIVATE).getAll().entrySet())
                            jp.put(e.getKey(), String.valueOf(e.getValue()));
                        zo.putNextEntry(new java.util.zip.ZipEntry("prefs.json"));
                        zo.write(jp.toString().getBytes("UTF-8"));
                        zo.closeEntry();
                        File sig = new File(getFilesDir(), "signature.png");
                        if (sig.exists())
                            putEntry(zo, "signature.png", new FileInputStream(sig));
                        File phdir = new File(getFilesDir(), "photos");
                        File[] phs = phdir.listFiles();
                        if (phs != null)
                            for (File p : phs)
                                if (p.isFile())
                                    putEntry(zo, "photos/" + p.getName(),
                                            new FileInputStream(p));

                    }
                    runOnUiThread(() -> Toast.makeText(this,
                            "Копия сохранена", Toast.LENGTH_SHORT).show());
                } catch (Exception e) {
                    runOnUiThread(() -> Toast.makeText(this,
                            "Ошибка копии: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                }
            });
            return;
        }

        if (requestCode == REQ_RESTORE) {
            final android.net.Uri uri = data.getData();
            app.io.execute(() -> {
                try (InputStream in = getContentResolver().openInputStream(uri)) {
                    File tmp = new File(getCacheDir(), "restore.bin");
                    try (OutputStream out = new FileOutputStream(tmp)) {
                        copyStream(in, out);
                    }
                    // новый формат — zip (база + настройки + подпись),
                    // старый — чистый файл базы; поддерживаем оба
                    boolean isZip;
                    try (InputStream zi = new FileInputStream(tmp)) {
                        byte[] m = new byte[2];
                        isZip = zi.read(m) == 2 && m[0] == 'P' && m[1] == 'K';
                    }
                    AppDatabase.closeInstance();
                    File dbFile = getDatabasePath("raspred.db");
                    new File(dbFile.getParentFile(), "raspred.db-wal").delete();
                    new File(dbFile.getParentFile(), "raspred.db-shm").delete();
                    org.json.JSONObject jp = null;
                    if (isZip) {
                        try (java.util.zip.ZipInputStream zin =
                                     new java.util.zip.ZipInputStream(new FileInputStream(tmp))) {
                            java.util.zip.ZipEntry ze;
                            while ((ze = zin.getNextEntry()) != null) {
                                if (ze.getName().equals("raspred.db")) {
                                    try (OutputStream out =
                                                 new FileOutputStream(dbFile)) {
                                        copyStream(zin, out);
                                    }
                                } else if (ze.getName().equals("signature.png")) {
                                    try (OutputStream out =
                                                 new FileOutputStream(
                                                         new File(getFilesDir(),
                                                                 "signature.png"))) {
                                        copyStream(zin, out);
                                    }
                                } else if (ze.getName().equals("prefs.json")) {
                                    java.io.ByteArrayOutputStream bo =
                                            new java.io.ByteArrayOutputStream();
                                    copyStream(zin, bo);
                                    jp = new org.json.JSONObject(bo.toString("UTF-8"));
                                } else if (ze.getName().startsWith("photos/")) {
                                    File pdir = new File(getFilesDir(), "photos");
                                    if (!pdir.exists()) pdir.mkdirs();
                                    String fn = ze.getName().substring(
                                            "photos/".length());
                                    if (!fn.isEmpty())
                                        try (OutputStream out =
                                                     new FileOutputStream(
                                                             new File(pdir, fn))) {
                                            copyStream(zin, out);
                                        }
                                }
                            }
                        }
                        if (jp != null) {
                            android.content.SharedPreferences.Editor ed =
                                    getSharedPreferences("app", MODE_PRIVATE).edit();
                            ed.clear();
                            java.util.Iterator<String> it = jp.keys();
                            while (it.hasNext()) {
                                String k = it.next();
                                if (k.equals("dark_theme"))
                                    ed.putBoolean(k, "true".equals(jp.getString(k)));
                                else
                                    ed.putString(k, jp.getString(k));
                            }
                            ed.apply();
                        }
                    } else {
                        try (InputStream tin = new FileInputStream(tmp);
                             OutputStream out = new FileOutputStream(dbFile)) {
                            copyStream(tin, out);
                        }
                    }
                    tmp.delete();
                    runOnUiThread(() -> {
                        Toast.makeText(this, "База восстановлена", Toast.LENGTH_SHORT).show();
                        new android.os.Handler(android.os.Looper.getMainLooper())
                                .postDelayed(() -> {
                                    Intent i = getPackageManager()
                                            .getLaunchIntentForPackage(getPackageName());
                                    if (i != null)
                                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                                                | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                    startActivity(i);
                                    Runtime.getRuntime().exit(0);
                                }, 800);
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> Toast.makeText(this,
                            "Ошибка восстановления: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show());
                }
            });
            return;
        }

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
