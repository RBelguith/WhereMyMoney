package com.example.wheremymoney;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Écran des statistiques : camembart + barres par catégorie.
 *
 * On lit les totaux groupés par catégorie (requête SQL GROUP BY) via
 * ExpenseDbHelper.getTotalByCategory(), puis on alimente les deux graphiques.
 */
public class StatsActivity extends AppCompatActivity {

    private LinearLayout legend;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_stats);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        legend = findViewById(R.id.legend);
        // le remplissage a lieu dans loadStats(), appelé par onResume()
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadStats();
    }

    private void loadStats() {
        PieChartView pieChart = findViewById(R.id.pie_chart);
        TextView statsTotal = findViewById(R.id.stats_total);

        // On repart d'un état neutre (utile si on revient après avoir ajouté une dépense)
        pieChart.setVisibility(View.VISIBLE);
        legend.removeAllViews();

        ExpenseDbHelper dbHelper = new ExpenseDbHelper(this);
        Map<String, Double> totals = dbHelper.getTotalByCategory();

        statsTotal.setText(getString(R.string.stats_total_label, Money.format(dbHelper.getTotalExpense())));

        if (totals.isEmpty()) {
            // Rien à afficher : on met un message à la place des graphiques
            pieChart.setVisibility(View.GONE);
            TextView empty = new TextView(this);
            empty.setText(R.string.stats_empty);
            empty.setTextSize(16f);
            empty.setTextColor(getResources().getColor(R.color.text_secondary, getTheme()));
            empty.setPadding(0, 32, 0, 0);
            legend.addView(empty);
            return;
        }

        // --- Préparation des données (même ordre pour les deux graphiques) ---
        List<Float> values = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();

        double grandTotal = 0;
        for (double v : totals.values()) {
            grandTotal += v;
        }

        for (Map.Entry<String, Double> entry : totals.entrySet()) {
            values.add(entry.getValue().floatValue());
            colors.add(getResources().getColor(Category.colorResId(entry.getKey()), getTheme()));
            legend.addView(buildLegendRow(entry, grandTotal));
        }

        pieChart.setData(values, colors);
    }

    /** Construit une ligne de légende : pastille + nom + montant + barre + pourcentage. */
    private View buildLegendRow(Map.Entry<String, Double> entry, double grandTotal) {
        View row = LayoutInflater.from(this).inflate(R.layout.item_stat, legend, false);

        int color = getResources().getColor(Category.colorResId(entry.getKey()), getTheme());
        double amount = entry.getValue();
        double percent = grandTotal > 0 ? (amount * 100 / grandTotal) : 0;

        row.findViewById(R.id.stat_dot).setBackgroundColor(color);

        TextView category = row.findViewById(R.id.stat_category);
        category.setText(Category.label(this, entry.getKey()));

        TextView amountView = row.findViewById(R.id.stat_amount);
        amountView.setText(Money.format(amount));

        TextView percentView = row.findViewById(R.id.stat_percent);
        percentView.setText(String.format(Locale.getDefault(), "%.0f %%", percent));

        ProgressBar bar = row.findViewById(R.id.stat_progress);
        bar.setProgress((int) Math.round(percent));
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(color));

        return row;
    }
}
