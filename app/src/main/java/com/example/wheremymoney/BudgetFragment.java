package com.example.wheremymoney;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/**
 * ÉCRAN BUDGET — l'utilisateur choisit lui-même le montant ET la durée de
 * consommation (dates librement choisies ou raccourcis).
 */
public class BudgetFragment extends Fragment {

    private static final String PREFS = "wheremymoney_prefs";
    private static final double DEFAULT_BUDGET = 1000.0;

    private ExpenseDbHelper dbHelper;
    private TextView budgetValue;
    private TextView budgetSpent;
    private TextView budgetRemaining;
    private TextView budgetWarning;
    private TextView budgetPeriodLabel;
    private BudgetRingView ring;
    private EditText budgetInput;

    private Button fromButton;
    private Button toButton;
    private Button quickMonth;
    private Button quick30;
    private Button quickYear;

    /** Période [from, to[ : from = 00:00 le premier jour, to = 00:00 le lendemain de la fin. */
    private Calendar from;
    private Calendar to;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_budget, container, false);

        dbHelper = new ExpenseDbHelper(requireContext());
        budgetValue = view.findViewById(R.id.budget_value);
        budgetSpent = view.findViewById(R.id.budget_spent);
        budgetRemaining = view.findViewById(R.id.budget_remaining);
        budgetWarning = view.findViewById(R.id.budget_warning);
        budgetPeriodLabel = view.findViewById(R.id.budget_period_label);
        ring = view.findViewById(R.id.budget_ring);
        budgetInput = view.findViewById(R.id.budget_input);

        fromButton = view.findViewById(R.id.duration_from);
        toButton = view.findViewById(R.id.duration_to);
        quickMonth = view.findViewById(R.id.quick_month);
        quick30 = view.findViewById(R.id.quick_30);
        quickYear = view.findViewById(R.id.quick_year);

        currentMonth();

        fromButton.setOnClickListener(v -> pickDate(true));
        toButton.setOnClickListener(v -> pickDate(false));
        quickMonth.setOnClickListener(v -> {
            currentMonth();
            refresh();
        });
        quick30.setOnClickListener(v -> {
            lastDays(30);
            refresh();
        });
        quickYear.setOnClickListener(v -> {
            currentYear();
            refresh();
        });

        view.findViewById(R.id.budget_update).setOnClickListener(v -> updateBudget());

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    // --- Choix de la durée ---

    private void currentMonth() {
        Calendar today = Calendar.getInstance();
        from = startOfDay(today);
        from.set(Calendar.DAY_OF_MONTH, 1);
        to = (Calendar) from.clone();
        to.add(Calendar.MONTH, 1);
    }

    private void currentYear() {
        Calendar today = Calendar.getInstance();
        from = startOfDay(today);
        from.set(Calendar.MONTH, Calendar.JANUARY);
        from.set(Calendar.DAY_OF_MONTH, 1);
        to = (Calendar) from.clone();
        to.add(Calendar.YEAR, 1);
    }

    private void lastDays(int days) {
        Calendar today = startOfDay(Calendar.getInstance());
        to = addDays(today, 1);
        from = addDays(to, -days);
    }

    private void pickDate(boolean changingFrom) {
        Calendar displayed = changingFrom ? from : addDays(to, -1);
        int year = displayed.get(Calendar.YEAR);
        int month = displayed.get(Calendar.MONTH);
        int day = displayed.get(Calendar.DAY_OF_MONTH);

        new DatePickerDialog(requireContext(), (v, y, m, d) -> {
            Calendar chosen = new Calendar.Builder()
                    .setCalendarType("gregory")
                    .setDate(y, m, d)
                    .build();
            if (changingFrom) {
                from = chosen;
                if (!to.after(from)) {
                    to = addDays(from, 1);
                }
            } else {
                to = addDays(chosen, 1);
                if (!from.before(to)) {
                    from = addDays(to, -1);
                }
            }
            refresh();
        }, year, month, day).show();
    }

    private static Calendar startOfDay(Calendar c) {
        Calendar copy = (Calendar) c.clone();
        copy.set(Calendar.HOUR_OF_DAY, 0);
        copy.set(Calendar.MINUTE, 0);
        copy.set(Calendar.SECOND, 0);
        copy.set(Calendar.MILLISECOND, 0);
        return copy;
    }

    private static Calendar addDays(Calendar c, int days) {
        Calendar copy = (Calendar) c.clone();
        copy.add(Calendar.DAY_OF_MONTH, days);
        return copy;
    }

    private String formatDate(Calendar c) {
        return new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(c.getTime());
    }

    // --- Calculs et affichage ---

    private void refresh() {
        String fromText = formatDate(from);
        String toText = formatDate(addDays(to, -1));
        fromButton.setText(fromText);
        toButton.setText(toText);

        double budget = getBudget(rangeKey());
        double spent = dbHelper.getTotalExpense(from.getTimeInMillis(), to.getTimeInMillis());
        double remaining = budget - spent;
        int percent = budget > 0 ? (int) Math.round(spent * 100 / budget) : 0;

        budgetValue.setText(Money.format(budget));
        budgetSpent.setText(Money.format(spent));
        budgetRemaining.setText(Money.format(remaining));
        budgetPeriodLabel.setText(getString(R.string.budget_period_format, fromText, toText));
        ring.setProgress(percent);
        budgetWarning.setVisibility(percent >= 75 ? View.VISIBLE : View.GONE);
        updateQuickButtons();
    }

    /** Met en évidence le raccourci qui correspond à la durée affichée. */
    private void updateQuickButtons() {
        boolean isMonth = sameRange(from, to, currentMonthFrom(), currentMonthTo());
        boolean is30 = sameRange(from, to, lastDaysFrom(30), lastDaysTo());
        boolean isYear = sameRange(from, to, currentYearFrom(), currentYearTo());
        quickMonth.setSelected(isMonth);
        quick30.setSelected(is30);
        quickYear.setSelected(isYear);
        int white = getResources().getColor(R.color.white, requireContext().getTheme());
        int muted = getResources().getColor(R.color.text_secondary, requireContext().getTheme());
        quickMonth.setTextColor(isMonth ? white : muted);
        quick30.setTextColor(is30 ? white : muted);
        quickYear.setTextColor(isYear ? white : muted);
    }

    private static Calendar currentMonthFrom() {
        Calendar c = startOfDay(Calendar.getInstance());
        c.set(Calendar.DAY_OF_MONTH, 1);
        return c;
    }

    private static Calendar currentMonthTo() {
        Calendar c = currentMonthFrom();
        c.add(Calendar.MONTH, 1);
        return c;
    }

    private static Calendar currentYearFrom() {
        Calendar c = startOfDay(Calendar.getInstance());
        c.set(Calendar.MONTH, Calendar.JANUARY);
        c.set(Calendar.DAY_OF_MONTH, 1);
        return c;
    }

    private static Calendar currentYearTo() {
        Calendar c = currentYearFrom();
        c.add(Calendar.YEAR, 1);
        return c;
    }

    private static Calendar lastDaysFrom(int days) {
        Calendar c = startOfDay(Calendar.getInstance());
        c.add(Calendar.DAY_OF_MONTH, 1 - days);
        return c;
    }

    private static Calendar lastDaysTo() {
        Calendar c = startOfDay(Calendar.getInstance());
        c.add(Calendar.DAY_OF_MONTH, 1);
        return c;
    }

    private static boolean sameRange(Calendar a1, Calendar a2, Calendar b1, Calendar b2) {
        return a1.getTimeInMillis() == b1.getTimeInMillis()
                && a2.getTimeInMillis() == b2.getTimeInMillis();
    }

    /** Une clé stable par durée, pour mémoriser un budget différent pour chaque période. */
    private String rangeKey() {
        SimpleDateFormat fmt = new SimpleDateFormat("yyyyMMdd", Locale.getDefault());
        return fmt.format(from.getTime()) + "_" + fmt.format(addDays(to, -1).getTime());
    }

    private double getBudget(String key) {
        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return prefs.getFloat("budget_" + key, (float) DEFAULT_BUDGET);
    }

    private void updateBudget() {
        String raw = budgetInput.getText() == null ? "" : budgetInput.getText().toString().trim();
        try {
            double value = Double.parseDouble(raw.replace(',', '.'));
            if (value <= 0) {
                throw new NumberFormatException();
            }
            SharedPreferences prefs = requireContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            prefs.edit().putFloat("budget_" + rangeKey(), (float) value).apply();

            budgetInput.setText("");
            budgetInput.clearFocus();
            android.view.inputmethod.InputMethodManager imm =
                    (android.view.inputmethod.InputMethodManager)
                            requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(budgetInput.getWindowToken(), 0);
            }
            refresh();
            Toast.makeText(requireContext(), R.string.expense_updated, Toast.LENGTH_SHORT).show();
        } catch (NumberFormatException e) {
            budgetInput.setError(getString(R.string.error_amount_invalid));
        }
    }
}
