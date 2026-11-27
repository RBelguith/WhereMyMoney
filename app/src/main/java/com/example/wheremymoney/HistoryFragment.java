package com.example.wheremymoney;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** ÉCRAN HISTORIQUE : recherche + filtres All / Expense / Income + liste complète. */
public class HistoryFragment extends Fragment
        implements ExpenseAdapter.OnExpenseClickListener, TextWatcher {

    private static final String FILTER_ALL = "all";
    private static final String FILTER_EXPENSE = Expense.TYPE_EXPENSE;
    private static final String FILTER_INCOME = Expense.TYPE_INCOME;

    private ExpenseDbHelper dbHelper;
    private ExpenseAdapter adapter;
    private List<Expense> allExpenses = new ArrayList<>();
    private String currentFilter = FILTER_ALL;
    private String query = "";

    private Button buttonAll;
    private Button buttonExpense;
    private Button buttonIncome;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_history, container, false);

        dbHelper = new ExpenseDbHelper(requireContext());

        RecyclerView recycler = view.findViewById(R.id.recycler_history);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ExpenseAdapter(this, true); // groupes par date comme sur la maquette
        recycler.setAdapter(adapter);

        view.findViewById(R.id.button_back).setOnClickListener(v -> {
            com.google.android.material.bottomnavigation.BottomNavigationView nav =
                    requireActivity().findViewById(R.id.bottom_nav);
            if (nav != null) {
                nav.setSelectedItemId(R.id.nav_home);
            }
        });

        buttonAll = view.findViewById(R.id.filter_all);
        buttonExpense = view.findViewById(R.id.filter_expense);
        buttonIncome = view.findViewById(R.id.filter_income);

        buttonAll.setOnClickListener(v -> setFilter(FILTER_ALL));
        buttonExpense.setOnClickListener(v -> setFilter(FILTER_EXPENSE));
        buttonIncome.setOnClickListener(v -> setFilter(FILTER_INCOME));

        ((EditText) view.findViewById(R.id.search_field)).addTextChangedListener(this);

        // État initial des filtres : "All" actif
        setFilter(FILTER_ALL);

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        allExpenses = dbHelper.getAllExpenses();
        ((TextView) requireView().findViewById(R.id.history_income))
                .setText(Money.format(dbHelper.getTotalIncome()));
        ((TextView) requireView().findViewById(R.id.history_expense))
                .setText(Money.format(dbHelper.getTotalExpense()));
        applyFilters();
    }

    /** Filtre par type ET par mots-clés dans la note ou la catégorie. */
    private void applyFilters() {
        List<Expense> result = new ArrayList<>();
        String q = query.toLowerCase(Locale.getDefault()).trim();

        for (Expense e : allExpenses) {
            if (!FILTER_ALL.equals(currentFilter) && !currentFilter.equals(e.getType())) {
                continue;
            }
            String label = Category.label(requireContext(), e.getCategory()).toLowerCase(Locale.getDefault());
            String note = e.getNote() == null ? "" : e.getNote().toLowerCase(Locale.getDefault());
            if (!q.isEmpty() && !label.contains(q) && !note.contains(q)) {
                continue;
            }
            result.add(e);
        }

        adapter.setExpenses(result);
    }

    /** Met à jour l'apparence des 3 boutons de filtre. */
    private void setFilter(String filter) {
        currentFilter = filter;
        buttonAll.setSelected(FILTER_ALL.equals(filter));
        buttonExpense.setSelected(FILTER_EXPENSE.equals(filter));
        buttonIncome.setSelected(FILTER_INCOME.equals(filter));

        int activeColor = getResources().getColor(R.color.white, requireContext().getTheme());
        int inactiveColor = getResources().getColor(R.color.text_secondary, requireContext().getTheme());
        buttonAll.setTextColor(FILTER_ALL.equals(filter) ? activeColor : inactiveColor);
        buttonExpense.setTextColor(FILTER_EXPENSE.equals(filter) ? activeColor : inactiveColor);
        buttonIncome.setTextColor(FILTER_INCOME.equals(filter) ? activeColor : inactiveColor);

        applyFilters();
    }

    // --- TextWatcher de la recherche ---

    @Override
    public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {
        query = s.toString();
        applyFilters();
    }

    @Override
    public void afterTextChanged(Editable s) { }

    // --- Clics sur les transactions ---

    @Override
    public void onExpenseClick(Expense expense) {
        Intent intent = new Intent(requireContext(), AddExpenseActivity.class);
        intent.putExtra(AddExpenseActivity.EXTRA_EXPENSE_ID, expense.getId());
        startActivity(intent);
    }

    @Override
    public void onExpenseLongClick(Expense expense) {
        new AlertDialog.Builder(requireContext())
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
