package com.example.wheremymoney;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Gère la base de données SQLite locale de l'application.
 *
 * SQLiteOpenHelper s'occupe de :
 *  - créer la base la première fois (onCreate)
 *  - la mettre à jour si on change la structure (onUpgrade)
 *  - ouvrir/fermer la connexion automatiquement
 */
public class ExpenseDbHelper extends SQLiteOpenHelper {

    // --- Constantes de la base de données ---
    private static final String DATABASE_NAME = "wheremymoney.db";
    private static final int DATABASE_VERSION = 2; // v2 : ajout de la colonne "type"

    private static final String TABLE_EXPENSES = "expenses";

    // Colonnes
    private static final String COL_ID = "id";
    private static final String COL_AMOUNT = "amount";
    private static final String COL_CATEGORY = "category";
    private static final String COL_NOTE = "note";
    private static final String COL_DATE = "date";
    private static final String COL_TYPE = "type"; // "expense" ou "income"

    public ExpenseDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    // Appelé la PREMIÈRE fois seulement : on crée la table
    @Override
    public void onCreate(SQLiteDatabase db) {
        String sql = "CREATE TABLE " + TABLE_EXPENSES + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_AMOUNT + " REAL NOT NULL, "
                + COL_CATEGORY + " TEXT NOT NULL, "
                + COL_NOTE + " TEXT, "
                + COL_DATE + " INTEGER NOT NULL, "
                + COL_TYPE + " TEXT NOT NULL DEFAULT '" + Expense.TYPE_EXPENSE + "'"
                + ")";
        db.execSQL(sql);
    }

    /**
     * Appelé quand on augmente DATABASE_VERSION.
     * On ajoute la colonne sans détruire la table : les données existantes survivent.
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            // Migration v1 → v2 : ALTER TABLE est non destructif
            db.execSQL("ALTER TABLE " + TABLE_EXPENSES
                    + " ADD COLUMN " + COL_TYPE + " TEXT NOT NULL DEFAULT '"
                    + Expense.TYPE_EXPENSE + "'");
            // Les anciennes lignes deviennent automatiquement des dépenses
        }
    }

    // ---------- CREATE : ajouter une transaction ----------

    /** Insère une transaction et renvoie son id (mis à jour automatiquement). */
    public long insertExpense(Expense e) {
        SQLiteDatabase db = getWritableDatabase(); // ouvre la base en écriture

        ContentValues values = new ContentValues();
        values.put(COL_AMOUNT, e.getAmount());
        values.put(COL_CATEGORY, e.getCategory());
        values.put(COL_NOTE, e.getNote());
        values.put(COL_DATE, e.getDate());
        values.put(COL_TYPE, e.getType());

        long id = db.insert(TABLE_EXPENSES, null, values);
        db.close();

        e.setId(id);
        return id;
    }

    // ---------- READ : lire les transactions ----------

