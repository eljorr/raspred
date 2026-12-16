package com.example.raspred.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import android.widget.TextView;
import android.widget.Spinner;
import com.example.raspred.data.AfhnStatus;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.raspred.App;
import com.example.raspred.R;
import com.example.raspred.data.Afhn;
import com.example.raspred.data.AppDatabase;
import com.example.raspred.data.Store;
import com.example.raspred.data.Tmc;
import com.example.raspred.io.AfhnPdfHelper;
import com.example.raspred.io.ReportHelper;
import com.example.raspred.data.Defect;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AfhnEditActivity extends AppCompatActivity {

    private App app;
    private AppDatabase db;
    private AutoCompleteTextView actStore, actCode, actName;
    private EditText etDefect;
    private TextView tvDefectHints;
    private List<String> defects = new ArrayList<>();
    private EditText etAddress;
    private Button btnSave, btnPdf;
    private Button btnView;
    private Button btnCancel;

    private List<Store> stores = new ArrayList<>();
    private List<Tmc> tmcs = new ArrayList<>();
    private Spinner spStatus;
    private final List<AfhnStatus> afhnStatuses = new ArrayList<>();

    private Afhn cur;
    private boolean quiet = false;
    private long fixedDate;

    private final java.text.DateFormat df = new SimpleDateFormat("dd.MM.yyyy",
            Locale.getDefault());

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        setContentView(R.layout.activity_afhn_edit);
        setTitle("Акт");

        app = (App) getApplication();
        db = AppDatabase.get(this);
        actStore = findViewById(R.id.actStore);
        etAddress = findViewById(R.id.etAddress);
        actCode = findViewById(R.id.actCode);
        actName = findViewById(R.id.actName);
        etDefect = findViewById(R.id.etDefect);
        btnSave = findViewById(R.id.btnSave);
        btnPdf = findViewById(R.id.btnPdf);
        btnView = findViewById(R.id.btnView);
        btnCancel = findViewById(R.id.btnCancel);
        btnCancel.setOnClickListener(v -> cancel());
        spStatus = findViewById(R.id.spStatus);
        etDefect = findViewById(R.id.etDefect);
        tvDefectHints = findViewById(R.id.tvDefectHints);
        tvDefectHints.setOnClickListener(v -> showDefectHints());
        etDefect.setOnClickListener(v -> {
            if (etDefect.getText().toString().trim().isEmpty())
                showDefectHints();
        });


        final EditText etFixedDate = findViewById(R.id.etFixedDate);
        showDate(etFixedDate);
        etFixedDate.setOnClickListener(v -> {
            java.util.Calendar c = java.util.Calendar.getInstance();
            c.setTimeInMillis(fixedDate == 0
                    ? System.currentTimeMillis() : fixedDate);
            new android.app.DatePickerDialog(this,
                    (dp, y, m, d) -> {
                        java.util.Calendar nc = java.util.Calendar.getInstance();
                        nc.set(y, m, d, 0, 0, 0);
                        fixedDate = nc.getTimeInMillis();
                        showDate(etFixedDate);
                    },
                    c.get(java.util.Calendar.YEAR),
                    c.get(java.util.Calendar.MONTH),
                    c.get(java.util.Calendar.DAY_OF_MONTH)).show();
        });

        long recId = getIntent().getLongExtra("id", -1);
        if (recId > 0) {
            app.io.execute(() -> {
                Afhn a = db.afhnDao().byId(recId);
                runOnUiThread(() -> {
                    cur = a;
                    fill(etFixedDate);
                });
            });
        }

        loadStores();
        loadTmcs();
        loadDefects();
        loadStatuses();

        actStore.setOnItemClickListener((p, v, pos, id2) -> {
            String nm = String.valueOf(p.getItemAtPosition(pos));
            for (Store st : stores)
                if (nm.equals(st.name)) {
                    setQuiet(() -> etAddress.setText(st.address == null
                            ? "" : st.address));
                    break;
                }
        });

        actName.setOnItemClickListener((p, v, pos, id2) -> {
            String nm = String.valueOf(p.getItemAtPosition(pos));
            for (Tmc t : tmcs)
                if (t.name != null && t.name.equals(nm)) {
                    setQuiet(() -> actCode.setText(t.code));
                    break;
                }
        });

        actCode.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                if (!quiet) {
                    String q = s.toString().trim();
                    for (Tmc t : tmcs)
                        if (t.code != null && t.code.equals(q)) {
                            setQuiet(() -> actName.setText(t.name));
                            break;
                        }
                }
            }
        });

        btnSave.setOnClickListener(v -> save(false, false));
        btnPdf.setOnClickListener(v -> save(true, false));
        btnView.setOnClickListener(v -> save(true, true));
    }

    private void showDate(EditText e) {
        e.setText(fixedDate == 0 ? "" : df.format(new java.util.Date(fixedDate)));
    }

    private void fill(EditText etFixedDate) {
        if (cur == null) {
            finish();
            return;
        }
        setQuiet(() -> {
            actStore.setText(cur.storeName == null ? "" : cur.storeName);
            etAddress.setText(cur.storeAddress == null ? "" : cur.storeAddress);
            actCode.setText(cur.tmcCode == null ? "" : cur.tmcCode);
            actName.setText(cur.tmcName == null ? "" : cur.tmcName);
            etDefect.setText(cur.defect == null ? "" : cur.defect);
            fixedDate = cur.fixedDate;
            selectStatus(cur.status);
        });
        showDate(etFixedDate);
        selectStatus(cur.status);
    }

    private void setQuiet(Runnable r) {
        quiet = true;
        r.run();
        quiet = false;
    }

    private void setupOnTap(AutoCompleteTextView v) {
        v.setThreshold(0);
        v.setOnClickListener(x -> v.post(v::showDropDown));
        v.setOnFocusChangeListener((f, has) -> {
            if (has) v.post(v::showDropDown);
        });
    }

    private void loadStores() {
        app.io.execute(() -> {
            stores = db.storeDao().all();
            List<String> names = new ArrayList<>();
            for (Store s : stores) names.add(s.name);
            runOnUiThread(() -> {
                actStore.setAdapter(new ArrayAdapter<>(this,
                        android.R.layout.simple_dropdown_item_1line, names));
                setupOnTap(actStore);
            });
        });
    }

    private void loadTmcs() {
        app.io.execute(() -> {
            tmcs = db.tmcDao().all();
            List<String> codes = new ArrayList<>();
            List<String> names = new ArrayList<>();
            for (Tmc t : tmcs) {
                codes.add(t.code);
                names.add(t.name);
            }
            runOnUiThread(() -> {
                actCode.setAdapter(new ArrayAdapter<>(this,
                        android.R.layout.simple_dropdown_item_1line, codes));
                setupOnTap(actCode);
                actName.setAdapter(new ArrayAdapter<>(this,
                        android.R.layout.simple_dropdown_item_1line, names));
                setupOnTap(actName);
            });
        });
    }

    private void loadDefects() {
        app.io.execute(() -> {
            List<Defect> ds = db.defectDao().all();
            List<String> names = new ArrayList<>();
            for (Defect d : ds) names.add(d.name);
            runOnUiThread(() -> defects = names);
        });
    }

    private void loadStatuses() {
        app.io.execute(() -> {
            List<AfhnStatus> st = db.afhnStatusDao().all();
            runOnUiThread(() -> {
                afhnStatuses.clear();
                afhnStatuses.addAll(st);
                List<String> names = new ArrayList<>();
                for (AfhnStatus s : afhnStatuses) names.add(s.name);
                ArrayAdapter<String> ad = new ArrayAdapter<>(this,
                        android.R.layout.simple_spinner_item, names);
                ad.setDropDownViewResource(
                        android.R.layout.simple_spinner_dropdown_item);
                spStatus.setAdapter(ad);
                selectStatus(cur == null ? null : cur.status);
            });
        });
    }

    private void selectStatus(String name) {
        if (name == null) return;
        for (int i = 0; i < afhnStatuses.size(); i++)
            if (name.equals(afhnStatuses.get(i).name)) {
                spStatus.setSelection(i);
                return;
            }
    }

    private void showDefectHints() {
        if (defects.isEmpty()) {
            Toast.makeText(this, "Пока нет подсказок", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] arr = defects.toArray(new String[0]);
        new AlertDialog.Builder(this)
                .setTitle("Ранее введённые дефекты")
                .setItems(arr, (d, w) -> etDefect.setText(arr[w]))
                .show();
    }

    private void save(final boolean pdfAfter, final boolean viewOnly) {
        String sn = actStore.getText().toString().trim();
        String code = actCode.getText().toString().trim();
        if (sn.isEmpty()) {
            Toast.makeText(this, "Укажите магазин", Toast.LENGTH_SHORT).show();
            return;
        }
        if (code.isEmpty()) {
            Toast.makeText(this, "Укажите код ТМЦ", Toast.LENGTH_SHORT).show();
            return;
        }

        final AfhnEditActivity self = this;

        if (pdfAfter) {
            String stName = getSharedPreferences("app", MODE_PRIVATE)
                    .getString("st_name", "");
            if (stName.isEmpty()) {
                new AlertDialog.Builder(this)
                        .setMessage("Заполните ФИО СТ в настройках")
                        .setPositiveButton("Настройки", (d, w) ->
                                startActivity(new Intent(this, SettingsActivity.class)))
                        .setNegativeButton("Отмена", null)
                        .show();
                return;
            }
            if (!new File(getFilesDir(), "signature.png").exists()) {
                new AlertDialog.Builder(this)
                        .setMessage("Нарисуйте подпись в настройках")
                        .setPositiveButton("Настройки", (d, w) ->
                                startActivity(new Intent(this, SettingsActivity.class)))
                        .setNegativeButton("Отмена", null)
                        .show();
                return;
            }
        }

        final Afhn r = cur == null ? new Afhn() : cur;
        r.storeName = sn;
        r.storeAddress = etAddress.getText().toString().trim();
        r.tmcCode = code;
        r.tmcName = actName.getText().toString().trim();
        r.defect = etDefect.getText().toString().trim();
        if (fixedDate == 0) fixedDate = System.currentTimeMillis();
        r.fixedDate = fixedDate;
        if (spStatus.getSelectedItem() != null)
            r.status = spStatus.getSelectedItem().toString();
        if (cur == null) {
            r.date = System.currentTimeMillis();
            if (r.status == null || r.status.trim().isEmpty())
                r.status = "АКТ отправлен";
        }

        app.io.execute(() -> {
            if (cur == null) {
                r.id = db.afhnDao().insert(r);
                cur = r;
            } else {
                db.afhnDao().update(r);
            }
            String def = r.defect == null ? "" : r.defect.trim();
            if (!def.isEmpty() && db.defectDao().findByName(def) == null)
                db.defectDao().insert(new Defect(def));
            if (pdfAfter) {
                try {
                    String stName = getSharedPreferences("app", MODE_PRIVATE)
                            .getString("st_name", "");
                    final File f = AfhnPdfHelper.build(self, r, stName);
                    if (viewOnly) {
                        runOnUiThread(() -> ReportHelper.view(self, f));
                    } else {
                        String st = r.storeName == null ? "" : r.storeName.trim();
                        String tm = r.tmcName == null ? "" : r.tmcName.trim();
                        String firstStore = st.isEmpty() ? "" : st.split("\\s+")[0];
                        String firstTmc = tm.isEmpty() ? "" : tm.split("\\s+")[0];
                        final String caption = firstTmc.isEmpty()
                                ? firstStore : firstStore + " " + firstTmc;
                        runOnUiThread(() ->
                                ReportHelper.share(self, f, caption));
                    }
                } catch (Exception e) {
                    runOnUiThread(() -> Toast.makeText(self,
                            "Ошибка PDF: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                }
            } else {
                runOnUiThread(() -> {
                    Toast.makeText(self, "Сохранено", Toast.LENGTH_SHORT).show();
                    finish();
                });
            }
        });
    }
    private static String txt(String s) {
        return s == null ? "" : s.trim();
    }
    private String spinnerStatus() {
        return spStatus.getSelectedItem() == null
                ? null : spStatus.getSelectedItem().toString();
    }
    /** true, если форма изменена относительно сохранённого состояния */
    private boolean isDirty() {
        if (cur == null) {
            return !txt(actStore.getText().toString()).isEmpty()
                    || !txt(etAddress.getText().toString()).isEmpty()
                    || !txt(actCode.getText().toString()).isEmpty()
                    || !txt(actName.getText().toString()).isEmpty()
                    || !txt(etDefect.getText().toString()).isEmpty()
                    || fixedDate != 0
                    || !"АКТ отправлен".equals(spinnerStatus());
        }
        return !txt(actStore.getText().toString()).equals(txt(cur.storeName))
                || !txt(etAddress.getText().toString()).equals(txt(cur.storeAddress))
                || !txt(actCode.getText().toString()).equals(txt(cur.tmcCode))
                || !txt(actName.getText().toString()).equals(txt(cur.tmcName))
                || !txt(etDefect.getText().toString()).equals(txt(cur.defect))
                || fixedDate != cur.fixedDate
                || !txt(spinnerStatus()).equals(txt(cur.status));
    }


    private void cancel() {
        if (isDirty()) {
            new AlertDialog.Builder(this)
                    .setMessage("Закрыть без сохранения?")
                    .setPositiveButton("Не сохранять", (d, w) -> finish())
                    .setNegativeButton("Остаться", null)
                    .show();
        } else {
            finish();
        }
    }

}
