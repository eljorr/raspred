package com.example.raspred.io;
import com.example.raspred.App;
import com.example.raspred.data.AppDatabase;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import android.widget.Toast;

import androidx.core.content.FileProvider;
import androidx.appcompat.app.AppCompatActivity;

import com.example.raspred.data.Record;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

public class ReportHelper {

    public static final String REPORT_STATUS = "Передан СВ";

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    // Отчётный набор: только «Передан СВ», по дате фиксации по возрастанию,
    // записи без даты — в конец
    public static List<Record> filterReport(List<Record> all) {
        List<Record> res = new ArrayList<>();
        for (Record r : all)
            if (REPORT_STATUS.equals(r.status)) res.add(r);
        Collections.sort(res, (a, b) -> {
            if (a.fixedDate == 0 && b.fixedDate == 0) return 0;
            if (a.fixedDate == 0) return 1;
            if (b.fixedDate == 0) return -1;
            return Long.compare(a.fixedDate, b.fixedDate);
        });
        return res;
    }

    public static File build(Context ctx, List<Record> records) throws Exception {
        Workbook wb = new XSSFWorkbook();
        Sheet sh = wb.createSheet("Лист1");

        Font hf = wb.createFont();
        hf.setFontName("Calibri");
        hf.setFontHeightInPoints((short) 14);
        CellStyle hs = wb.createCellStyle();
        hs.setFont(hf);
        hs.setAlignment(HorizontalAlignment.CENTER);
        hs.setVerticalAlignment(VerticalAlignment.CENTER);
        hs.setFillForegroundColor(
                org.apache.poi.ss.usermodel.IndexedColors.YELLOW.getIndex());
        hs.setFillPattern(
                org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND);
        setMedium(hs);

        Font nf = wb.createFont();
        nf.setFontName("Calibri");
        nf.setFontHeightInPoints((short) 11);

        CellStyle stNo = wb.createCellStyle();
        stNo.setFont(nf);
        stNo.setAlignment(HorizontalAlignment.CENTER);
        stNo.setVerticalAlignment(VerticalAlignment.CENTER);
        setThin(stNo);

        CellStyle stText = wb.createCellStyle();
        stText.setFont(nf);
        stText.setVerticalAlignment(VerticalAlignment.CENTER);
        setThin(stText);

        CellStyle stSv = wb.createCellStyle();
        stSv.setFont(nf);
        stSv.setAlignment(HorizontalAlignment.LEFT);
        stSv.setVerticalAlignment(VerticalAlignment.CENTER);
        setThin(stSv);

        CellStyle stSum = wb.createCellStyle();
        stSum.setFont(nf);
        stSum.setAlignment(HorizontalAlignment.CENTER);
        stSum.setVerticalAlignment(VerticalAlignment.CENTER);
        setThin(stSum);
        DataFormat fmt = wb.createDataFormat();
        stSum.setDataFormat(fmt.getFormat("#,##0.00\\ _₽"));

        CellStyle stDate = wb.createCellStyle();
        stDate.setFont(nf);
        stDate.setAlignment(HorizontalAlignment.CENTER);
        stDate.setVerticalAlignment(VerticalAlignment.CENTER);
        setThin(stDate);
        stDate.setDataFormat(fmt.getFormat("dd.MM.yyyy"));

        String[] head = {"№", "Адрес", "Код / Наименование ТМЦ",
                "Сумма", "Дата фиксации", "Супервайзер"};
        Row hr = sh.createRow(0);
        hr.setHeightInPoints(19.5f);
        for (int i = 0; i < head.length; i++) {
            Cell c = hr.createCell(i);
            c.setCellValue(head[i]);
            c.setCellStyle(hs);
        }

        int idx = 1;
        for (Record r : records) {
            Row row = sh.createRow(idx++);

            Cell a = row.createCell(0);
            try {
                a.setCellValue(Long.parseLong(nz(r.storeName).trim()));
            } catch (NumberFormatException e) {
                a.setCellValue(nz(r.storeName));
            }
            a.setCellStyle(stNo);

            Cell b = row.createCell(1);
            b.setCellValue(nz(r.storeAddress));
            b.setCellStyle(stText);

            Cell c = row.createCell(2);
            c.setCellValue("(КОД ТМЦ: " + nz(r.tmcCode) + ") " + nz(r.tmcName));
            c.setCellStyle(stText);

            Cell d = row.createCell(3);
            if (r.damage != null) d.setCellValue(r.damage);
            d.setCellStyle(stSum);

            Cell e = row.createCell(4);
            if (r.fixedDate > 0) e.setCellValue(new Date(r.fixedDate));
            e.setCellStyle(stDate);

            Cell f = row.createCell(5);
            f.setCellValue(nz(r.supervisor));
            f.setCellStyle(stSv);
        }

        int[] widths = {2340, 10058, 28525, 7972, 7204, 9768};
        for (int i = 0; i < widths.length; i++) sh.setColumnWidth(i, widths[i]);

        File out = new File(ctx.getCacheDir(), "ОТЧЕТ ПО РАСПРЕДАМ.xlsx");
        FileOutputStream fos = new FileOutputStream(out);
        try {
            wb.write(fos);
        } finally {
            fos.close();
            wb.close();
        }
        return out;
    }

