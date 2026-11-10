package com.example.raspred.io;

import com.example.raspred.data.AppDatabase;
import com.example.raspred.data.Store;
import com.example.raspred.data.Supervisor;
import com.example.raspred.data.Tmc;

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
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ImportHelper {

    public static final int TARGET_STORES = 101;
    public static final int TARGET_SUPERVISORS = 102;
    public static final int TARGET_TMC = 103;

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

    public static int importRows(AppDatabase db, List<List<String>> rows, int what) {
        if (rows == null || rows.isEmpty()) return 0;

        boolean header = detectHeader(rows);
        int idxCode = -1, idxName = -1, idxStore = -1, idxAddr = -1, idxSv = -1;
        if (header) {
            List<String> h = normRow(rows.get(0));
            idxCode = findCol(h, "код", "code");
            idxName = findCol(h, "наименование", "name", "товар");
            idxStore = findCol(h, "магазин", "store");
            idxAddr = findCol(h, "адрес", "address");
            idxSv = findCol(h, "св", "супервайзер", "supervisor");
        }

        int n = 0;
        for (int i = header ? 1 : 0; i < rows.size(); i++) {
            List<String> r = rows.get(i);
            if (r == null || r.isEmpty() || allEmpty(r)) continue;

            if (what == TARGET_STORES) {
                String nm = cell(r, idxStore >= 0 ? idxStore : 0);
                if (nm.isEmpty()) continue;
                String addr = cell(r, idxAddr >= 0 ? idxAddr : 1);
                String sv = cell(r, idxSv >= 0 ? idxSv : 2);
                Store st = db.storeDao().findByName(nm);
                if (st == null) {
                    st = new Store();
                    st.name = nm;
                    st.address = addr;
                    st.sv = sv;
                    db.storeDao().insert(st);
                } else {
                    st.address = addr;
                    st.sv = sv;
                    db.storeDao().update(st);
                }
                n++;
            } else if (what == TARGET_SUPERVISORS) {
                String nm = cell(r, idxSv >= 0 ? idxSv : (idxName >= 0 ? idxName : 0));
                if (nm.isEmpty()) continue;
                if (db.supervisorDao().findByName(nm) == null) {
                    db.supervisorDao().insert(new Supervisor(nm));
                    n++;
                }
            } else if (what == TARGET_TMC) {
                String code = cell(r, idxCode >= 0 ? idxCode : 0);
                String nm = cell(r, idxName >= 0 ? idxName : 1);
                if (code.isEmpty()) continue;
                Tmc t = db.tmcDao().findByCode(code);
                if (t == null) {
                    db.tmcDao().insert(new Tmc(code, nm));
                    n++;
                } else if (!nm.isEmpty() && !nm.equals(t.name)) {
                    t.name = nm;
                    db.tmcDao().update(t);
                    n++;
                }
            }
        }
        return n;
    }

    private static boolean detectHeader(List<List<String>> rows) {
        Set<String> keys = new HashSet<>(Arrays.asList("код", "code", "наименование", "name", "товар",
                "магазин", "store", "адрес", "address", "св", "супервайзер", "supervisor"));
        for (String c : normRow(rows.get(0))) if (keys.contains(c)) return true;
        return false;
    }

    private static List<String> normRow(List<String> row) {
        List<String> out = new ArrayList<>();
        for (String s : row) out.add(s == null ? "" : s.trim().toLowerCase());
        return out;
    }

    private static int findCol(List<String> h, String... names) {
        for (String n : names) {
            int idx = h.indexOf(n);
            if (idx >= 0) return idx;
        }
        for (String n : names) {
            for (int i = 0; i < h.size(); i++) if (h.get(i).contains(n)) return i;
        }
        return -1;
    }

    private static String cell(List<String> r, int idx) {
        if (idx < 0 || idx >= r.size()) return "";
        return r.get(idx) == null ? "" : r.get(idx).trim();
    }

    private static boolean allEmpty(List<String> r) {
        for (String s : r) if (s != null && !s.trim().isEmpty()) return false;
        return true;
    }
}
