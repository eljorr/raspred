package com.example.raspred.io;

import android.content.Context;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class UpdateChecker {

    /** Файл с описанием последней версии (правится при каждом выпуске) */
    public static final String UPDATE_URL =
            "https://raw.githubusercontent.com/eljorr/raspred/main/update.json";

    public static class Info {
        public int versionCode;
        public String versionName;
        public String apkUrl;
        public String notes;
    }

    public interface Callback {
        void onResult(Info info, String error);
    }

    /** Колбэк прогресса: read/total — байты; total = -1, если размер неизвестен */
    public interface Progress {
        void onProgress(long read, long total);
    }

    /** Загрузить описание последней версии; вызывать в фоне */
    public static void fetch(Callback cb) {
        try {
            // ?t=... — защита от кэшей GitHub CDN и оператора связи
            HttpURLConnection con = (HttpURLConnection) new URL(
                    UPDATE_URL + "?t=" + System.currentTimeMillis()).openConnection();
            con.setConnectTimeout(8000);
            con.setReadTimeout(8000);
            try (InputStream in = con.getInputStream()) {
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                JSONObject j = new JSONObject(
                        new String(bo.toByteArray(), StandardCharsets.UTF_8));
                Info i = new Info();
                i.versionCode = j.getInt("versionCode");
                i.versionName = j.getString("versionName");
                i.apkUrl = j.getString("apkUrl");
                i.notes = j.optString("notes", "");
                cb.onResult(i, null);
            }
        } catch (Exception e) {
            cb.onResult(null, e.getMessage());
        }
    }

    /** Старая сигнатура — без прогресса (совместимость) */
    public static File download(Context c, Info info) throws Exception {
        return download(c, info, null, null);
    }

    /** Скачать APK в приватную папку; вызывать в фоне.
     *  p — колбэк прогресса (может быть null),
     *  cancel — флаг отмены из UI-потока (может быть null) */
    public static File download(Context c, Info info, Progress p,
                                java.util.concurrent.atomic.AtomicBoolean cancel)
            throws Exception {
        HttpURLConnection con = (HttpURLConnection)
                new URL(info.apkUrl).openConnection();
        con.setConnectTimeout(8000);
        con.setReadTimeout(30000);
        con.setInstanceFollowRedirects(true);
        long total = con.getContentLengthLong();
        File out = new File(c.getFilesDir(), "update.apk");
        try (InputStream in = con.getInputStream();
             OutputStream os = new FileOutputStream(out)) {
            byte[] buf = new byte[8192];
            long read = 0;
            int n;
            while ((n = in.read(buf)) > 0) {
                if (cancel != null && cancel.get())
                    throw new java.io.IOException("Загрузка отменена");
                os.write(buf, 0, n);
                read += n;
                if (p != null) p.onProgress(read, total);
            }
        } catch (Exception e) {
            out.delete();   // не оставляем недокачанный файл
            throw e;
        }
        return out;
    }

}
