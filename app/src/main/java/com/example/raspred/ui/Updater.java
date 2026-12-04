package com.example.raspred.io;

import android.app.Activity;
import android.content.Context;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.example.raspred.App;
import com.example.raspred.BuildConfig;

import java.io.File;

public class Updater {

    /** Автопроверка при запуске: не чаще раза в сутки, при ошибке — тихо */
    public static void autoCheck(final Activity act, final App app) {
        final android.content.SharedPreferences p =
                act.getSharedPreferences("app", Context.MODE_PRIVATE);
        long last = p.getLong("upd_last_check", 0);
        if (System.currentTimeMillis() - last < 24L * 3600 * 1000) return;
        app.io.execute(() -> UpdateChecker.fetch((info, err) -> {
            if (err != null) return;   // нет сети/шаблон недоступен — молча
            p.edit().putLong("upd_last_check",
                    System.currentTimeMillis()).apply();
            if (info.versionCode <= BuildConfig.VERSION_CODE) return;
            act.runOnUiThread(() -> offer(act, app, info));
        }));
    }

    /** Диалог «Установить / Позже» — общий для автопроверки и настроек */
    public static void offer(final Activity act, final App app,
                             final UpdateChecker.Info info) {
        new android.app.AlertDialog.Builder(act)
                .setTitle("Доступно обновление " + info.versionName)
                .setMessage(info.notes.isEmpty()
                        ? "Установить обновление?" : info.notes)
                .setPositiveButton("Установить",
                        (d, w) -> startDownload(act, app, info))
                .setNegativeButton("Позже", null)
                .show();
    }

    /** Окно прогресса + скачивание; вызывается после подтверждения */
    public static void startDownload(final Activity act, final App app,
                                     final UpdateChecker.Info info) {
        final java.util.concurrent.atomic.AtomicBoolean cancelled =
                new java.util.concurrent.atomic.AtomicBoolean(false);
        final int pad = (int) (20 * act.getResources().getDisplayMetrics().density);
        final LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad, pad, pad);
        final android.widget.ProgressBar bar = new android.widget.ProgressBar(
                act, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        final TextView tvP = new TextView(act);
        tvP.setText("Подготовка…");
        tvP.setPadding(0, pad / 2, 0, 0);
        box.addView(bar);
        box.addView(tvP);
        final android.app.AlertDialog pd =
                new android.app.AlertDialog.Builder(act)
                        .setTitle("Загрузка обновления")
                        .setView(box)
                        .setCancelable(false)
                        .setNegativeButton("Отмена",
                                (dd, ww) -> cancelled.set(true))
                        .create();
        pd.show();
        app.io.execute(() -> {
            try {
                final File apk = UpdateChecker.download(act, info,
                        (read, total) -> act.runOnUiThread(() -> {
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
                act.runOnUiThread(() -> {
                    pd.dismiss();
                    install(act, apk);
                });
            } catch (Exception e) {
                act.runOnUiThread(() -> {
                    pd.dismiss();
                    if (!cancelled.get())
                        Toast.makeText(act,
                                "Ошибка загрузки: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private static void install(Context c, File apk) {
        if (android.os.Build.VERSION.SDK_INT >= 26
                && !c.getPackageManager().canRequestPackageInstalls()) {
            Toast.makeText(c,
                    "Разрешите установку для этого приложения и повторите",
                    Toast.LENGTH_LONG).show();
            android.content.Intent s = new android.content.Intent(
                    android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
            s.setData(android.net.Uri.parse("package:" + c.getPackageName()));
            try { c.startActivity(s); } catch (Exception ignored) { }
            return;
        }
        try {
            android.net.Uri uri = androidx.core.content.FileProvider
                    .getUriForFile(c, c.getPackageName() + ".fileprovider", apk);
            android.content.Intent i = new android.content.Intent(
                    android.content.Intent.ACTION_INSTALL_PACKAGE);
            i.setDataAndType(uri, "application/vnd.android.package-archive");
            i.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
            c.startActivity(i);
        } catch (Exception e) {
            Toast.makeText(c, "Ошибка запуска установки: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }
}
