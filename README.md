# WhereMyMoney 💸

Application Android de suivi de son argent : solde, revenus, dépenses, historique,
statistiques et budget. Interface sombre/violet et montants en **dinars tunisiens (DT)**,
reproduisant la maquette fournie.

**Technologies** : Java + XML (aucun Jetpack Compose) · SQLite · Material Design 3 · Bilingue FR/EN

**Design** : fond en dégradé bleu nuit, cartes sombres à liseré, carte de solde violette
dégradée, pastilles de catégories colorées, barre du bas à coins arrondis avec indicateur
violet, montants en **DT** avec signe vert/rouge.

---

## Fonctionnalités

| Écran | Détail |
|---|---|
| 🏠 Accueil | `Hello Ranim`, solde total (revenus − dépenses), cartes Revenus/Dépenses, 3 dernières transactions, bouton `Add Transaction` |
| 📋 Historique | recherche par mot-clé, filtres `All / Expense / Income`, totaux, liste complète |
| 💰 Budget | budget mensuel (1 000 DT par défaut), barre d'utilisation, alerte à 75 %, mise à jour du plafond |
| 📊 Stats | camembert par catégorie, périodes `This Month / Last Month / This Year`, comparaison des 6 derniers mois |
| ⚙️ Paramètres | interrupteurs Dark Mode / Notifications / Budget Alerts, export CSV, version 1.0.0 |
| ➕ Transaction | bascule `Expense / Income`, montant avec suffixe `DT`, catégories adaptées au type, date, description |
| ✏️ Modifier / 🗑️ Supprimer | appui court → formulaire pré-rempli ; appui long → confirmation |
| 🌍 Bilingue | 🇬🇧 anglais (langue par défaut) et 🇫🇷 français selon la langue du téléphone |
| 💾 Persistance | SQLite locale + `SharedPreferences` pour le budget et les réglages |

---

## Architecture du projet

```
app/src/main/
├── AndroidManifest.xml
├── java/com/example/wheremymoney/
│   ├── SplashActivity.java            écran de lancement (logo + tagline)
│   ├── MainActivity.java              hôte : fragments + BottomNavigationView
│   ├── HomeFragment.java              tableau de bord
│   ├── HistoryFragment.java           recherche + filtres + liste
│   ├── BudgetFragment.java            suivi du budget mensuel
│   ├── StatsFragment.java             graphiques et périodes
│   ├── SettingsFragment.java          réglages + export CSV
│   ├── AddExpenseActivity.java        formulaire (création ET modification)
│   ├── ExpenseAdapter.java            List<Expense> → lignes RecyclerView
│   ├── ExpenseDbHelper.java           SQLite : CREATE/READ/UPDATE/DELETE + totaux
│   ├── Expense.java                   modèle (dont le type expense/income)
│   ├── Category.java                  clé stable → libellé traduit + couleur
│   ├── Money.java                     formatage centralisé "1,200.00 DT"
│   ├── BudgetPrefs.java               budget mensuel (SharedPreferences)
│   ├── StatsActivity.java             ancien écran autonome (conservé)
│   └── PieChartView.java              camembert dessiné sur Canvas
└── res/
    ├── layout/                        activity_main, fragment_*, item_*
    ├── menu/bottom_nav.xml            Home / History / Budget / Stats
    ├── drawable/                      cartes, boutons, dégradés et icônes vectorielles
    ├── color/nav_item.xml             violet si sélectionné, gris sinon
    ├── values/                        🇬🇧 textes par défaut + palette sombre
    └── values-fr/                     🇫🇷 traduction française
```

### Navigation

`MainActivity` ne contient plus la liste : elle affiche un `FrameLayout` et une
`BottomNavigationView`. Le bouton ⚙︎ de l'accueil ouvre `SettingsFragment` ; le bouton
`See all` sélectionne l'onglet Historique ; `Retour` depuis Paramètres revient à l'accueil.

### Schéma de la base de données (version 2)

```sql
CREATE TABLE expenses (
    id       INTEGER PRIMARY KEY AUTOINCREMENT,
    amount   REAL NOT NULL,
    category TEXT NOT NULL,   -- clé stable : "food", "salary", ...
    note     TEXT,
    date     INTEGER NOT NULL,-- timestamp en millisecondes
    type     TEXT NOT NULL DEFAULT 'expense' -- 'expense' ou 'income'
);
```

La migration v1 → v2 utilise `ALTER TABLE ... ADD COLUMN` : **les données existantes
sont conservées** et deviennent des dépenses. On stocke des clés stables en base ;
le libellé affiché est traduit au dernier moment via `Category.label()`. Changer de
langue ne casse donc jamais les données.

---

## Compilation et exécution

```bash
# APK de debug
gradlew assembleDebug

# Installer sur un émulateur / téléphone connecté
adb install -r app\build\outputs\apk\debug\app-debug.apk

# Lancer
adb shell am start -n com.example.wheremymoney/.SplashActivity
```

Depuis Android Studio : ouvrir le projet, puis le bouton **▶ Run**.
**Prérequis** : Android SDK (API 24 minimum), JDK 11+.

---

## Parcours de test

1. Accueil → `Add Transaction` → choisir `Income`, saisir 1 200 DT, catégorie `Salary`, enregistrer
2. Ajouter une `Expense` de 45 DT (Food) : le solde et la carte Dépenses se mettent à jour
3. Onglet **History** → chercher « food », essayer les filtres `Expense` et `Income`
4. Onglet **Budget** → voir `Spent`, `Remaining` et l'alerte ; saisir un nouveau plafond
5. Onglet **Stats** → basculer `This Month / Last Month / This Year`
6. ⚙︎ → exporter les données : le fichier `wheremymoney_transactions.csv` est créé
7. Appui court sur une ligne → modifier ; appui long → supprimer
8. Changer la langue du téléphone (fr-FR / en-US) → tous les textes suivent, les montants restent en DT

---

## Pistes d'évolution

- [ ] Export PDF réel (l'écran affiche pour l'instant « bientôt disponible »)
- [ ] Notifications et alertes de budget effectives (réglages mémorisés seulement)
- [ ] Catégories personnalisables
- [ ] Migration vers Room (surcouche Google au-dessus de SQLite)
