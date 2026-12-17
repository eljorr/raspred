package com.example.raspred.data;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.annotation.NonNull;


@Database(entities = {Record.class, Store.class, Supervisor.class, Tmc.class, Status.class, Photo.class, Afhn.class, AfhnStatus.class, Defect.class, Akb.class, AkbStatus.class, Note.class, AkbReplacement.class}, version = 11)

public abstract class AppDatabase extends RoomDatabase {

    static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS statuses (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "name TEXT, " +
                    "color INTEGER NOT NULL, " +
                    "pos INTEGER NOT NULL)");
            recreateRecords(database);
        }
    };

    static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("DROP TABLE IF EXISTS statuses");
            database.execSQL("CREATE TABLE IF NOT EXISTS statuses (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "name TEXT, " +
                    "color INTEGER NOT NULL, " +
                    "pos INTEGER NOT NULL)");
            recreateRecords(database);
        }
    };
    static final Migration MIGRATION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE records ADD COLUMN internalNo TEXT");
            database.execSQL("ALTER TABLE records ADD COLUMN docDate INTEGER NOT NULL");
        }
    };
    static final Migration MIGRATION_4_5 = new Migration(4, 5) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS photos (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "recordId INTEGER NOT NULL, " +
                    "path TEXT)");
        }
    };
    static final Migration MIGRATION_5_6 = new Migration(5, 6) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS afhn (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "date INTEGER NOT NULL, " +
                    "fixedDate INTEGER NOT NULL, " +
                    "storeName TEXT, storeAddress TEXT, tmcCode TEXT, " +
                    "tmcName TEXT, defect TEXT)");
        }
    };
    static final Migration MIGRATION_6_7 = new Migration(6, 7) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE afhn ADD COLUMN status TEXT");
            database.execSQL("UPDATE afhn SET status = 'АКТ отправлен' " +
                    "WHERE status IS NULL");
            database.execSQL("CREATE TABLE IF NOT EXISTS afhn_statuses (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "name TEXT, color INTEGER NOT NULL, pos INTEGER NOT NULL)");
            seedAfhnStatuses(database);
        }
    };

    static final Migration MIGRATION_7_8 = new Migration(7, 8) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS defects (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "name TEXT)");
            // засев: все уникальные дефекты из распредов и актов
            database.execSQL("INSERT INTO defects (name) " +
                    "SELECT DISTINCT TRIM(defect) FROM records " +
                    "WHERE defect IS NOT NULL AND TRIM(defect) != ''");
            database.execSQL("INSERT INTO defects (name) " +
                    "SELECT DISTINCT TRIM(defect) FROM afhn " +
                    "WHERE defect IS NOT NULL AND TRIM(defect) != '' " +
                    "AND TRIM(defect) NOT IN (SELECT name FROM defects)");
        }
    };

    static final Migration MIGRATION_8_9 = new Migration(8, 9) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS akb (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "date INTEGER NOT NULL, " +
                    "storeName TEXT, storeAddress TEXT, tmcCode TEXT, " +
                    "tmcName TEXT, placement TEXT, quantity INTEGER NOT NULL, " +
                    "prevDate INTEGER NOT NULL, status TEXT)");
            database.execSQL("CREATE TABLE IF NOT EXISTS akb_statuses (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "name TEXT, color INTEGER NOT NULL, pos INTEGER NOT NULL)");
            seedAkbStatuses(database);
        }
    };

    static void seedAkbStatuses(SupportSQLiteDatabase database) {
        database.execSQL("INSERT INTO akb_statuses (name, color, pos) VALUES " +
                "('АКТ отправлен', " + android.graphics.Color.parseColor("#2196F3") + ", 1), " +
                "('АКТ подписан', " + android.graphics.Color.parseColor("#4CAF50") + ", 2), " +
                "('Заменить ТМЦ', " + android.graphics.Color.parseColor("#FF9800") + ", 3), " +
                "('Заказана замена', " + android.graphics.Color.parseColor("#9C27B0") + ", 4), " +
                "('Завершен', " + android.graphics.Color.parseColor("#9E9E9E") + ", 5)");
    }

    static final Migration MIGRATION_9_10 = new Migration(9, 10) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS notes (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "storeName TEXT, text TEXT, color INTEGER NOT NULL, " +
                    "pinned INTEGER NOT NULL, date INTEGER NOT NULL)");
        }
    };

    static final Migration MIGRATION_10_11 = new Migration(10, 11) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS akb_replacements (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "storeName TEXT, placement TEXT, replaceDate INTEGER NOT NULL)");
        }
    };

    static void seedAfhnStatuses(SupportSQLiteDatabase database) {
        database.execSQL("INSERT INTO afhn_statuses (name, color, pos) VALUES " +
                "('АКТ отправлен', " + android.graphics.Color.parseColor("#2196F3") + ", 1), " +
                "('АКТ подписан', " + android.graphics.Color.parseColor("#4CAF50") + ", 2), " +
                "('Заменить ТМЦ', " + android.graphics.Color.parseColor("#FF9800") + ", 3), " +
                "('Заказана замена', " + android.graphics.Color.parseColor("#9C27B0") + ", 4), " +
                "('Завершен', " + android.graphics.Color.parseColor("#9E9E9E") + ", 5)");
    }

    private static void recreateRecords(SupportSQLiteDatabase database) {
        // есть ли уже колонка fixedDate в текущей таблице?
        boolean hasFixed = false;
        android.database.Cursor c = database.query("PRAGMA table_info(records)");
        while (c.moveToNext()) {
            int nameIdx = c.getColumnIndex("name");
            if (nameIdx >= 0 && "fixedDate".equals(c.getString(nameIdx))) {
                hasFixed = true;
                break;
            }
        }
        c.close();

        database.execSQL("DROP TABLE IF EXISTS records_new");
        database.execSQL("CREATE TABLE records_new (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "date INTEGER NOT NULL, " +
                "storeName TEXT, storeAddress TEXT, supervisor TEXT, " +
                "tmcCode TEXT, tmcName TEXT, defect TEXT, damage REAL, status TEXT, " +
                "fixedDate INTEGER NOT NULL)");

        if (hasFixed) {
            database.execSQL("INSERT INTO records_new (id, date, storeName, storeAddress, supervisor, tmcCode, tmcName, defect, damage, status, fixedDate) " +
                    "SELECT id, date, storeName, storeAddress, supervisor, tmcCode, tmcName, defect, damage, status, COALESCE(fixedDate, 0) FROM records");
        } else {
            database.execSQL("INSERT INTO records_new (id, date, storeName, storeAddress, supervisor, tmcCode, tmcName, defect, damage, status, fixedDate) " +
                    "SELECT id, date, storeName, storeAddress, supervisor, tmcCode, tmcName, defect, damage, status, 0 FROM records");
        }

        database.execSQL("DROP TABLE records");
        database.execSQL("ALTER TABLE records_new RENAME TO records");
    }

    private static AppDatabase inst;

    public abstract RecordDao recordDao();
    public abstract StoreDao storeDao();
    public abstract SupervisorDao supervisorDao();
    public abstract TmcDao tmcDao();
    public abstract StatusDao statusDao();
    public abstract PhotoDao photoDao();
    public abstract AfhnDao afhnDao();
    public abstract AfhnStatusDao afhnStatusDao();
    public abstract DefectDao defectDao();
    public abstract AkbDao akbDao();
    public abstract AkbStatusDao akbStatusDao();
    public abstract NoteDao noteDao();
    public abstract AkbReplacementDao akbReplacementDao();


    public static synchronized AppDatabase get(Context c) {
        if (inst == null) {
            inst = Room.databaseBuilder(c.getApplicationContext(),
                            AppDatabase.class, "raspred.db")
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4,
                            MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11)
                    .addCallback(new RoomDatabase.Callback() {
                        @Override
                        public void onCreate(@NonNull SupportSQLiteDatabase db) {
                            super.onCreate(db);
                            seedAfhnStatuses(db);
                            seedAkbStatuses(db);
                        }
                    })
                    .build();
        }

        return inst;
    }
    public static synchronized void closeInstance() {
        if (inst != null) {
            inst.close();
            inst = null;
        }
    }

}

