package com.example.wheremymoney;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.textfield.TextInputEditText;

import java.text.DateFormat;
import java.util.Calendar;
import java.util.Locale;

/**
 * Écran du formulaire d'ajout d'une dépense.
 * Rôle : collecter les saisies, valider, puis appeler ExpenseDbHelper.insertExpense().
 */
public class AddExpenseActivity extends AppCompatActivity {

    /** Clé utilisée pour transmettre l'id de la dépense à modifier. */
    public static final String EXTRA_EXPENSE_ID = "expense_id";

    private TextInputEditText inputAmount;
    private TextInputEditText inputNote;
    private Spinner spinnerCategory;
    private Button buttonDate;
    private Button buttonTypeExpense;
    private Button buttonTypeIncome;

    // Type de transaction choisi dans la bascule
    private String currentType = Expense.TYPE_EXPENSE;

    // Date choisie, par défaut : aujourd'hui (en millisecondes)
    private long selectedDate = System.currentTimeMillis();

    // -1 = on crée une dépense ; sinon id de la dépense à modifier
    private long editingId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_add_expense);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        inputAmount = findViewById(R.id.input_amount);
        inputNote = findViewById(R.id.input_note);
        spinnerCategory = findViewById(R.id.spinner_category);
        buttonDate = findViewById(R.id.button_date);
        buttonTypeExpense = findViewById(R.id.button_type_expense);
        buttonTypeIncome = findViewById(R.id.button_type_income);

        setupTypeToggle();
        setupCategorySpinner();
        setupDatePicker();

        findViewById(R.id.button_save).setOnClickListener(v -> save());
        findViewById(R.id.button_cancel).setOnClickListener(v -> finish());

        // --- Mode édition : un id a été transmis par MainActivity ? ---
        editingId = getIntent().getLongExtra(EXTRA_EXPENSE_ID, -1);
        if (editingId != -1) {
            fillFormWithExistingExpense();
        }
    }

    /** Pré-remplit le formulaire avec la dépense existante. */
    private void fillFormWithExistingExpense() {
        Expense expense = new ExpenseDbHelper(this).getExpense(editingId);
        if (expense == null) {
            finish(); // dépense introuvable : on referme
            return;
        }

        ((android.widget.TextView) findViewById(R.id.form_title)).setText(R.string.edit_title);
        ((android.widget.Button) findViewById(R.id.button_save)).setText(R.string.save_edit);

        inputAmount.setText(String.format(Locale.US, "%.2f", expense.getAmount()));
        inputNote.setText(expense.getNote());
        selectedDate = expense.getDate();
        updateDateButton();

        // Le type détermine la liste des catégories à afficher
        currentType = expense.getType();
        updateToggleUI();
        setupCategorySpinner();

        // Sélectionner la bonne catégorie dans le spinner
        String[] keys = Category.keysFor(currentType);
        for (int i = 0; i < keys.length; i++) {
            if (keys[i].equals(expense.getCategory())) {
                spinnerCategory.setSelection(i);
                break;
            }
        }
    }

    /** Bascule Expense / Income : change le type ET la liste des catégories. */
    private void setupTypeToggle() {
        buttonTypeExpense.setOnClickListener(v -> {
            currentType = Expense.TYPE_EXPENSE;
            updateToggleUI();
            setupCategorySpinner();
        });
        buttonTypeIncome.setOnClickListener(v -> {
            currentType = Expense.TYPE_INCOME;
            updateToggleUI();
            setupCategorySpinner();
        });
        updateToggleUI();
    }

    private void updateToggleUI() {
        boolean expense = Expense.TYPE_EXPENSE.equals(currentType);
        buttonTypeExpense.setSelected(expense);
        buttonTypeIncome.setSelected(!expense);
        buttonTypeExpense.setTextColor(getResources().getColor(
                expense ? R.color.white : R.color.text_secondary, getTheme()));
        buttonTypeIncome.setTextColor(getResources().getColor(
                expense ? R.color.text_secondary : R.color.white, getTheme()));
    }

    /** Remplit le menu déroulant avec les catégories du type courant, traduites. */
    private void setupCategorySpinner() {
        String[] keys = Category.keysFor(currentType);
        String[] labels = new String[keys.length];
        for (int i = 0; i < keys.length; i++) {
            labels[i] = Category.label(this, keys[i]);
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(adapter);
    }

    /** Affiche la date choisie sur le bouton et ouvre le calendrier au clic. */
    private void setupDatePicker() {
        updateDateButton();

        buttonDate.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            calendar.setTimeInMillis(selectedDate);

            DatePickerDialog dialog = new DatePickerDialog(this,
                    (view, year, month, dayOfMonth) -> {
                        Calendar chosen = Calendar.getInstance();
                        chosen.set(year, month, dayOfMonth, 12, 0, 0); // midi = évite le décalage de fuseau
                        selectedDate = chosen.getTimeInMillis();
                        updateDateButton();
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH));
            dialog.show();
        });
    }

    private void updateDateButton() {
        DateFormat format = DateFormat.getDateInstance(DateFormat.MEDIUM);
        buttonDate.setText(format.format(new java.util.Date(selectedDate)));
    }

    /** Valide les saisies puis enregistre dans SQLite. */
    private void save() {
        // --- 1. Lire et nettoyer le montant ---
        String rawAmount = inputAmount.getText() == null
                ? "" : inputAmount.getText().toString().trim();

        if (rawAmount.isEmpty()) {
            inputAmount.setError(getString(R.string.error_amount_empty));
            inputAmount.requestFocus();
            return;
        }

        // On accepte la virgule des claviers français : "12,50" → "12.50"
        double amount;
        try {
            amount = Double.parseDouble(rawAmount.replace(',', '.'));
        } catch (NumberFormatException e) {
            inputAmount.setError(getString(R.string.error_amount_invalid));
            inputAmount.requestFocus();
            return;
        }

        if (amount <= 0) {
            inputAmount.setError(getString(R.string.error_amount_invalid));
            inputAmount.requestFocus();
            return;
        }

        // --- 2. Lire la note (facultative) ---
        String note = inputNote.getText() == null
                ? "" : inputNote.getText().toString().trim();

        // --- 3. Lire la catégorie : position du spinner → clé ---
        String[] keys = Category.keysFor(currentType);
        String category = keys[spinnerCategory.getSelectedItemPosition()];

        // --- 4. Enregistrer ou modifier ---
        Expense expense = new Expense(amount, category, note, selectedDate, currentType);
        ExpenseDbHelper dbHelper = new ExpenseDbHelper(this);

        if (editingId != -1) {
            expense.setId(editingId);
            dbHelper.updateExpense(expense);
            Toast.makeText(this, R.string.expense_updated, Toast.LENGTH_SHORT).show();
        } else {
            dbHelper.insertExpense(expense);
            Toast.makeText(this, R.string.expense_saved, Toast.LENGTH_SHORT).show();
        }

        finish(); // retourne à MainActivity (onResume rechargera la liste)
    }
}
