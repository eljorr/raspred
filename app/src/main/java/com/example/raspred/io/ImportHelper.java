package com.example.raspred.io;

import com.example.raspred.data.AppDatabase;
import com.example.raspred.data.Store;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ImportHelper {

    public static final int TARGET_STORES = 101;

    // строка вида "56.19 5619 ул.Индустриальная, 12 а, пом.1 Волгодонск"
    private static final Pattern STORE_LINE =
            Pattern.compile("^\\s*(\\d+(?:[.,]\\d+)?)\\s+(\\d{3,6})\\s+(.+?)\\s*$");

    public static List<List<String>> parse(InputStream in, String uri) throws Exception {
        String u = uri == null ? "" : uri.toLowerCase();
        if (u.contains(".csv")) {
            try {
                return parseCsv(in);
            } finally {
                in.close();
            }
        }
        DataFormatter fmt = new DataFormatter();
        List<List<String>> rows = new ArrayList<>();
        Workbook wb = new XSSFWorkbook(in);
        try {
            Sheet sh = wb.getSheetAt(0);
            for (Row row : sh) {
                List<String> cells = new ArrayList<>();
                int last = row.getLastCellNum();
                for (int c = 0; c < last; c++) {
                    Cell cell = row.getCell(c);
                    cells.add(cell == null ? "" : fmt.formatCellValue(cell).trim());
                }
                rows.add(cells);
            }
        } finally {
            wb.close();
            in.close();
        }
        return rows;
    }

    public static List<List<String>> parseCsv(InputStream in) throws Exception {
        List<List<String>> rows = new ArrayList<>();
        BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        try {
            String line;
            while ((line = br.readLine()) != null) {
                List<String> cells = new ArrayList<>();
                for (String part : line.split("[;,]")) cells.add(part.trim());
                rows.add(cells);
            }
        } finally {
            br.close();
        }
        return rows;
    }

    // Формат файла: одна строка — "маршрут номер адрес".
    // Маршрут (первый токен) игнорируется, номер — название магазина,
    // остальное — адрес. Строки, не подходящие под формат, пропускаются.
    public static int importRows(AppDatabase db, List<List<String>> rows, int what) {
        if (rows == null || rows.isEmpty()) return 0;
        int n = 0;
        for (List<String> r : rows) {
            if (r == null) continue;
            StringBuilder sb = new StringBuilder();
            for (String c : r) {
                if (c == null) c = "";
                c = c.trim();
                if (c.isEmpty()) continue;
                if (sb.length() > 0) sb.append(' ');
                sb.append(c);
            }
            String line = sb.toString().trim();
            if (line.isEmpty()) continue;

            Matcher m = STORE_LINE.matcher(line);
            if (!m.matches()) continue;

            String name = m.group(2);
            String addr = m.group(3);

            Store st = db.storeDao().findByName(name);
            if (st == null) {
                st = new Store();
                st.name = name;
                st.address = addr;
                st.sv = "";
                db.storeDao().insert(st);
            } else {
                st.address = addr;
                db.storeDao().update(st);
            }
            n++;
        }
        return n;
    }
}
