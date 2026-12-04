package com.example.raspred.io;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.graphics.Typeface;

import com.example.raspred.data.Afhn;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AfhnPdfHelper {

    private static final int PAGE_W = 595, PAGE_H = 841;
    private static final float X0 = 70, X1 = 507;    // рабочая зона бланка
    private static final float CX = (X0 + X1) / 2f;  // центр строки

    public static File build(Context c, Afhn a, String stName) throws Exception {
        PdfDocument doc = new PdfDocument();
        PdfDocument.Page page = doc.startPage(
                new PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create());
        Canvas cv = page.getCanvas();

        Paint f18  = font(18, false);
        Paint f16  = font(16, false);
        Paint f125 = font(12.5f, false);
        Paint f11  = font(11, false);
        Paint f9   = font(9, false);
        Paint ln   = new Paint();
        ln.setColor(Color.BLACK);
        ln.setStrokeWidth(0.75f);

        SimpleDateFormat df = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
        String date = df.format(new Date(a.fixedDate));
        String engPos  = pref(c, "afhn_eng_pos",  "Инженер ДТО");
        String engName = pref(c, "afhn_eng_name", "Попов С. А.");
        String zgiPos  = pref(c, "afhn_zgi_pos",  "ЗГИ ДТО");
        String zgiName = pref(c, "afhn_zgi_name", "Прончило Е. В.");


        // Заголовок — крупный текст без рамки (как в шаблоне)
        cv.drawText("Акт фиксации неисправности ТМЦ от " + date, 78, 79, f18);

        // Магазин: значение над линией, подсказка под линией
        String store = safe(a.storeName)
                + (empty(a.storeAddress) ? "" : " " + safe(a.storeAddress));
        centered(cv, store, f11, 107.5f, CX);
        rule(cv, ln, 111, X0, X1);
        centered(cv, "Магазин (Номер и адрес)", f9, 120.5f, CX);

        // ТМЦ: значение над линией, подсказка под линией
        String tmc = safe(a.tmcCode)
                + (empty(a.tmcName) ? "" : " " + safe(a.tmcName));
        List<String> tl = wrap(tmc, f125, X1 - X0 - 20);
        Paint tf = f125;
        if (tl.size() > 2) {              // длиннее двух строк — мельчаем
            tf = f9;
            tl = wrap(tmc, f9, X1 - X0 - 20);
        }
        if (tl.isEmpty()) tl = java.util.Arrays.asList("");
        float tSp = tf == f125 ? 13.5f : 11f;   // межстрочный шаг
        float tyTmc = 152.5f - (tl.size() - 1) * tSp;
        for (String s2 : tl) {
            centered(cv, s2, tf, tyTmc, CX);
            tyTmc += tSp;
        }

        rule(cv, ln, 157, X0, X1);
        centered(cv, "Код и наименование ТМЦ", f9, 166.5f, CX);

        // Заголовок блока дефекта
        centered(cv, "Описание неисправности", f16, 192.5f, CX);

        // Бокс дефекта: линии сверху/снизу + боковые стенки
        box(cv, ln, X0, 197, X1, 278);
        List<String> lines = wrap(safe(a.defect), f11, X1 - X0 - 48);
        float ty = 197 + (81 - lines.size() * 13.5f) / 2f + 10.5f;
        for (String s : lines) {
            centered(cv, s, f11, ty, CX);
            ty += 13.5f;
        }

        centered(cv, "Заполняется системным администратором", f9, 289, CX);

        centered(cv, "Комментарий", f16, 342.5f, CX);

        // Пустой бокс комментария
        box(cv, ln, X0, 347, X1, 428);

        centered(cv, "Заполняется Инженером ДТО", f9, 438.5f, CX);

        centered(cv, "Комиссия в составе:", f16, 487, CX);

        // Колонки комиссии: должность 70–214, ФИО 214–403, подпись 435–507
        float fio0 = 214, fio1 = 403, sig0 = 435, sig1 = 507;
        float fioC = (fio0 + fio1) / 2f, sigC = (sig0 + sig1) / 2f;
        float roleC = (X0 + fio0) / 2f;

        // Блок 1 — Системотехник (с подписью)
        commissionBlock(cv, ln, f11, f9, "Системотехник", safe(stName),
                fioC, sigC, roleC, 527, 0);
        drawSignature(c, cv, 527, sig0, sig1);

        // Блок 2 — Инженер ДТО (из настроек)
        commissionBlock(cv, ln, f11, f9, engPos, engName,
                fioC, sigC, roleC, 586, 0);

        // Блок 3 — ЗГИ ДТО (из настроек)
        commissionBlock(cv, ln, f11, f9, zgiPos, zgiName,
                fioC, sigC, roleC, 631.7f, 0);


        doc.finishPage(page);
        File out = new File(c.getCacheDir(), fileName(a, stName));
        FileOutputStream fo = new FileOutputStream(out);
        doc.writeTo(fo);
        fo.close();
        doc.close();
        return out;
    }
    private static String firstToken(String s) {
        if (s == null) return "";
        String t = s.trim();
        if (t.isEmpty()) return "";
        return t.split("\\s+")[0];
    }

    private static String fileName(Afhn a, String stName) {
        String tmcWord = empty(a.tmcName) ? firstToken(a.tmcCode) : firstToken(a.tmcName);
        String name = (firstToken(a.storeName) + " " + tmcWord + " "
                + firstToken(stName)).trim();
        return name.replaceAll("[\\\\/:*?\"<>|]", "") + ".pdf";
    }

    /** Значение из настроек; пустое = дефолт из шаблона */
    private static String pref(Context c, String key, String def) {
        String v = c.getSharedPreferences("app", Context.MODE_PRIVATE)
                .getString(key, "").trim();
        return v.isEmpty() ? def : v;
    }

    /** Блок комиссии: должность и имя над линией, подсказки под ней */
    private static void commissionBlock(Canvas cv, Paint ln,
                                        Paint f11, Paint f9,
                                        String role, String name,
                                        float fioC, float sigC, float roleC,
                                        float lineY, float pad) {
        centered(cv, role, f11, lineY - 5, roleC);
        centered(cv, name, f11, lineY - 4.5f, fioC);
        rule(cv, ln, lineY, 214, 403);
        rule(cv, ln, lineY, 435, 507);
        centered(cv, "Ф.И.О.", f9, lineY + 9.4f, fioC);
        centered(cv, "Подпись", f9, lineY + 9.4f, sigC);
    }

    /** Подпись СТ над линией подписи: зона 66×40, центрирована.
     *  PNG держится в 4-кратном разрешении и рисуется со сглаживанием —
     *  иначе растеризатор PDF даёт «пиксельный арт» */
    private static void drawSignature(Context c, Canvas cv,
                                      float lineY, float x0, float x1) {
        File f = new File(c.getFilesDir(), "signature.png");
        if (!f.exists()) return;
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inScaled = false;
        Bitmap bm = BitmapFactory.decodeFile(f.getAbsolutePath(), o);
        if (bm == null) return;
        float boxW = x1 - x0 - 6, boxH = 40;
        float w = boxW, h = w * bm.getHeight() / (float) bm.getWidth();
        if (h > boxH) {
            h = boxH;
            w = h * bm.getWidth() / (float) bm.getHeight();
        }
        // заготовка в 4-кратном размере (≈288 dpi при печати зоны 66×40 pt)
        int pw = Math.max(1, Math.round(w * 4));
        int ph = Math.max(1, Math.round(h * 4));
        Bitmap sc = Bitmap.createScaledBitmap(bm, pw, ph, true);
        Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        float dx = x0 + (x1 - x0 - w) / 2f;
        android.graphics.Rect src = new android.graphics.Rect(
                0, 0, sc.getWidth(), sc.getHeight());
        android.graphics.RectF dst = new android.graphics.RectF(
                dx, lineY - h - 2, dx + w, lineY - 2);
        cv.drawBitmap(sc, src, dst, bp);
    }

    /** Горизонтальная линия */
    private static void rule(Canvas cv, Paint ln, float y, float x0, float x1) {
        cv.drawLine(x0, y, x1, y, ln);
    }

    /** Прямоугольник из четырёх линий (бокс дефекта/комментария) */
    private static void box(Canvas cv, Paint ln, float x0, float y0,
                            float x1, float y1) {
        rule(cv, ln, y0, x0, x1);
        rule(cv, ln, y1, x0, x1);
        cv.drawLine(x0, y0, x0, y1, ln);
        cv.drawLine(x1, y0, x1, y1, ln);
    }

    /** Центрированный текст по базовой линии baseline */
    private static void centered(Canvas cv, String s, Paint p,
                                 float baseline, float cx) {
        cv.drawText(s, cx - p.measureText(s) / 2f, baseline, p);
    }

    private static Paint font(float size, boolean bold) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(size);
        p.setTypeface(bold
                ? Typeface.create("sans-serif", Typeface.BOLD)
                : Typeface.DEFAULT);
        p.setColor(Color.BLACK);
        return p;
    }

    private static List<String> wrap(String s, Paint p, float maxW) {
        List<String> out = new ArrayList<>();
        if (s == null || s.trim().isEmpty()) return out;
        for (String para : s.trim().split("\n")) {
            String cur = "";
            for (String w : para.trim().split(" ")) {
                String t = cur.isEmpty() ? w : cur + " " + w;
                if (p.measureText(t) > maxW && !cur.isEmpty()) {
                    out.add(cur);
                    cur = w;
                } else {
                    cur = t;
                }
            }
            out.add(cur);
        }
        return out;
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    private static boolean empty(String s) {
        return s == null || s.trim().isEmpty();
    }
}