    private Expense rowToExpense(Cursor cursor) {
        Expense e = new Expense();
        e.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID)));
        e.setAmount(cursor.getDouble(cursor.getColumnIndexOrThrow(COL_AMOUNT)));
        e.setCategory(cursor.getString(cursor.getColumnIndexOrThrow(COL_CATEGORY)));
        e.setNote(cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTE)));
        e.setDate(cursor.getLong(cursor.getColumnIndexOrThrow(COL_DATE)));
        e.setType(cursor.getString(cursor.getColumnIndexOrThrow(COL_TYPE)));
        return e;
    }

    /** Renvoie toutes les transactions, de la plus récente à la plus ancienne. */
    public List<Expense> getAllExpenses() {
        List<Expense> expenses = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_EXPENSES,
                null,                       // toutes les colonnes
                null,                       // pas de filtre (WHERE)
                null,
                null,
                null,
                COL_DATE + " DESC"          // ORDER BY date DESC
        );

        while (cursor.moveToNext()) {
            expenses.add(rowToExpense(cursor));
        }

        cursor.close(); // IMPORTANT : toujours fermer le curseur
        db.close();
        return expenses;
    }

    /** Lit UNE transaction à partir de son id (pour pré-remplir le formulaire). */
    public Expense getExpense(long id) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_EXPENSES, null,
                COL_ID + " = ?", new String[]{String.valueOf(id)},
                null, null, null);

        Expense expense = null;
        if (cursor.moveToFirst()) {
            expense = rowToExpense(cursor);
        }

        cursor.close();
        db.close();
        return expense;
    }

    // ---------- TOTAUX : solde, revenus, dépenses ----------

    /** Somme d'un type donné ("expense" ou "income"). */
    public double getTotalByType(String type) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT SUM(" + COL_AMOUNT + ") FROM " + TABLE_EXPENSES
                        + " WHERE " + COL_TYPE + " = ?",
                new String[]{type});
        double total = 0;
        if (cursor.moveToFirst() && !cursor.isNull(0)) {
            total = cursor.getDouble(0); // 0 = première colonne du résultat
        }
        cursor.close();
        db.close();
        return total;
    }

    /** Somme d'un type sur une période [from, to[ (dates en millisecondes). */
    public double getTotalByType(String type, long from, long to) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT SUM(" + COL_AMOUNT + ") FROM " + TABLE_EXPENSES
                        + " WHERE " + COL_TYPE + " = ? AND " + COL_DATE + " >= ? AND " + COL_DATE + " < ?",
                new String[]{type, String.valueOf(from), String.valueOf(to)});
        double total = 0;
        if (cursor.moveToFirst() && !cursor.isNull(0)) {
            total = cursor.getDouble(0);
        }
        cursor.close();
        db.close();
        return total;
    }

    /** Dépenses sur une période [from, to[. */
    public double getTotalExpense(long from, long to) {
        return getTotalByType(Expense.TYPE_EXPENSE, from, to);
    }

    /** Total des dépenses. */
    public double getTotalExpense() {
        return getTotalByType(Expense.TYPE_EXPENSE);
    }

    /** Total des revenus. */
    public double getTotalIncome() {
        return getTotalByType(Expense.TYPE_INCOME);
    }

    /** Solde = revenus − dépenses (peut être négatif). */
    public double getBalance() {
        return getTotalIncome() - getTotalExpense();
    }

    /**
     * Pour les statistiques : total des DÉPENSES par catégorie.
     * Renvoie par exemple : {food=320.5, transport=80.0, leisure=45.0}
     */
    public java.util.Map<String, Double> getTotalByCategory() {
        java.util.Map<String, Double> totals = new java.util.LinkedHashMap<>();
        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT " + COL_CATEGORY + ", SUM(" + COL_AMOUNT + ") "
                        + "FROM " + TABLE_EXPENSES + " "
                        + "WHERE " + COL_TYPE + " = ? "
                        + "GROUP BY " + COL_CATEGORY
                        + " ORDER BY SUM(" + COL_AMOUNT + ") DESC",
                new String[]{Expense.TYPE_EXPENSE});

        while (cursor.moveToNext()) {
            totals.put(cursor.getString(0), cursor.getDouble(1));
        }

        cursor.close();
        db.close();
        return totals;
    }

    /** Total des dépenses par catégorie sur une période [from, to[. */
    public java.util.Map<String, Double> getTotalByCategory(long from, long to) {
        java.util.Map<String, Double> totals = new java.util.LinkedHashMap<>();
        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT " + COL_CATEGORY + ", SUM(" + COL_AMOUNT + ") "
                        + "FROM " + TABLE_EXPENSES + " "
                        + "WHERE " + COL_TYPE + " = ? AND " + COL_DATE + " >= ? AND " + COL_DATE + " < ? "
                        + "GROUP BY " + COL_CATEGORY
                        + " ORDER BY SUM(" + COL_AMOUNT + ") DESC",
                new String[]{Expense.TYPE_EXPENSE,
                        String.valueOf(from), String.valueOf(to)});

        while (cursor.moveToNext()) {
            totals.put(cursor.getString(0), cursor.getDouble(1));
        }

        cursor.close();
        db.close();
        return totals;
    }

    // ---------- UPDATE ----------

    /** Met à jour une transaction existante. L'id ne change pas. */
    public void updateExpense(Expense e) {
        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(COL_AMOUNT, e.getAmount());
        values.put(COL_CATEGORY, e.getCategory());
        values.put(COL_NOTE, e.getNote());
        values.put(COL_DATE, e.getDate());
        values.put(COL_TYPE, e.getType());

        db.update(
                TABLE_EXPENSES,
                values,
                COL_ID + " = ?",                       // WHERE id = ?
                new String[]{String.valueOf(e.getId())}
        );
        db.close();
    }

    // ---------- DELETE ----------

    public void deleteExpense(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_EXPENSES, COL_ID + " = ?", new String[]{String.valueOf(id)});
        db.close();
    }
}
