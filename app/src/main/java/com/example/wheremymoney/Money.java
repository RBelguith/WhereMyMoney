package com.example.wheremymoney;

import java.util.Locale;

/** Formatage centralisé des montants : la maquette utilise des dinars tunisiens (DT). */
public final class Money {

    private Money() {
        // classe utilitaire
    }

    /** Exemple : 1200 → "1,200.00 DT" */
    public static String format(double amount) {
        return String.format(Locale.US, "%,.2f DT", amount);
    }

    /**
     * Signe déterminé par le TYPE et non par le signe du montant stocké :
     * les montants sont positifs en base, une dépense s'affiche avec "-"
     * et un revenu avec "+" (comme sur la maquette).
     */
    public static String formatSigned(double amount, boolean income) {
        return (income ? "+" : "-") + format(Math.abs(amount));
    }
}
