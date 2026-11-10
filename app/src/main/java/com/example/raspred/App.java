package com.example.raspred;

import android.app.Application;
import androidx.appcompat.app.AppCompatDelegate;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class App extends Application {
    public ExecutorService io;

    @Override
    public void onCreate() {
        super.onCreate();
        boolean dark = getSharedPreferences("app", MODE_PRIVATE)
                .getBoolean("dark_theme", false); // по умолчанию — светлая
        AppCompatDelegate.setDefaultNightMode(dark
                ? AppCompatDelegate.MODE_NIGHT_YES
                : AppCompatDelegate.MODE_NIGHT_NO);
        io = Executors.newSingleThreadExecutor();
    }
}
