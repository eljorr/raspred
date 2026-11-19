package com.example.raspred.data;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.annotation.NonNull;


@Database(entities = {Record.class, Store.class, Supervisor.class, Tmc.class, Status.class, Photo.class, Afhn.class}, version = 6)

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

    public static synchronized AppDatabase get(Context c) {
        if (inst == null) {
            inst = Room.databaseBuilder(c.getApplicationContext(),
                            AppDatabase.class, "raspred.db")
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4,
                            MIGRATION_4_5, MIGRATION_5_6)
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

