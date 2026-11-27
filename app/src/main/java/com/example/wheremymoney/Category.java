package com.example.wheremymoney;

import android.content.Context;

/**
 * Gère les catégories de dépenses.
 *
 * On stocke en base une CLÉ stable ("food", "transport"...) et non le texte affiché :
 * si l'utilisateur passe du français à l'anglais, les données restent lisibles
 * car on convertit la clé en texte au moment de l'affichage.
 */
public final class Category {

    public static final String FOOD = "food";
    public static final String TRANSPORT = "transport";
    public static final String LEISURE = "leisure";
    public static final String HOUSING = "housing";
    public static final String HEALTH = "health";
    public static final String OTHER = "other";

    // Catégories de revenus
    public static final String SALARY = "salary";
    public static final String GIFT = "gift";
    public static final String SHOPPING = "shopping";

    private Category() {
        // classe utilitaire : pas d'instance
    }

    /** Toutes les clés, dans l'ordre d'affichage du menu déroulant. */
    public static String[] allKeys() {
        return new String[]{FOOD, TRANSPORT, LEISURE, HOUSING, HEALTH, OTHER};
    }

    /** Catégories proposées pour un revenu. */
    public static String[] allIncomeKeys() {
        return new String[]{SALARY, GIFT, SHOPPING, OTHER};
    }

    /** Catégories correspondant au type choisi dans le formulaire. */
    public static String[] keysFor(String type) {
        return Expense.TYPE_INCOME.equals(type) ? allIncomeKeys() : allKeys();
    }

    /** Traduit une clé en libellé localisé ("food" → "Alimentation" / "Food"). */
    public static String label(Context context, String key) {
        return context.getString(labelResId(key));
    }

    /** Renvoie la couleur assignée à la catégorie (pour les graphiques). */
    public static int colorResId(String key) {
        switch (key) {
            case FOOD:
                return R.color.cat_food;
            case TRANSPORT:
                return R.color.cat_transport;
            case LEISURE:
                return R.color.cat_leisure;
            case HOUSING:
                return R.color.cat_housing;
            case HEALTH:
                return R.color.cat_health;
            case SALARY:
            case GIFT:
                return R.color.income_green;
            case SHOPPING:
                return R.color.cat_leisure;
            case OTHER:
            default:
                return R.color.cat_other;
        }
    }

    /** Renvoie l'id du drawable de l'icône de la catégorie. */
    public static int iconResId(String key) {
        if (key == null) {
            return R.drawable.ic_cat_other;
        }
        switch (key) {
            case FOOD:
                return R.drawable.ic_cat_food;
            case TRANSPORT:
                return R.drawable.ic_cat_transport;
            case LEISURE:
                return R.drawable.ic_cat_leisure;
            case HOUSING:
                return R.drawable.ic_cat_housing;
            case HEALTH:
                return R.drawable.ic_cat_health;
            case SALARY:
                return R.drawable.ic_cat_salary;
            case GIFT:
                return R.drawable.ic_cat_gift;
            case SHOPPING:
                return R.drawable.ic_cat_shopping;
            case OTHER:
            default:
                return R.drawable.ic_cat_other;
        }
    }

    /** Renvoie l'id de la ressource string correspondant à la clé. */
    public static int labelResId(String key) {
        switch (key) {
            case FOOD:
                return R.string.category_food;
            case TRANSPORT:
                return R.string.category_transport;
            case LEISURE:
                return R.string.category_leisure;
            case HOUSING:
                return R.string.category_housing;
            case HEALTH:
                return R.string.category_health;
            case SALARY:
                return R.string.category_salary;
            case GIFT:
                return R.string.category_gift;
            case SHOPPING:
                return R.string.category_shopping;
            case OTHER:
            default:
                return R.string.category_other;
        }
    }
}
