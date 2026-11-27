package com.example.wheremymoney;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** ÉCRAN STATISTIQUES : camembert par catégorie + comparaison des 6 derniers mois. */
public class StatsFragment extends Fragment {

    private static final int PERIOD_MONTH = 0;
    private static final int PERIOD_LAST_MONTH = 1;
    private static final int PERIOD_YEAR = 2;

    private ExpenseDbHelper dbHelper;
    private PieChartView pieChart;
    private LinearLayout legend;
    private LinearLayout monthlyBars;
    private TextView statsTotal;
    private Button buttonMonth;
    private Button buttonLastMonth;
    private Button buttonYear;
    private int period = PERIOD_MONTH;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_stats, container, false);

        dbHelper = new ExpenseDbHelper(requireContext());
        pieChart = view.findViewById(R.id.pie_chart);
        legend = view.findViewById(R.id.legend);
        monthlyBars = view.findViewById(R.id.monthly_bars);
        statsTotal = view.findViewById(R.id.stats_total);
        buttonMonth = view.findViewById(R.id.period_month);
        buttonLastMonth = view.findViewById(R.id.period_last_month);
        buttonYear = view.findViewById(R.id.period_year);

        buttonMonth.setOnClickListener(v -> setPeriod(PERIOD_MONTH));
        buttonLastMonth.setOnClickListener(v -> setPeriod(PERIOD_LAST_MONTH));
        buttonYear.setOnClickListener(v -> setPeriod(PERIOD_YEAR));
        view.findViewById(R.id.stats_add_transaction).setOnClickListener(v ->
                startActivity(new android.content.Intent(requireContext(), AddExpenseActivity.class)));

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        setPeriod(period);
    }

    /** Change l'onglet de période et recharge les graphiques. */
    private void setPeriod(int newPeriod) {
        period = newPeriod;
        updatePeriodButtons();

        long[] range = periodBounds(period);
        long from = range[0];
        long to = range[1];

        statsTotal.setText(Money.format(dbHelper.getTotalExpense(from, to)));
        Map<String, Double> totals = dbHelper.getTotalByCategory(from, to);

        legend.removeAllViews();
        pieChart.setVisibility(totals.isEmpty() ? View.GONE : View.VISIBLE);

        if (totals.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText(R.string.stats_empty);
            empty.setTextColor(getResources().getColor(R.color.text_secondary, requireContext().getTheme()));
            empty.setTextSize(14f);
            empty.setPadding(0, 24, 0, 24);
            legend.addView(empty);
        } else {
            double grandTotal = 0;
            for (double value : totals.values()) {
                grandTotal += value;
            }

            List<Float> values = new ArrayList<>();
            List<Integer> colors = new ArrayList<>();
            for (Map.Entry<String, Double> entry : totals.entrySet()) {
                values.add(entry.getValue().floatValue());
                colors.add(getResources().getColor(
                        Category.colorResId(entry.getKey()), requireContext().getTheme()));
                legend.addView(buildLegendRow(entry, grandTotal));
            }
            pieChart.setData(values, colors);
        }

        buildMonthlyComparison();
    }

    private void updatePeriodButtons() {
        int active = getResources().getColor(R.color.white, requireContext().getTheme());
        int inactive = getResources().getColor(R.color.text_secondary, requireContext().getTheme());
        buttonMonth.setSelected(period == PERIOD_MONTH);
        buttonLastMonth.setSelected(period == PERIOD_LAST_MONTH);
        buttonYear.setSelected(period == PERIOD_YEAR);
        buttonMonth.setTextColor(period == PERIOD_MONTH ? active : inactive);
        buttonLastMonth.setTextColor(period == PERIOD_LAST_MONTH ? active : inactive);
        buttonYear.setTextColor(period == PERIOD_YEAR ? active : inactive);
    }

    /** [début, fin) du mois courant, du mois précédent ou de l'année courante. */
    private long[] periodBounds(int p) {
        Calendar start = Calendar.getInstance();
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);

        if (p == PERIOD_MONTH) {
            start.set(Calendar.DAY_OF_MONTH, 1);
        } else if (p == PERIOD_LAST_MONTH) {
            start.set(Calendar.DAY_OF_MONTH, 1);
            start.add(Calendar.MONTH, -1);
        } else {
            start.set(Calendar.MONTH, Calendar.JANUARY);
            start.set(Calendar.DAY_OF_MONTH, 1);
        }

        Calendar end = (Calendar) start.clone();
        end.add(p == PERIOD_YEAR ? Calendar.YEAR : Calendar.MONTH, 1);
        return new long[]{start.getTimeInMillis(), end.getTimeInMillis()};
    }

    /** Une ligne : pastille, catégorie, montant DT, barre et pourcentage. */
    private View buildLegendRow(Map.Entry<String, Double> entry, double grandTotal) {
        View row = LayoutInflater.from(requireContext()).inflate(R.layout.item_stat, legend, false);

        int color = getResources().getColor(
                Category.colorResId(entry.getKey()), requireContext().getTheme());
        double amount = entry.getValue();
        int percent = grandTotal > 0 ? (int) Math.round(amount * 100 / grandTotal) : 0;

        row.findViewById(R.id.stat_dot).setBackgroundColor(color);
        ((TextView) row.findViewById(R.id.stat_category))
                .setText(Category.label(requireContext(), entry.getKey()));
        ((TextView) row.findViewById(R.id.stat_amount)).setText(Money.format(amount));
        ((TextView) row.findViewById(R.id.stat_percent))
                .setText(String.format(Locale.getDefault(), "%d %%", percent));

        ProgressBar bar = row.findViewById(R.id.stat_progress);
        bar.setProgress(percent);
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(color));
        return row;
    }

    /** Six colonnes : une par mois, hauteur proportionnelle aux dépenses. */
    private void buildMonthlyComparison() {
        monthlyBars.removeAllViews();

        Calendar cursor = Calendar.getInstance();
        cursor.set(Calendar.DAY_OF_MONTH, 1);
        cursor.set(Calendar.HOUR_OF_DAY, 0);
        cursor.set(Calendar.MINUTE, 0);
        cursor.set(Calendar.SECOND, 0);
        cursor.set(Calendar.MILLISECOND, 0);

        SimpleDateFormat monthFormat = new SimpleDateFormat("MMM", Locale.getDefault());
        List<Double> values = new ArrayList<>();
        List<String> labels = new ArrayList<>();

        for (int i = 5; i >= 0; i--) {
            Calendar from = (Calendar) cursor.clone();
            from.add(Calendar.MONTH, -i);
            Calendar to = (Calendar) from.clone();
            to.add(Calendar.MONTH, 1);
            values.add(dbHelper.getTotalExpense(from.getTimeInMillis(), to.getTimeInMillis()));
            labels.add(monthFormat.format(from.getTime()));
        }

        double max = 0;
        for (double v : values) {
            max = Math.max(max, v);
        }

        for (int i = 0; i < values.size(); i++) {
            LinearLayout column = new LinearLayout(requireContext());
            column.setOrientation(LinearLayout.VERTICAL);
            column.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
            column.setGravity(android.view.Gravity.BOTTOM | android.view.Gravity.CENTER_HORIZONTAL);

            int heightDp = max > 0 ? 8 + (int) (96 * values.get(i) / max) : 8;
            View bar = new View(requireContext());
            bar.setBackgroundResource(R.drawable.bg_button_purple);
            LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                    dp(20), dp(heightDp));
            barParams.bottomMargin = dp(6);
            bar.setLayoutParams(barParams);
            column.addView(bar);

            TextView label = new TextView(requireContext());
            label.setText(labels.get(i));
            label.setTextSize(11f);
            label.setTextColor(getResources().getColor(
                    R.color.text_secondary, requireContext().getTheme()));
            column.addView(label);

            monthlyBars.addView(column);
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
