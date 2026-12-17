package com.example.raspred.ui;

import android.content.Intent;
import android.view.MenuItem;
import androidx.appcompat.app.AppCompatActivity;
import com.example.raspred.R;
import com.example.raspred.io.ReportHelper;

public class NavHelper {

    public static boolean handle(AppCompatActivity a, MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.miRecords) {
            if (a instanceof MainActivity) return true; // уже здесь — ничего не делаем
            Intent i = new Intent(a, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            a.startActivity(i);
            return true;
        }
        if (id == R.id.miAfhn) {
            if (a instanceof AfhnActivity) return true;
            Intent i = new Intent(a, AfhnActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            a.startActivity(i);
            return true;
        }
        if (id == R.id.miAkb) {
            if (a instanceof AkbActivity) return true;
            Intent i = new Intent(a, AkbActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            a.startActivity(i);
            return true;
        }
        if (id == R.id.miNotes) {
            if (a instanceof NotesActivity) return true;
            Intent i = new Intent(a, NotesActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            a.startActivity(i);
            return true;
        }
        if (id == R.id.miStores) {
            a.startActivity(new Intent(a, StoresActivity.class));
            return true;
        }
        if (id == R.id.miSupervisors) {
            a.startActivity(new Intent(a, SupervisorsActivity.class));
            return true;
        }
        if (id == R.id.miTmc) {
            a.startActivity(new Intent(a, TmcActivity.class));
            return true;
        }
        if (id == R.id.miStatuses) {
            a.startActivity(new Intent(a, StatusActivity.class));
            return true;
        }
        if (id == R.id.miAfhnStatuses) {
            a.startActivity(new Intent(a, AfhnStatusActivity.class));
            return true;
        }
        if (id == R.id.miAkbStatuses) {
            a.startActivity(new Intent(a, AkbStatusActivity.class));
            return true;
        }
        if (id == R.id.actionDefects) {
            a.startActivity(new Intent(a, DefectsActivity.class));
            return true;
        }
        if (id == R.id.miSettings) {
            a.startActivity(new Intent(a, SettingsActivity.class));
            return true;
        }
        if (id == R.id.action_report) {
            if (a instanceof MainActivity) ReportHelper.export(a);
            return true;
        }
        return false;
    }
}
