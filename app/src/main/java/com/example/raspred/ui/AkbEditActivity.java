package com.example.raspred.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.raspred.App;
import com.example.raspred.R;
import com.example.raspred.data.Afhn;
import com.example.raspred.data.Akb;
import com.example.raspred.data.AkbStatus;
import com.example.raspred.data.AppDatabase;
import com.example.raspred.data.Store;
import com.example.raspred.io.AfhnPdfHelper;
import com.example.raspred.io.ReportHelper;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AkbEditActivity extends AppCompatActivity {

    private App app;
    private AppDatabase db;
    private AutoCompleteTextView actStore;
    private EditText etAddress, etDate, etPrevDate;
    private Spinner spTmc, spPlacement, spQuantity, spStatus;
    private Button btnSave, btnPdf, btnView, btnCancel;

    private List<Store> stores = new ArrayList<>();
    private final List<AkbStatus> akbStatuses = new ArrayList<>();

    private Akb cur;
    private boolean quiet = false;
    private long date, prevDate;

    private static final String[] TMC_ITEMS = {
            "15165 Батарея для ИБП 12/7",
            "15166 Батарея для ИБП 12/5"};
    private static final String[] PLACEMENTS = {
            "Касса 1", "Касса 2", "Видеорегистратор", "БИРП"};

    private final java.text.DateFormat df = new SimpleDateFormat("dd.MM.yyyy",
            Locale.getDefault());

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        setContentView(R.layout.activity_akb_edit);
        setTitle("Акт АКБ");

        app = (App) getApplication();
        db = AppDatabase.get(this);
        actStore = findViewById(R.id.actStore);
        etAddress = findViewById(R.id.etAddress);
        etDate = findViewById(R.id.etDate);
        etPrevDate = findViewById(R.id.etPrevDate);
        spTmc = findViewById(R.id.spTmc);
        spPlacement = findViewById(R.id.spPlacement);
        spQuantity = findViewById(R.id.spQuantity);
        spStatus = findViewById(R.id.spStatus);
        btnSave = findViewById(R.id.btnSave);
        btnPdf = findViewById(R.id.btnPdf);
        btnView = findViewById(R.id.btnView);
        btnCancel = findViewById(R.id.btnCancel);
        btnCancel.setOnClickListener(v -> cancel());
        btnSave.setOnClickListener(v -> save(false, false));
        btnPdf.setOnClickListener(v -> save(true, false));
        btnView.setOnClickListener(v -> save(true, true));


        // ТМЦ — фиксированный выбор из двух пар
        ArrayAdapter<String> adTmc = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, TMC_ITEMS);
        adTmc.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);
        spTmc.setAdapter(adTmc);

        // Размещение
        ArrayAdapter<String> adPl = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, PLACEMENTS);
        adPl.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);
        spPlacement.setAdapter(adPl);

        // Количество
        ArrayAdapter<String> adQ = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                new String[]{"1 шт.", "2 шт."});
        adQ.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);
        spQuantity.setAdapter(adQ);

        etDate.setOnClickListener(v -> pickDate(etDate, true));
        etPrevDate.setOnClickListener(v -> pickDate(etPrevDate, false));

        loadStores();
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

        long recId = getIntent().getLongExtra("id", -1);
        if (recId > 0) {
            app.io.execute(() -> {
                Akb a = db.akbDao().byId(recId);
                runOnUiThread(() -> {
                    cur = a;
                    fill();
                });
            });
        }
    }

    private void pickDate(EditText e, final boolean isMain) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        long cur = isMain ? date : prevDate;
        c.setTimeInMillis(cur == 0 ? System.currentTimeMillis() : cur);
        new android.app.DatePickerDialog(this,
                (dp, y, m, d) -> {
                    java.util.Calendar nc = java.util.Calendar.getInstance();
                    nc.set(y, m, d, 0, 0, 0);
                    if (isMain) date = nc.getTimeInMillis();
                    else prevDate = nc.getTimeInMillis();
                    e.setText(df.format(nc.getTime()));
                },
                c.get(java.util.Calendar.YEAR),
                c.get(java.util.Calendar.MONTH),
                c.get(java.util.Calendar.DAY_OF_MONTH)).show();
    }

    private void fill() {
        if (cur == null) {
            finish();
            return;
        }
        setQuiet(() -> {
            actStore.setText(cur.storeName == null ? "" : cur.storeName);
            etAddress.setText(cur.storeAddress == null ? "" : cur.storeAddress);
            for (int i = 0; i < TMC_ITEMS.length; i++)
                if (TMC_ITEMS[i].startsWith(cur.tmcCode + " ")) {
                    spTmc.setSelection(i);
                    break;
                }
            for (int i = 0; i < PLACEMENTS.length; i++)
                if (PLACEMENTS[i].equals(cur.placement)) {
                    spPlacement.setSelection(i);
                    break;
                }
            spQuantity.setSelection(cur.quantity == 2 ? 1 : 0);
            if (cur.prevDate != 0) {
                prevDate = cur.prevDate;
                etPrevDate.setText(df.format(new Date(cur.prevDate)));
            }
            date = cur.date;
            if (date != 0) etDate.setText(df.format(new Date(date)));
            selectStatus(cur.status);
        });
        selectStatus(cur.status);
    }

    private void setQuiet(Runnable r) {
        quiet = true;
        r.run();
        quiet = false;
    }

    private void loadStores() {
        app.io.execute(() -> {
            stores = db.storeDao().all();
            List<String> names = new ArrayList<>();
            for (Store st : stores) names.add(st.name);
            runOnUiThread(() -> actStore.setAdapter(new ArrayAdapter<>(this,
                    android.R.layout.simple_dropdown_item_1line, names)));
            runOnUiThread(() -> {
                actStore.setThreshold(0);
                actStore.setOnClickListener(x -> actStore.post(actStore::showDropDown));
                actStore.setOnFocusChangeListener((f, has) -> {
                    if (has) actStore.post(actStore::showDropDown);
                });
            });
        });
    }

    private void loadStatuses() {
        app.io.execute(() -> {
            List<AkbStatus> st = db.akbStatusDao().all();
            runOnUiThread(() -> {
                akbStatuses.clear();
                akbStatuses.addAll(st);
                List<String> names = new ArrayList<>();
                for (AkbStatus stt : akbStatuses) names.add(stt.name);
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
        for (int i = 0; i < akbStatuses.size(); i++)
            if (name.equals(akbStatuses.get(i).name)) {
                spStatus.setSelection(i);
                return;
            }
    }

    private static String txt(String s) {
        return s == null ? "" : s.trim();
    }

    /** Текст «Описания неисправности» для PDF; строка о предыдущей
     *  замене присутствует всегда, даже без даты */
    static String defectText(Akb a) {
        StringBuilder sb = new StringBuilder();
        sb.append("АКБ ").append(txt(a.placement))
                .append(", ").append(a.quantity).append(" шт.")
                .append(" Внеплановая замена, не держит заряд.")
                .append(" Предыдущая дата замены");
        if (a.prevDate != 0)
            sb.append(" ").append(new SimpleDateFormat("dd.MM.yyyy",
                    Locale.getDefault()).format(new Date(a.prevDate)));
        return sb.toString();
    }

    private void save(final boolean pdfAfter, final boolean viewOnly) {
        final String sn = txt(actStore.getText().toString());
        if (sn.isEmpty()) {
            Toast.makeText(this, "Укажите магазин", Toast.LENGTH_SHORT).show();
            return;
        }
        if (spTmc.getSelectedItem() == null) {
            Toast.makeText(this, "Укажите ТМЦ", Toast.LENGTH_SHORT).show();
            return;
        }
        final String tmcSel = spTmc.getSelectedItem().toString();

        final AkbEditActivity self = this;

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
            if (prevDate == 0) {
                new AlertDialog.Builder(this)
                        .setMessage("Дата предыдущей замены не заполнена. " +
                                "Выгрузить акт без неё?")
                        .setPositiveButton("Выгрузить",
                                (d, w) -> doSave(self, pdfAfter, viewOnly, sn, tmcSel))
                        .setNegativeButton("Вернуться", null)
                        .show();
                return;
            }
        }
        doSave(self, pdfAfter, viewOnly, sn, tmcSel);
    }

    private void doSave(final AkbEditActivity self, final boolean pdfAfter,
                        final boolean viewOnly,
                        final String sn, final String tmcSel) {
        final Akb r = cur == null ? new Akb() : cur;
        r.storeName = sn;
        r.storeAddress = txt(etAddress.getText().toString());
        int sp = tmcSel.indexOf(' ');
        r.tmcCode = tmcSel.substring(0, sp);
        r.tmcName = tmcSel.substring(sp + 1);
        r.placement = spPlacement.getSelectedItem() == null
                ? "" : spPlacement.getSelectedItem().toString();
        r.quantity = spQuantity.getSelectedItemPosition() == 1 ? 2 : 1;
        r.prevDate = prevDate;
        if (date == 0) date = System.currentTimeMillis();
        r.date = date;
        if (spStatus.getSelectedItem() != null)
            r.status = spStatus.getSelectedItem().toString();
        if (cur == null && (r.status == null || r.status.trim().isEmpty()))
            r.status = "АКТ отправлен";

        app.io.execute(() -> {
            if (cur == null) {
                r.id = db.akbDao().insert(r);
                cur = r;
            } else {
                db.akbDao().update(r);
            }
            if (pdfAfter) {
                try {
                    String stName = getSharedPreferences("app", MODE_PRIVATE)
                            .getString("st_name", "");
                    // PDF строится тем же хелпером: собираем временный
                    // Afhn с готовым текстом дефекта
                    Afhn t = new Afhn();
                    t.storeName = r.storeName;
                    t.storeAddress = r.storeAddress;
                    t.tmcCode = r.tmcCode;
                    t.tmcName = r.tmcName;
                    t.fixedDate = r.date;
                    t.defect = defectText(r);
                    final File f = AfhnPdfHelper.build(self, t, stName);
                    if (viewOnly) {
                        runOnUiThread(() -> ReportHelper.view(self, f));
                    } else {
                        String st = txt(r.storeName);
                        String tm = txt(r.tmcName);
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

    private String spinnerStatus() {
        return spStatus.getSelectedItem() == null
                ? null : spStatus.getSelectedItem().toString();
    }

    private boolean isDirty() {
        if (cur == null) {
            return !txt(actStore.getText().toString()).isEmpty()
                    || !txt(etAddress.getText().toString()).isEmpty()
                    || spTmc.getSelectedItemPosition() > 0
                    || spPlacement.getSelectedItemPosition() > 0
                    || spQuantity.getSelectedItemPosition() > 0
                    || date != 0
                    || prevDate != 0
                    || !"АКТ отправлен".equals(spinnerStatus());
        }
        return !txt(actStore.getText().toString()).equals(txt(cur.storeName))
                || !txt(etAddress.getText().toString()).equals(txt(cur.storeAddress))
                || !spinnerStatus().equals(txt(cur.status))
                || !txt(spTmc.getSelectedItem() == null ? ""
                : spTmc.getSelectedItem().toString())
                .startsWith(txt(cur.tmcCode))
                || !PLACEMENTS[spPlacement.getSelectedItemPosition()]
                .equals(txt(cur.placement))
                || (spQuantity.getSelectedItemPosition() == 1 ? 2 : 1) != cur.quantity
                || date != cur.date
                || prevDate != cur.prevDate;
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