    private static void setThin(CellStyle s) {
        s.setBorderTop(BorderStyle.THIN);
        s.setBorderBottom(BorderStyle.THIN);
        s.setBorderLeft(BorderStyle.THIN);
        s.setBorderRight(BorderStyle.THIN);
    }

    private static void setMedium(CellStyle s) {
        s.setBorderTop(BorderStyle.MEDIUM);
        s.setBorderBottom(BorderStyle.MEDIUM);
        s.setBorderLeft(BorderStyle.MEDIUM);
        s.setBorderRight(BorderStyle.MEDIUM);
    }
    /** Открыть файл в системном просмотрщике (без «поделиться») */
    public static void view(Context c, File f) {
        Uri uri = FileProvider.getUriForFile(c,
                c.getPackageName() + ".fileprovider", f);
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(uri, "application/pdf");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            c.startActivity(i);
        } catch (Exception e) {
            Toast.makeText(c, "Нет приложения для просмотра PDF",
                    Toast.LENGTH_SHORT).show();
        }
    }
    public static void share(Context c, File f) {
        share(c, f, null);
    }

    /** caption — подпись к файлу (null — поведение отчёта, как раньше) */
    public static void share(Context c, File f, String caption) {
        Uri uri = FileProvider.getUriForFile(c,
                c.getPackageName() + ".fileprovider", f);
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType(mimeOf(f));
        i.putExtra(Intent.EXTRA_STREAM, uri);
        if (caption != null) {
            i.putExtra(Intent.EXTRA_SUBJECT, caption);
            i.putExtra(Intent.EXTRA_TEXT, caption);
        } else {
            i.putExtra(Intent.EXTRA_SUBJECT, "ОТЧЕТ ПО РАСПРЕДАМ");
        }
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        c.startActivity(Intent.createChooser(i,
                caption != null ? caption : "Отправить отчёт"));
    }

    /** Построить и отправить отчёт; фоновая работа внутри */
    public static void export(final AppCompatActivity a) {
        final App app = (App) a.getApplication();
        final AppDatabase db = AppDatabase.get(a);
        Toast.makeText(a, "Готовлю отчёт…", Toast.LENGTH_SHORT).show();
        app.io.execute(() -> {
            try {
                List<Record> all = db.recordDao().all();
                final File f = build(a, filterReport(all));
                a.runOnUiThread(() -> share(a, f));
            } catch (Exception e) {
                a.runOnUiThread(() -> Toast.makeText(a,
                        "Ошибка отчёта: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        });
    }

    private static String mimeOf(File f) {
        String n = f.getName().toLowerCase();
        if (n.endsWith(".xlsx"))
            return "application/vnd.openxmlformats-officedocument."
                    + "spreadsheetml.sheet";
        if (n.endsWith(".pdf")) return "application/pdf";
        return "application/octet-stream";
    }
}
