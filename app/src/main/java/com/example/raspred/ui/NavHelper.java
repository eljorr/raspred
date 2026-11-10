package com.example.raspred.ui;

import android.content.Intent;
import android.view.MenuItem;
import androidx.appcompat.app.AppCompatActivity;


import com.example.raspred.R;

public class NavHelper {

    static boolean handle(AppCompatActivity a, MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.miRecords) { open(a, MainActivity.class); return true; }
        if (id == R.id.miStores) { open(a, StoresActivity.class); return true; }
        if (id == R.id.miSupervisors) { open(a, SupervisorsActivity.class); return true; }
        if (id == R.id.miTmc) { open(a, TmcActivity.class); return true; }
        if (id == R.id.miStatuses) { open(a, StatusActivity.class); return true; }
        if (id == R.id.miSettings) { open(a, SettingsActivity.class); return true; }
        return false;
    }

    private static void open(AppCompatActivity a, Class<?> c) {
        Intent i = new Intent(a, c);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        a.startActivity(i);
    }
}
