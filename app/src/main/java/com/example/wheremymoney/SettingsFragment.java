package com.example.wheremymoney;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Environment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

/** ÉCRAN PARAMÈTRES : préférences locales et export CSV des transactions. */
public class SettingsFragment extends Fragment {

    private static final String PREF_DARK = "dark_mode";
    private static final String PREF_NOTIFICATIONS = "notifications";
    private static final String PREF_BUDGET_ALERTS = "budget_alerts";

    private Switch switchDark;
    private Switch switchNotifications;
    private Switch switchBudgetAlerts;
    private TextView rateText;

    /** Consomme l'API externe et affiche les taux, avec repli hors connexion. */
    private void loadRates() {
        if (rateText == null) {
            return;
        }
        rateText.setText(R.string.settings_exchange_loading);
        ExchangeRateHelper.load(result -> {
            if (rateText != null) {
                rateText.setText(result != null ? result
                        : getString(R.string.settings_exchange_error));
            }
        });
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        switchDark = view.findViewById(R.id.switch_dark);
        switchNotifications = view.findViewById(R.id.switch_notifications);
        switchBudgetAlerts = view.findViewById(R.id.switch_budget_alerts);

        SharedPreferences prefs = prefs();
        // L'application est sombre par design (maquette) : l'interrupteur est mémorisé.
        switchDark.setChecked(prefs.getBoolean(PREF_DARK, true));
        switchNotifications.setChecked(prefs.getBoolean(PREF_NOTIFICATIONS, false));
        switchBudgetAlerts.setChecked(prefs.getBoolean(PREF_BUDGET_ALERTS, true));

        switchDark.setOnCheckedChangeListener((button, checked) -> {
            prefs().edit().putBoolean(PREF_DARK, checked).apply();
            AppCompatDelegate.setDefaultNightMode(
                    checked ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
            if (getActivity() != null) {
                getActivity().recreate();
            }
        });
        bindSwitch(switchNotifications, PREF_NOTIFICATIONS);
        bindSwitch(switchBudgetAlerts, PREF_BUDGET_ALERTS);

        view.findViewById(R.id.button_export).setOnClickListener(v -> exportCsv());
        view.findViewById(R.id.button_export_pdf).setOnClickListener(v ->
                Toast.makeText(requireContext(), R.string.settings_pdf_soon, Toast.LENGTH_SHORT).show());

        rateText = view.findViewById(R.id.exchange_rate_value);
        view.findViewById(R.id.exchange_rate_refresh).setOnClickListener(v -> loadRates());
        loadRates();

        return view;
    }

    private SharedPreferences prefs() {
        return requireContext().getSharedPreferences("wheremymoney_prefs", Context.MODE_PRIVATE);
    }

    private void bindSwitch(Switch view, String key) {
        view.setOnCheckedChangeListener((button, checked) ->
                prefs().edit().putBoolean(key, checked).apply());
    }

    /** Écrit toutes les transactions dans un CSV visible dans le dossier Téléchargements. */
    private void exportCsv() {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        StringBuilder csv = new StringBuilder("Date,Type,Category,Amount,Note\n");
        List<Expense> expenses = new ExpenseDbHelper(requireContext()).getAllExpenses();
        for (Expense e : expenses) {
            csv.append(dateFormat.format(e.getDate())).append(',')
                    .append(e.getType()).append(',')
                    .append(escape(e.getCategory())).append(',')
                    .append(String.format(Locale.US, "%.2f", e.getAmount())).append(',')
                    .append(escape(e.getNote())).append('\n');
        }

        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                // Android 10+ : MediaStore → fichier visible dans Téléchargements
                android.content.ContentValues values = new android.content.ContentValues();
                values.put(android.provider.MediaStore.Downloads.DISPLAY_NAME,
                        "wheremymoney_transactions.csv");
                values.put(android.provider.MediaStore.Downloads.MIME_TYPE, "text/csv");
                values.put(android.provider.MediaStore.Downloads.RELATIVE_PATH,
                        android.os.Environment.DIRECTORY_DOWNLOADS);

                android.net.Uri uri = requireContext().getContentResolver().insert(
                        android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri == null) {
                    throw new IOException("MediaStore insert returned null");
                }
                try (java.io.OutputStream out =
                             requireContext().getContentResolver().openOutputStream(uri)) {
                    if (out == null) {
                        throw new IOException("openOutputStream returned null");
                    }
                    out.write(csv.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                }
            } else {
                // Android 9 et inférieur : écriture directe dans le dossier public
                java.io.File dir = android.os.Environment.getExternalStoragePublicDirectory(
                        android.os.Environment.DIRECTORY_DOWNLOADS);
                if (dir != null && !dir.exists()) {
                    dir.mkdirs();
                }
                java.io.File file = new java.io.File(dir, "wheremymoney_transactions.csv");
                try (java.io.FileOutputStream out = new java.io.FileOutputStream(file)) {
                    out.write(csv.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                }
            }

            Toast.makeText(requireContext(),
                    getString(R.string.settings_export_done, "wheremymoney_transactions.csv"),
                    Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(requireContext(), R.string.settings_export_error,
                    Toast.LENGTH_SHORT).show();
        }
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
