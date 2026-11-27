package com.example.wheremymoney;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Adaptateur RecyclerView : transforme une List<Expense> en lignes visibles.
 *
 * Deux présentations :
 *  - accueil : lignes seules (3 dernières transactions)
 *  - historique : lignes regroupées sous un en-tête de date ("25 NOV. 2026")
 */
public class ExpenseAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_EXPENSE = 0;
    private static final int TYPE_DATE_HEADER = 1;

    /** Notifie l'écran des interactions avec une ligne. */
    public interface OnExpenseClickListener {
        void onExpenseClick(Expense expense);

        void onExpenseLongClick(Expense expense);
    }

    private final List<Object> items = new ArrayList<>();
    private final OnExpenseClickListener clickListener;
    private final boolean showDateHeaders;

    public ExpenseAdapter(OnExpenseClickListener clickListener) {
        this(clickListener, false);
    }

    public ExpenseAdapter(OnExpenseClickListener clickListener, boolean showDateHeaders) {
        this.clickListener = clickListener;
        this.showDateHeaders = showDateHeaders;
    }

    /** Remplace tout le contenu de la liste. */
    public void setExpenses(List<Expense> newExpenses) {
        items.clear();

        DateFormat dateFormat = DateFormat.getDateInstance(DateFormat.MEDIUM);
        String previousDate = null;
        for (Expense expense : newExpenses) {
            String dateLabel = dateFormat.format(new Date(expense.getDate()))
                    .toUpperCase(Locale.getDefault());

            if (showDateHeaders && !dateLabel.equals(previousDate)) {
                items.add(dateLabel);
                previousDate = dateLabel;
            }
            items.add(expense);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position) instanceof String ? TYPE_DATE_HEADER : TYPE_EXPENSE;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_DATE_HEADER) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_date_header, parent, false);
            return new DateHeaderHolder(view);
        }
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_expense, parent, false);
        return new ExpenseHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof DateHeaderHolder) {
            ((DateHeaderHolder) holder).label.setText((String) items.get(position));
            return;
        }

        Expense expense = (Expense) items.get(position);
        ExpenseHolder h = (ExpenseHolder) holder;

        String categoryLabel = Category.label(h.itemView.getContext(), expense.getCategory());
        h.category.setText(categoryLabel);
        h.note.setText(expense.getNote());
        h.date.setVisibility(showDateHeaders ? View.GONE : View.VISIBLE);
        h.date.setText(DateFormat.getDateInstance(DateFormat.MEDIUM)
                .format(new Date(expense.getDate())));

        // Icône de la catégorie (image vectorielle), fond vert (revenu) ou rouge (dépense)
        h.icon.setImageResource(Category.iconResId(expense.getCategory()));
        h.iconBg.setBackgroundResource(expense.isIncome()
                ? R.drawable.bg_circle_green : R.drawable.bg_circle_red);

        h.amount.setText(Money.formatSigned(expense.getAmount(), expense.isIncome()));
        h.amount.setTextColor(ContextCompat.getColor(h.itemView.getContext(),
                expense.isIncome() ? R.color.income_green : R.color.expense_red));

        h.itemView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onExpenseClick(expense);
            }
        });
        h.itemView.setOnLongClickListener(v -> {
            if (clickListener != null) {
                clickListener.onExpenseLongClick(expense);
                return true;
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ExpenseHolder extends RecyclerView.ViewHolder {
        final ImageView icon;
        final FrameLayout iconBg;
        final TextView category;
        final TextView note;
        final TextView date;
        final TextView amount;

        ExpenseHolder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.expense_icon);
            iconBg = itemView.findViewById(R.id.expense_icon_bg);
            category = itemView.findViewById(R.id.expense_category);
            note = itemView.findViewById(R.id.expense_note);
            date = itemView.findViewById(R.id.expense_date);
            amount = itemView.findViewById(R.id.expense_amount);
        }
    }

    static class DateHeaderHolder extends RecyclerView.ViewHolder {
        final TextView label;

        DateHeaderHolder(@NonNull View itemView) {
            super(itemView);
            label = (TextView) itemView;
        }
    }
}
