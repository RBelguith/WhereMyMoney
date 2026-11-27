package com.example.wheremymoney;

/**
 * Modèle d'une transaction (dépense OU revenu).
 * Une classe "modèle" (ou POJO) ne contient que des données.
 */
public class Expense {

    // --- Types de transaction (valeurs stockées en base) ---
    public static final String TYPE_EXPENSE = "expense";
    public static final String TYPE_INCOME = "income";

    // Identifiant unique en base (0 = transaction pas encore enregistrée)
    private long id;

    private double amount;   // montant (ex : 12.50)
    private String category; // ex : "food", "transport", "salary"
    private String note;     // texte libre, peut être vide
    private long date;       // timestamp (millisecondes depuis 1970)
    private String type;     // TYPE_EXPENSE ou TYPE_INCOME

    // Constructeur vide requis par SQLite (le curseur en a besoin)
    public Expense() {
        this.type = TYPE_EXPENSE;
    }

    // Nouvelle transaction (avant enregistrement) — dépense par défaut
    public Expense(double amount, String category, String note, long date) {
        this(amount, category, note, date, TYPE_EXPENSE);
    }

    // Nouvelle transaction avec son type explicite
    public Expense(double amount, String category, String note, long date, String type) {
        this.amount = amount;
        this.category = category;
        this.note = note;
        this.date = date;
        this.type = type;
    }

    // --- Helpers métier ---

    public boolean isIncome() {
        return TYPE_INCOME.equals(type);
    }

    /** Signe pour l'affichage : "-45,00 €" pour une dépense, "+1200,00 €" pour un revenu. */
    public String signedAmount() {
        return (isIncome() ? "+" : "-") + amount;
    }

    // --- Getters et Setters ---

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public long getDate() {
        return date;
    }

    public void setDate(long date) {
        this.date = date;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }
}
