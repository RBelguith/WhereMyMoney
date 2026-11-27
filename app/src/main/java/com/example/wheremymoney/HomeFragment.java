package com.example.wheremymoney;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/** Écran Accueil : solde, revenus, dépenses et dernières transactions. */
public class HomeFragment extends Fragment implements ExpenseAdapter.OnExpenseClickListener {

    /** Actions que MainActivity sait faire pour nous (changer d'onglet). */
    public interface HomeActions {
        void openHistory();
        void openSettings();
    }

    private ExpenseDbHelper dbHelper;
    private ExpenseAdapter adapter;

    private TextView balanceValue;
    private TextView incomeValue;
    private TextView expenseValue;
    private TextView overviewFood;
    private TextView overviewTransport;
    private TextView overviewShopping;
    private TextView overviewOthers;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        dbHelper = new ExpenseDbHelper(requireContext());
        balanceValue = view.findViewById(R.id.balance_value);
        incomeValue = view.findViewById(R.id.income_value);
        expenseValue = view.findViewById(R.id.expense_value);
        overviewFood = view.findViewById(R.id.overview_food);
        overviewTransport = view.findViewById(R.id.overview_transport);
        overviewShopping = view.findViewById(R.id.overview_shopping);
        overviewOthers = view.findViewById(R.id.overview_others);

        // --- Dernières transactions (3 maximum) ---
        RecyclerView recent = view.findViewById(R.id.recycler_recent);
        recent.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ExpenseAdapter(this);
        recent.setAdapter(adapter);

        // --- Boutons ---
        view.findViewById(R.id.button_add_transaction).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AddExpenseActivity.class)));

        view.findViewById(R.id.see_all).setOnClickListener(v -> {
            if (getActivity() instanceof HomeActions) {
                ((HomeActions) getActivity()).openHistory();
            }
        });

        view.findViewById(R.id.button_settings).setOnClickListener(v -> {
            if (getActivity() instanceof HomeActions) {
                ((HomeActions) getActivity()).openSettings();
            }
        });

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        double balance = dbHelper.getBalance();
        double income = dbHelper.getTotalIncome();
        double expenses = dbHelper.getTotalExpense();

        balanceValue.setText(Money.format(balance));
        incomeValue.setText(Money.format(income));
        expenseValue.setText(Money.format(expenses));

        // --- Vue des dépenses du mois en cours ---
        java.util.Calendar start = java.util.Calendar.getInstance();
        start.set(java.util.Calendar.DAY_OF_MONTH, 1);
        start.set(java.util.Calendar.HOUR_OF_DAY, 0);
        start.set(java.util.Calendar.MINUTE, 0);
        start.set(java.util.Calendar.SECOND, 0);
        start.set(java.util.Calendar.MILLISECOND, 0);
        java.util.Calendar end = (java.util.Calendar) start.clone();
        end.add(java.util.Calendar.MONTH, 1);

        java.util.Map<String, Double> byCategory =
                dbHelper.getTotalByCategory(start.getTimeInMillis(), end.getTimeInMillis());
        double monthTotal = dbHelper.getTotalExpense(start.getTimeInMillis(), end.getTimeInMillis());

        setOverviewPercent(overviewFood, byCategory.get("food"), monthTotal);
        setOverviewPercent(overviewTransport, byCategory.get("transport"), monthTotal);
        setOverviewPercent(overviewShopping, byCategory.get("shopping"), monthTotal);

        // "Others" = tout ce qui n'est pas food/transport/shopping
        double others = byCategory.getOrDefault("leisure", 0.0)
                + byCategory.getOrDefault("housing", 0.0)
                + byCategory.getOrDefault("health", 0.0)
                + byCategory.getOrDefault("other", 0.0);
        setOverviewPercent(overviewOthers, others, monthTotal);

        List<Expense> all = dbHelper.getAllExpenses();
        // La maquette n'affiche que 3 transactions sur l'accueil
        adapter.setExpenses(all.subList(0, Math.min(3, all.size())));
    }

    @Override
    public void onExpenseClick(Expense expense) {
        Intent intent = new Intent(requireContext(), AddExpenseActivity.class);
        intent.putExtra(AddExpenseActivity.EXTRA_EXPENSE_ID, expense.getId());
        startActivity(intent);
    }

    private void setOverviewPercent(TextView view, Double amount, double total) {
        int percent = (total > 0 && amount != null)
                ? (int) Math.round(amount * 100 / total) : 0;
        view.setText(percent + "%");
    }

    @Override
    public void onExpenseLongClick(Expense expense) {
        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle(R.string.delete_title)
                .setMessage(R.string.delete_message)
                .setPositiveButton(R.string.delete_confirm, (dialog, which) -> {
                    dbHelper.deleteExpense(expense.getId());
                    refresh();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
