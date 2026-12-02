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

    /** Скачать APK в приватную папку; вызывать в фоне */
    public static File download(Context c, Info info) throws Exception {
        HttpURLConnection con = (HttpURLConnection)
                new URL(info.apkUrl).openConnection();
        con.setConnectTimeout(8000);
        con.setReadTimeout(30000);
        con.setInstanceFollowRedirects(true);
        File out = new File(c.getFilesDir(), "update.apk");
        try (InputStream in = con.getInputStream();
             OutputStream os = new FileOutputStream(out)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
        }
        return out;
    }
}
