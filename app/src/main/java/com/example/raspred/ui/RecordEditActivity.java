package com.example.raspred.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Bitmap;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.raspred.App;
import com.example.raspred.R;
import com.example.raspred.data.AppDatabase;
import com.example.raspred.data.Record;
import com.example.raspred.data.Store;
import com.example.raspred.data.Supervisor;
import com.example.raspred.data.Tmc;
import com.example.raspred.data.Status;
import com.example.raspred.data.Afhn;
import com.example.raspred.io.AfhnPdfHelper;
import com.example.raspred.io.ReportHelper;


import android.content.Intent;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.widget.ImageView;
import androidx.core.content.FileProvider;
import com.example.raspred.data.Photo;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import java.util.ArrayList;
import java.util.List;

public class RecordEditActivity extends AppCompatActivity {

    private App app;
    private AppDatabase db;

    private AutoCompleteTextView actStore, actSv, actCode, actName, etDefect;
    private EditText etAddress;
    private Spinner spStatus;
    private Button btnSave, btnAddTmc;

    private List<Store> stores = new ArrayList<>();
    private List<Supervisor> sups = new ArrayList<>();
    private List<Tmc> tmcs = new ArrayList<>();
    private Record cur;
    private boolean quiet = false;

    private long fixedDate;
    private long docDate;

    private static final int REQ_CAMERA = 301;
    private static final int REQ_GALLERY = 302;

    private final List<Photo> dbPhotos = new ArrayList<>();   // фото из БД (существующая запись)
    private final List<String> newPhotos = new ArrayList<>(); // снимки, сделанные в этой сессии
    private final List<Photo> removedPhotos = new ArrayList<>();
    private boolean saved = false;
    private File pendingCameraFile;


    private final java.text.DateFormat df = new java.text.SimpleDateFormat("dd.MM.yyyy",
            java.util.Locale.getDefault());
    private final java.text.DecimalFormat editFmt =
            new java.text.DecimalFormat("0.##");
    private final java.text.DecimalFormat amountFmt =
            new java.text.DecimalFormat("#,##0.00");

    private EditText etDamage;

