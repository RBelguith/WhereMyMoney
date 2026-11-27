package com.example.wheremymoney;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.Nullable;

/**
 * Anneau de progression du budget, inspiré de la maquette :
 * cercle gris en fond, arc vert et pourcentage au centre.
 */
public class BudgetRingView extends View {

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();

    private float progress = 0f; // 0 - 100
    private final float density;

    public BudgetRingView(Context context) {
        this(context, null);
    }

    public BudgetRingView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setColor(Color.parseColor("#2E2E55"));

        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setColor(Color.parseColor("#3FEC9A"));
        arcPaint.setStrokeCap(Paint.Cap.ROUND);

        textPaint.setColor(Color.parseColor("#3FEC9A"));
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);
    }

    public void setProgress(float value) {
        progress = Math.max(0f, Math.min(100f, value));
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int size = Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 116, getResources().getDisplayMetrics()));
        setMeasuredDimension(size, size);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float stroke = 9f * density;

        oval.set(stroke / 2f, stroke / 2f, w - stroke / 2f, h - stroke / 2f);
        trackPaint.setStrokeWidth(stroke);
        arcPaint.setStrokeWidth(stroke);

        canvas.drawArc(oval, 0f, 360f, false, trackPaint);
        if (progress > 0f) {
            canvas.drawArc(oval, -90f, 360f * progress / 100f, false, arcPaint);
        }

        textPaint.setTextSize(25f * density);
        String label = Math.round(progress) + "%";
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float y = h / 2f - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(label, w / 2f, y, textPaint);
    }
}
