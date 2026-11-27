package com.example.wheremymoney;

import android.content.Context;
import android.content.SharedPreferences;

/** Stocke le budget mensuel saisi par l'utilisateur (préférences légères, pas besoin de SQLite). */
public final class BudgetPrefs {

    private static final String PREFS_NAME = "wheremymoney_prefs";
    private static final String KEY_MONTHLY_BUDGET = "monthly_budget";
    private static final double DEFAULT_BUDGET = 1000.0; // "1,000 DT" dans la maquette

    private BudgetPrefs() {
    }

    public static double get(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getFloat(KEY_MONTHLY_BUDGET, (float) DEFAULT_BUDGET);
    }

    public static void set(Context context, double budget) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putFloat(KEY_MONTHLY_BUDGET, (float) budget).apply();
    }
}