    private TextView tvFinalToggle;
    private LinearLayout llFinal;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_record_edit);
        setTitle("Распределение");

        app = (App) getApplication();
        db = AppDatabase.get(this);
        actStore = findViewById(R.id.actStore);
        etAddress = findViewById(R.id.etAddress);
        etDamage = findViewById(R.id.etDamage);
        actSv = findViewById(R.id.actSv);
        actCode = findViewById(R.id.actCode);
        actName = findViewById(R.id.actName);
        etDefect = findViewById(R.id.etDefect);
        spStatus = findViewById(R.id.spStatus);
        btnSave = findViewById(R.id.btnSave);
        btnAddTmc = findViewById(R.id.btnAddTmc);
        Button btnCancel = findViewById(R.id.btnCancel);
        btnCancel.setOnClickListener(v -> cancel());

        tvFinalToggle = findViewById(R.id.tvFinalToggle);
        llFinal = findViewById(R.id.llFinal);
        tvFinalToggle.setOnClickListener(v -> {
            boolean show = llFinal.getVisibility() != View.VISIBLE;
            llFinal.setVisibility(show ? View.VISIBLE : View.GONE);
            tvFinalToggle.setText(show ? "Вн. № распреда ▴" : "Вн. № распреда ▾");
        });

        EditText etFixedDate = findViewById(R.id.etFixedDate);
        showFixedDate(etFixedDate);
        etFixedDate.setOnClickListener(v -> {
            java.util.Calendar c = java.util.Calendar.getInstance();
            c.setTimeInMillis(fixedDate);
            if (fixedDate == 0) c.setTimeInMillis(System.currentTimeMillis());
            new android.app.DatePickerDialog(this,
                    (dp, y, m, d) -> {
                        java.util.Calendar nc = java.util.Calendar.getInstance();
                        nc.set(y, m, d, 0, 0, 0);
                        fixedDate = nc.getTimeInMillis();
                        showFixedDate(etFixedDate);
                    },
                    c.get(java.util.Calendar.YEAR),
                    c.get(java.util.Calendar.MONTH),
                    c.get(java.util.Calendar.DAY_OF_MONTH)).show();
        });
        EditText etDocDate = findViewById(R.id.etDocDate);
        showDocDate(etDocDate);
        etDocDate.setOnClickListener(v -> {
            java.util.Calendar c = java.util.Calendar.getInstance();
            c.setTimeInMillis(docDate);
            if (docDate == 0) c.setTimeInMillis(System.currentTimeMillis());
            new android.app.DatePickerDialog(this,
                    (dp, y, m, d) -> {
                        java.util.Calendar nc = java.util.Calendar.getInstance();
                        nc.set(y, m, d, 0, 0, 0);
                        docDate = nc.getTimeInMillis();
                        showDocDate(etDocDate);
                    },
                    c.get(java.util.Calendar.YEAR),
                    c.get(java.util.Calendar.MONTH),
                    c.get(java.util.Calendar.DAY_OF_MONTH)).show();
        });

        loadStatuses();

        long recId = getIntent().getLongExtra("id", -1);
        if (recId > 0) {
            app.io.execute(() -> {
                Record r = db.recordDao().byId(recId);
                runOnUiThread(() -> {
                    cur = r;
                    fill();
                });
            });
        }

        loadStores();
        loadSupervisors();
        loadTmcs();
        loadDefects();

        actStore.setOnItemClickListener((p, v, pos, id2) -> {
            String nm = String.valueOf(p.getItemAtPosition(pos));
            Store found = null;
            for (Store s : stores) if (nm.equals(s.name)) { found = s; break; }
            final Store st = found;
            if (st != null) {
                setQuiet(() -> etAddress.setText(st.address == null ? "" : st.address));
                if (st.sv != null && !st.sv.isEmpty()) setQuiet(() -> actSv.setText(st.sv));
            }
        });

        actName.setOnItemClickListener((p, v, pos, id2) -> {
            String nm = String.valueOf(p.getItemAtPosition(pos));
            Tmc found = null;
            for (Tmc t : tmcs) if (t.name != null && t.name.equals(nm)) { found = t; break; }
            final Tmc t2 = found;
            if (t2 != null) setQuiet(() -> actCode.setText(t2.code));
            updateCodeState();
        });

        actCode.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                if (!quiet) updateCodeState();
            }
        });

        btnAddTmc.setOnClickListener(v -> addTmcDialog());
        findViewById(R.id.btnAddPhoto).setOnClickListener(v -> addPhotoDialog());
        findViewById(R.id.btnSendTg).setOnClickListener(v -> {
            android.content.SharedPreferences prefs =
                    getSharedPreferences("app", MODE_PRIVATE);
            if (prefs.getString("st_name", "").isEmpty()
                    || prefs.getString("st_phone", "").isEmpty()) {
                new AlertDialog.Builder(this)
                        .setMessage("Заполните ФИО СТ в настройках")
                        .setPositiveButton("Настройки", (d, w) ->
                                startActivity(new Intent(this, SettingsActivity.class)))
                        .setNegativeButton("Отмена", null)
                        .show();
                return;
            }
            save(true, false);
        });

        findViewById(R.id.btnCreateAfhn).setOnClickListener(v -> {
            android.content.SharedPreferences prefs =
                    getSharedPreferences("app", MODE_PRIVATE);
            if (prefs.getString("st_name", "").isEmpty()) {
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
                        .setMessage("Нарисуйте подпись СТ в настройках")
                        .setPositiveButton("Настройки", (d, w) ->
                                startActivity(new Intent(this, SettingsActivity.class)))
                        .setNegativeButton("Отмена", null)
                        .show();
                return;
            }
            save(false, true);
        });
        btnSave.setOnClickListener(v -> save(false, false));
    }
    private static String txt(String s) {
        return s == null ? "" : s.trim();
    }

    /** true, если форма изменена относительно сохранённого состояния */
    private boolean isDirty() {
        String status = spStatus.getSelectedItem() == null
                ? "" : spStatus.getSelectedItem().toString();
        Double dmg = parseDamage();
        Double curDmg = cur == null ? null : cur.damage;
        boolean damageChanged = (dmg == null) != (curDmg == null)
                || (dmg != null && curDmg != null
                && Math.abs(dmg - curDmg) > 0.001);
        if (cur == null) {
            return !txt(actStore.getText().toString()).isEmpty()
                    || !txt(etAddress.getText().toString()).isEmpty()
                    || !txt(actSv.getText().toString()).isEmpty()
                    || !txt(actCode.getText().toString()).isEmpty()
                    || !txt(actName.getText().toString()).isEmpty()
                    || !txt(etDefect.getText().toString()).isEmpty()
                    || !txt(etDamage.getText().toString()).isEmpty()
                    || !txt(((EditText) findViewById(R.id.etInternalNo))
                    .getText().toString()).isEmpty()
                    || fixedDate != 0
                    || docDate != 0
                    || damageChanged;
        }
        return !txt(actStore.getText().toString())
                .equals(txt(cur.storeName))
                || !txt(etAddress.getText().toString())
                .equals(txt(cur.storeAddress))
                || !txt(actSv.getText().toString())
                .equals(txt(cur.supervisor))
                || !txt(actCode.getText().toString())
                .equals(txt(cur.tmcCode))
                || !txt(actName.getText().toString())
                .equals(txt(cur.tmcName))
                || !txt(etDefect.getText().toString())
                .equals(txt(cur.defect))
                || !txt(((EditText) findViewById(R.id.etInternalNo))
                .getText().toString())
                .equals(txt(cur.internalNo))
                || fixedDate != cur.fixedDate
                || docDate != cur.docDate
                || damageChanged
                || !status.equals(txt(cur.status))
                || !newPhotos.isEmpty()
                || !removedPhotos.isEmpty();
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

    private void showFixedDate(EditText e) {
        e.setText(fixedDate == 0 ? "" : df.format(new java.util.Date(fixedDate)));
    }
    private void showDocDate(EditText e) {
        e.setText(docDate == 0 ? "" : df.format(new java.util.Date(docDate)));
    }
    private void addPhotoDialog() {
        new AlertDialog.Builder(this)
                .setItems(new CharSequence[]{"Сделать снимок", "Выбрать из галереи"},
                        (d, which) -> {
                            if (which == 0) takePhoto();
                            else pickPhoto();
                        })
                .show();
    }

    private void takePhoto() {
        File dir = new File(getFilesDir(), "photos");
        if (!dir.exists()) dir.mkdirs();
        String name = "IMG_" + new SimpleDateFormat("yyyyMMdd_HHmmss_SSS",
                Locale.getDefault()).format(new Date()) + ".jpg";
        pendingCameraFile = new File(dir, name);
        Uri uri = FileProvider.getUriForFile(this,
                getPackageName() + ".fileprovider", pendingCameraFile);
        Intent i = new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);
        i.putExtra(android.provider.MediaStore.EXTRA_OUTPUT, uri);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        try {
            startActivityForResult(i, REQ_CAMERA);
        } catch (Exception e) {
            Toast.makeText(this, "Нет камеры", Toast.LENGTH_SHORT).show();
        }
    }

    private void pickPhoto() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/*");
        try {
            startActivityForResult(Intent.createChooser(i, "Выберите фото"), REQ_GALLERY);
        } catch (Exception e) {
            Toast.makeText(this, "Нет файлового менеджера", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_CAMERA) {
            if (resultCode == RESULT_OK && pendingCameraFile != null
                    && pendingCameraFile.exists() && pendingCameraFile.length() > 0) {
                newPhotos.add(pendingCameraFile.getAbsolutePath());
                renderPhotos();
            } else if (pendingCameraFile != null) {
                pendingCameraFile.delete();
            }
            pendingCameraFile = null;
        } else if (requestCode == REQ_GALLERY) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                try {
                    File dir = new File(getFilesDir(), "photos");
                    if (!dir.exists()) dir.mkdirs();
                    String name = "IMG_" + new SimpleDateFormat("yyyyMMdd_HHmmss_SSS",
                            Locale.getDefault()).format(new Date()) + ".jpg";
                    File dst = new File(dir, name);
                    try (InputStream in = getContentResolver().openInputStream(data.getData());
                         OutputStream out = new FileOutputStream(dst)) {
                        byte[] buf = new byte[8192];
                        int n;
                        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    }
                    newPhotos.add(dst.getAbsolutePath());
                    renderPhotos();
                } catch (Exception e) {
                    Toast.makeText(this, "Ошибка чтения файла: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    private void renderPhotos() {
        LinearLayout ll = findViewById(R.id.llPhotos);
        ll.removeAllViews();
        int size = (int) (80 * getResources().getDisplayMetrics().density);
        int pad = (int) (4 * getResources().getDisplayMetrics().density);

        List<String> paths = new ArrayList<>();
        List<Photo> ids = new ArrayList<>(); // для новых фото — заглушки с id = -1
        for (Photo p : dbPhotos) {
            if (removedPhotos.contains(p)) continue;
            paths.add(p.path);
            ids.add(p);
        }
        for (String p : newPhotos) {
            paths.add(p);
            Photo stub = new Photo();
            stub.id = -1;
            ids.add(stub);
        }

        for (int i = 0; i < paths.size(); i++) {
            final int idx = i;
            ImageView iv = new ImageView(this);
            iv.setLayoutParams(new LinearLayout.LayoutParams(size, size));
            iv.setPadding(pad, pad, pad, pad);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(paths.get(i), o);
            int sample = 1;
            while (o.outWidth / (sample * 2) >= size) sample *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = sample;
            Bitmap bm = BitmapFactory.decodeFile(paths.get(i), o2);
            if (bm != null) iv.setImageBitmap(bm);
            iv.setOnClickListener(v -> openPhoto(paths.get(idx)));
            iv.setOnLongClickListener(x -> {
                confirmRemovePhoto(ids.get(idx), paths.get(idx));
                return true;
            });
            ll.addView(iv);
        }
    }

    private void openPhoto(String path) {
        Uri uri = FileProvider.getUriForFile(this,
                getPackageName() + ".fileprovider", new File(path));
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(uri, "image/*");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "Нет просмотрщика изображений", Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmRemovePhoto(Photo p, String path) {
        new AlertDialog.Builder(this)
                .setMessage("Убрать это фото?")
                .setPositiveButton("Убрать", (d, w) -> {
                    if (p.id > 0) {
                        removedPhotos.add(p);   // существующее: уберём при сохранении
                    } else {
                        newPhotos.remove(path); // новое: файл ещё не в базе
                        new File(path).delete();
                    }
                    renderPhotos();
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void setupOnTap(AutoCompleteTextView v) {
        v.setThreshold(0);
        v.setOnClickListener(x -> v.post(v::showDropDown));
        v.setOnFocusChangeListener((f, has) -> {
            if (has) v.post(v::showDropDown);
        });
    }

    private void loadStatuses() {
        app.io.execute(() -> {
            List<Status> sts = db.statusDao().all();
            runOnUiThread(() -> {
                List<String> names = new ArrayList<>();
                for (Status s : sts) names.add(s.name);
                ArrayAdapter<String> ad = new ArrayAdapter<>(this,
                        android.R.layout.simple_spinner_item, names);
                ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spStatus.setAdapter(ad);
                if (cur != null) {
                    String stText = cur.status == null ? "" : cur.status;
                    for (int i = 0; i < spStatus.getCount(); i++)
                        if (stText.equals(spStatus.getItemAtPosition(i).toString())) {
                            spStatus.setSelection(i);
                            break;
                        }
                }
            });
        });
    }

    private void fill() {
        if (cur == null) {
            finish();
            return;
        }
        setQuiet(() -> {
            actStore.setText(cur.storeName == null ? "" : cur.storeName);
            etAddress.setText(cur.storeAddress == null ? "" : cur.storeAddress);
            actSv.setText(cur.supervisor == null ? "" : cur.supervisor);
            actCode.setText(cur.tmcCode == null ? "" : cur.tmcCode);
            actName.setText(cur.tmcName == null ? "" : cur.tmcName);
            etDefect.setText(cur.defect == null ? "" : cur.defect);
            etDamage.setText(cur.damage == null ? "" : editFmt.format(cur.damage));
            fixedDate = cur.fixedDate;
            ((EditText) findViewById(R.id.etInternalNo)).setText(
                    cur.internalNo == null ? "" : cur.internalNo);
            docDate = cur.docDate;

        });

        boolean hasFinal = !((EditText) findViewById(R.id.etInternalNo))
                .getText().toString().trim().isEmpty() || docDate != 0;
        llFinal.setVisibility(hasFinal ? View.VISIBLE : View.GONE);
        tvFinalToggle.setText(hasFinal ? "Вн. № распреда ▴" : "Вн. № распреда ▾");

        showFixedDate(findViewById(R.id.etFixedDate));
        showDocDate(findViewById(R.id.etDocDate));
        app.io.execute(() -> {
            List<Photo> ph = db.photoDao().byRecord(cur.id);
            runOnUiThread(() -> {
                dbPhotos.clear();
                dbPhotos.addAll(ph);
                renderPhotos();
            });
        });

        String stText = cur.status == null ? "" : cur.status;
        for (int i = 0; i < spStatus.getCount(); i++) {
            if (stText.equals(spStatus.getItemAtPosition(i).toString())) {
                spStatus.setSelection(i);
                break;
            }
        }

        updateCodeState();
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
            for (Store s : stores) names.add(s.name);
            runOnUiThread(() -> {
                actStore.setAdapter(new ArrayAdapter<>(this,
                        android.R.layout.simple_dropdown_item_1line, names));
                setupOnTap(actStore);
            });
        });
    }

    private void loadSupervisors() {
        app.io.execute(() -> {
            sups = db.supervisorDao().all();
            List<String> names = new ArrayList<>();
            for (Supervisor s : sups) names.add(s.name);
            runOnUiThread(() -> {
                actSv.setAdapter(new ArrayAdapter<>(this,
                        android.R.layout.simple_dropdown_item_1line, names));
                setupOnTap(actSv);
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
                actCode.setAdapter(new StrictPrefixArrayAdapter(this, codes));
                setupOnTap(actCode);
                actName.setAdapter(new ArrayAdapter<>(this,
                        android.R.layout.simple_dropdown_item_1line, names));
                setupOnTap(actName);
                updateCodeState();
            });
        });
    }

    private void loadDefects() {
        app.io.execute(() -> {
            List<String> ds = db.recordDao().allDefects();
            runOnUiThread(() -> {
                etDefect.setAdapter(new ArrayAdapter<>(this,
                        android.R.layout.simple_dropdown_item_1line, ds));
                setupOnTap(etDefect);
            });
        });
    }

    private void updateCodeState() {
        String q = actCode.getText().toString().trim();
        Tmc f = null;
        for (Tmc t : tmcs) if (t.code != null && t.code.equals(q)) { f = t; break; }
        final Tmc exact = f;
        if (exact != null) {
            setQuiet(() -> actName.setText(exact.name));
            btnAddTmc.setVisibility(View.VISIBLE);
        } else {
            btnAddTmc.setVisibility(q.isEmpty() ? View.GONE : View.VISIBLE);
        }
    }

    private void addTmcDialog() {
        final String code = actCode.getText().toString().trim();
        if (code.isEmpty()) return;
        View v = LayoutInflater.from(this).inflate(R.layout.dialog_tmc, null);
        final EditText eCode = v.findViewById(R.id.dCode);
        final EditText eName = v.findViewById(R.id.dName);
        eCode.setText(code);
        new AlertDialog.Builder(this)
                .setTitle("Добавить ТМЦ")
                .setView(v)
                .setPositiveButton("Сохранить", (d, w2) -> {
                    String nm = eName.getText().toString().trim();
                    if (nm.isEmpty()) {
                        Toast.makeText(this, "Укажите наименование", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    app.io.execute(() -> {
                        db.tmcDao().insert(new Tmc(code, nm));
                        runOnUiThread(this::loadTmcs);
                    });
                })
                .setNegativeButton("Отмена", null)
                .show();
    }
    private Double parseDamage() {
        String s = etDamage.getText().toString().trim().replace(',', '.');
        if (s.isEmpty()) return null;
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }
    private void save(final boolean sendAfter, final boolean afhnAfter) {
        String sn = actStore.getText().toString().trim();
        String addr = etAddress.getText().toString().trim();
        String sv = actSv.getText().toString().trim();
        String code = actCode.getText().toString().trim();
        String tname = actName.getText().toString().trim();
        String defect = etDefect.getText().toString().trim();

        if (sn.isEmpty()) {
            Toast.makeText(this, "Укажите магазин", Toast.LENGTH_SHORT).show();
            return;
        }
        if (code.isEmpty()) {
            Toast.makeText(this, "Укажите код ТМЦ", Toast.LENGTH_SHORT).show();
            return;
        }

        Object sel = spStatus.getSelectedItem();
        final String statusText = sel == null ? "" : sel.toString();

        final Record r = cur == null ? new Record() : cur;
        r.storeName = sn;
        r.storeAddress = addr;
        r.supervisor = sv;
        r.tmcCode = code;
        r.tmcName = tname;
        r.defect = defect;
        r.damage = parseDamage();
        if (fixedDate == 0) fixedDate = System.currentTimeMillis();
        r.fixedDate = fixedDate;
        r.status = statusText;
        r.internalNo = ((EditText) findViewById(R.id.etInternalNo))
                .getText().toString().trim();
        r.docDate = docDate;

        if (cur == null) r.date = System.currentTimeMillis();

        app.io.execute(() -> {
            long rid;
            if (cur == null) {
                rid = db.recordDao().insert(r);
                r.id = rid; // чтобы последующие сохранения обновляли эту запись
            } else {
                db.recordDao().update(r);
                rid = cur.id;
            }

            for (Photo p : removedPhotos) {
                db.photoDao().deleteById(p.id);
                new File(p.path).delete();
            }
            for (String path : newPhotos) {
                Photo np = new Photo();
                np.recordId = rid;
                np.path = path;
                db.photoDao().insert(np);
            }

            // Привязка супервайзера к магазину: запоминаем последний указанный СВ
            if (!sv.isEmpty()) {
                Store st = db.storeDao().findByName(sn);
                if (st == null) {
                    Store ns = new Store();
                    ns.name = sn;
                    ns.address = addr;
                    ns.sv = sv;
                    db.storeDao().insert(ns);
                } else if (!sv.equals(st.sv == null ? "" : st.sv)) {
                    db.storeDao().updateSv(st.id, sv);
                }
            }
            // Новый СВ — добавляем в справочник супервайзеров
            if (!sv.isEmpty()) {
                Supervisor found = db.supervisorDao().findByName(sv);
                if (found == null) {
                    Supervisor ns = new Supervisor();
                    ns.name = sv;
                    db.supervisorDao().insert(ns);
                }
            }
            saved = true;
            List<Photo> ph = db.photoDao().byRecord(rid);
            runOnUiThread(() -> {
                dbPhotos.clear();
                dbPhotos.addAll(ph);
                newPhotos.clear();
                removedPhotos.clear();
                if (cur == null) cur = r;
                saved = true;
                renderPhotos();
                if (sendAfter) {
                    sendTelegram(rid);
                } else if (afhnAfter) {
                    createAfhn(rid);
                } else {
                    Toast.makeText(this, "Сохранено", Toast.LENGTH_SHORT).show();
                    finish();
                }
            });
        });
    }
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (!saved) {
            for (String p : newPhotos) new File(p).delete();
        }
    }
    private void sendTelegram(long rid) {
        app.io.execute(() -> {
            List<Photo> ph = db.photoDao().byRecord(rid);
            runOnUiThread(() -> {
                ArrayList<Uri> uris = new ArrayList<>();
                for (Photo p : ph) {
                    File f = new File(p.path);
                    if (f.exists())
                        uris.add(FileProvider.getUriForFile(this,
                                getPackageName() + ".fileprovider", f));
                }
                if (uris.isEmpty()) {
                    new AlertDialog.Builder(this)
                            .setMessage("Отсутствует фото, подтверждающее дефект, вы уверены что хотите отправить БЕЗ фото?")
                            .setPositiveButton("Отправить", (d, w) -> {
                                Intent i = new Intent(Intent.ACTION_SEND);
                                i.setType("text/plain");
                                i.putExtra(Intent.EXTRA_TEXT, buildTgText());
                                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                                try {
                                    startActivity(Intent.createChooser(i, "Отправить в Telegram"));
                                } catch (Exception e) {
                                    Toast.makeText(RecordEditActivity.this, "Не найдено приложение для отправки",
                                            Toast.LENGTH_SHORT).show();
                                }
                            })
                            .setNegativeButton("Отмена", null)
                            .show();
                    return;
                }

                String text = buildTgText();
                if (uris.size() > 1) {
                    android.content.ClipboardManager cm =
                            (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("raspred", text));
                    Toast.makeText(this,
                            "Текст скопирован — вставьте его в сообщение",
                            Toast.LENGTH_LONG).show();
                }

                Intent i;
                if (uris.size() == 1) {
                    i = new Intent(Intent.ACTION_SEND);
                    i.setType("image/*");
                    i.putExtra(Intent.EXTRA_STREAM, uris.get(0));
                } else {
                    i = new Intent(Intent.ACTION_SEND_MULTIPLE);
                    i.setType("image/*");
                    i.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
                }
                i.putExtra(Intent.EXTRA_TEXT, text);
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                try {
                    startActivity(Intent.createChooser(i, "Отправить в Telegram"));
                } catch (Exception e) {
                    Toast.makeText(this, "Не найдено приложение для отправки",
                            Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    /** Сохранён распред — ищем дубль акта: магазин + день фиксации + ТМЦ */
    private void createAfhn(final long rid) {
        app.io.execute(() -> {
            Record r = db.recordDao().byId(rid);
            if (r == null) return;
            java.util.Calendar c = java.util.Calendar.getInstance();
            c.setTimeInMillis(r.fixedDate);
            c.set(java.util.Calendar.HOUR_OF_DAY, 0);
            c.set(java.util.Calendar.MINUTE, 0);
            c.set(java.util.Calendar.SECOND, 0);
            c.set(java.util.Calendar.MILLISECOND, 0);
            long from = c.getTimeInMillis();
            List<Afhn> found = db.afhnDao().byStoreTmcBetween(
                    r.storeName, r.tmcCode, from, from + 86399999L);
            runOnUiThread(() -> {
                if (found.isEmpty()) {
                    makeAfhn(r);
                } else {
                    final Afhn ex = found.get(0);
                    new AlertDialog.Builder(this)
                            .setTitle("Акт уже существует")
                            .setMessage("Акт по магазину «" + r.storeName
                                    + "» за эту дату с этим ТМЦ уже есть. "
                                    + "Отправить его или создать новый?")
                            .setPositiveButton("Отправить существующий",
                                    (d, w) -> shareAfhn(ex))
                            .setNegativeButton("Создать новый",
                                    (d, w) -> makeAfhn(r))
                            .setNeutralButton("Отмена", null)
                            .show();
                }
            });
        });
    }

    /** Создать акт из распреда и сразу открыть «поделиться» */
    private void makeAfhn(final Record r) {
        app.io.execute(() -> {
            Afhn a = new Afhn();
            a.date = System.currentTimeMillis();
            a.storeName = r.storeName;
            a.storeAddress = r.storeAddress;
            a.tmcCode = r.tmcCode;
            a.tmcName = r.tmcName;
            a.defect = r.defect;
            a.fixedDate = r.fixedDate;
            a.status = "АКТ отправлен";
            a.id = db.afhnDao().insert(a);
            runOnUiThread(() -> shareAfhn(a));
        });
    }

    /** Тот же процесс, что «Выгрузить в PDF» из АФН: PDF → системный выбор */
    private void shareAfhn(final Afhn a) {
        app.io.execute(() -> {
            try {
                String stName = getSharedPreferences("app", MODE_PRIVATE)
                        .getString("st_name", "");
                final File f = AfhnPdfHelper.build(this, a, stName);
                String st = a.storeName == null ? "" : a.storeName.trim();
                String tm = a.tmcName == null ? "" : a.tmcName.trim();
                String firstStore = st.isEmpty() ? "" : st.split("\\s+")[0];
                String firstTmc = tm.isEmpty() ? "" : tm.split("\\s+")[0];
                final String caption = firstTmc.isEmpty()
                        ? firstStore : firstStore + " " + firstTmc;
                runOnUiThread(() -> ReportHelper.share(this, f, caption));
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this,
                        "Ошибка PDF: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        });
    }

    private String buildTgText() {
        String store = actStore.getText().toString().trim();
        String addr = etAddress.getText().toString().trim();
        String code = actCode.getText().toString().trim();
        String tname = actName.getText().toString().trim();
        String defect = etDefect.getText().toString().trim();
        android.content.SharedPreferences prefs =
                getSharedPreferences("app", MODE_PRIVATE);
        String stName = prefs.getString("st_name", "");
        String stPhone = prefs.getString("st_phone", "");

        StringBuilder sb = new StringBuilder();
        sb.append("1) Юг\n");
        sb.append("2) ").append(store);
        if (!addr.isEmpty()) sb.append(" ").append(addr);
        sb.append("\n");
        sb.append("3) (КОД ТМЦ: ").append(code).append(")").append(tname);
        sb.append("\n");
        sb.append("4) ").append(defect).append("\n");
        sb.append("5) СТ ").append(stName);
        if (!stPhone.isEmpty()) sb.append("\n").append(stPhone);
        return sb.toString();
    }

}
