package com.example.raspred.io;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;

import com.example.raspred.data.Afhn;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AfhnPdfHelper {

    private static final int W = 595, H = 842, M = 40;

    public static File build(Context c, Afhn a, String stName) throws Exception {
        PdfDocument doc = new PdfDocument();
        PdfDocument.Page page = doc.startPage(
                new PdfDocument.PageInfo.Builder(W, H, 1).create());
        Canvas cv = page.getCanvas();

        Paint bold14 = paint(14, true);
        Paint bold13 = paint(13, true);
        Paint bold12 = paint(12, true);
        Paint body = paint(12, false);
        Paint small = paint(9, false);
        small.setColor(Color.GRAY);

        SimpleDateFormat f = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
        String date = f.format(new Date(a.fixedDate));

        int y = 60;
        String title = "Акт фиксации неисправности ТМЦ от " + date;
        cv.drawText(title, (W - bold13.measureText(title)) / 2f, y, bold13);

        y = 95;
        String store = safe(a.storeName)
                + (empty(a.storeAddress) ? "" : " " + safe(a.storeAddress));
        cv.drawText(store, M, y, bold14);
        y += 14;
        cv.drawText("Магазин (Номер и адрес)", M, y, small);

        y += 26;
        String tmc = safe(a.tmcCode)
                + (empty(a.tmcName) ? "" : " " + safe(a.tmcName));
        cv.drawText(tmc, M, y, bold14);
        y += 14;
        cv.drawText("Код и наименование ТМЦ", M, y, small);

        y += 30;
        cv.drawText("Описание неисправности", M, y, bold13);
        y += 18;
        for (String line : wrap(a.defect, body, W - 2 * M)) {
            cv.drawText(line, M, y, body);
            y += 16;
        }
        y += 4;
        cv.drawText("Заполняется системным администратором", M, y, small);

        y += 32;
        y = labelLine(cv, "Системотехник", y, body);
        y = labelLine(cv, "Инженер ДТО", y, body);
        y = labelLine(cv, "ЗГИ ДТО", y, body);

        y += 30;
        cv.drawText("Комментарий", M, y, bold13);
        y += 16;
        cv.drawText("Заполняется Инженером ДТО", M, y, small);

        y += 42;
        cv.drawText("Комиссия в составе:", M, y, bold13);
        y += 28;
        y = signBlock(cv, safe(stName), y, true, c);
        y = signBlock(cv, "Попов С. А.", y, false, c);
        y = signBlock(cv, "Прончило Е. В.", y, false, c);

        doc.finishPage(page);
        File out = new File(c.getCacheDir(), "АФН_" + date + ".pdf");
        FileOutputStream fo = new FileOutputStream(out);
        doc.writeTo(fo);
        fo.close();
        doc.close();
        return out;
    }

    private static Paint paint(int size, boolean bold) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(size);
        p.setTypeface(bold
                ? Typeface.create("sans-serif", Typeface.BOLD)
                : Typeface.DEFAULT);
        p.setColor(Color.BLACK);
        return p;
    }

    private static Paint linePaint() {
        Paint p = new Paint();
        p.setColor(Color.BLACK);
        p.setStrokeWidth(1f);
        return p;
    }

    private static int labelLine(Canvas cv, String label, int y, Paint p) {
        cv.drawText(label, M, y, p);
        float lw = p.measureText(label);
        cv.drawLine(M + lw + 10, y + 3, W - M, y + 3, linePaint());
        return y + 28;
    }

    private static int signBlock(Canvas cv, String name, int y,
                                 boolean withSign, Context c) {
        Paint small = paint(9, false);
        small.setColor(Color.GRAY);
        cv.drawText(name, M, y, paint(12, true));

        int lineY = y + 34;
        if (withSign) {
            File f = new File(c.getFilesDir(), "signature.png");
            Bitmap bm = f.exists() ? BitmapFactory.decodeFile(f.getAbsolutePath()) : null;
            if (bm != null) {
                int tw = 140;
                int th = Math.round(tw * bm.getHeight() / (float) bm.getWidth());
                if (th > 30) {
                    th = 30;
                    tw = Math.round(th * bm.getWidth() / (float) bm.getHeight());
                }
                Bitmap sc = Bitmap.createScaledBitmap(bm, tw, th, true);
                cv.drawBitmap(sc, M, lineY - th - 2, null);
            }
        }
        cv.drawLine(M, lineY, W - M - 40, lineY, linePaint());
        cv.drawText("Подпись", M, lineY + 12, small);
        return lineY + 36;
    }

    private static List<String> wrap(String s, Paint p, int maxW) {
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
