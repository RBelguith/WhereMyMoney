package com.example.wheremymoney;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * Graphique en camembert dessiné à la main.
 *
 * Principe : on redéfinit onDraw() et on découpe des parts avec drawArc().
 * Une part = un arc de cercle de `sweep` degrés.
 *
 * Pourquoi une vue custom ? Android n'a pas de widget camembart intégré.
 * Dessiner soi-même évite d'ajouter une bibliothèque externe, et c'est
 * l'occasion de comprendre le cycle de mesure/dessin d'une vue :
 *
 *   onMeasure()  → Android demande "combien de place tu veux ?"
 *   onDraw()      → on dessine dans le Canvas fourni
 */
public class PieChartView extends View {

    private final List<Float> values = new ArrayList<>();
    private final List<Integer> colors = new ArrayList<>();

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint emptyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    // RectF réutilisé entre chaque dessin : on ne l'alloue PAS dans onDraw()
    // (créer un objet à chaque frame déclencherait un cycle de garbage collector)
    private final RectF oval = new RectF();

    public PieChartView(Context context) {
        this(context, null);
    }

    public PieChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        emptyPaint.setColor(0xFFBBBBBB);
        emptyPaint.setTextSize(40f);
        emptyPaint.setTextAlign(Paint.Align.CENTER);
    }

    /** Alimente le graphique : une valeur + une couleur par part. */
    public void setData(List<Float> newValues, List<Integer> newColors) {
        values.clear();
        values.addAll(newValues);
        colors.clear();
        colors.addAll(newColors);
        invalidate(); // demande un nouveau dessin
    }

    private float total() {
        float sum = 0;
        for (float v : values) {
            sum += v;
        }
        return sum;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float total = total();
        float size = Math.min(getWidth(), getHeight()) - 16f;

        // RectF = rectangle englobant le cercle complet
        float left = (getWidth() - size) / 2f;
        float top = (getHeight() - size) / 2f;
        oval.set(left, top, left + size, top + size);

        if (values.isEmpty() || total <= 0) {
            canvas.drawText("∅", getWidth() / 2f, getHeight() / 2f + 14f, emptyPaint);
            return;
        }

        float startAngle = -90f; // 0° pointe vers la droite ; -90° vers le haut
        for (int i = 0; i < values.size(); i++) {
            float sweep = 360f * values.get(i) / total; // part en degrés
            paint.setColor(colors.get(i));
            canvas.drawArc(oval, startAngle, sweep, true, paint);
            startAngle += sweep;
        }
    }
}
