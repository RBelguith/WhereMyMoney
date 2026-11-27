package com.example.wheremymoney;

import android.app.Application;
import androidx.appcompat.app.AppCompatDelegate;

/** Application : applique le mode sombre/clair selon la préférence sauvegardée. */
public class WhereMyMoneyApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        boolean dark = getSharedPreferences("wheremymoney_prefs", MODE_PRIVATE)
                .getBoolean("dark_mode", true);
        AppCompatDelegate.setDefaultNightMode(
                dark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
    }
}
