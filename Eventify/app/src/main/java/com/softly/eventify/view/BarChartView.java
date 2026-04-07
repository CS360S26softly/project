package com.softly.eventify.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import com.softly.eventify.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Custom View that renders a simple bar chart with labelled axes and a grid.
 * Used by the organiser analytics screen to visualise event performance metrics.
 */
public class BarChartView extends View {

    public static class Entry {
        public final String label;
        public final float value;

        public Entry(String label, float value) {
            this.label = label;
            this.value = value;
        }
    }

    private List<Entry> entries = new ArrayList<>();

    private final Paint barPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public BarChartView(Context context) {
        super(context);
        init();
    }

    public BarChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public BarChartView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        init();
    }

    private void init() {
        barPaint.setStyle(Paint.Style.FILL);
        barPaint.setColor(getContext().getColor(R.color.secondary_color));

        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(1f);
        gridPaint.setColor(getContext().getColor(R.color.tertiary_text_color));
        gridPaint.setAlpha(60);

        labelPaint.setColor(getContext().getColor(R.color.tertiary_text_color));
        labelPaint.setTextSize(sp(9));
    }

    public void setData(List<Entry> entries) {
        this.entries = entries;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (entries.isEmpty()) return;

        float w = getWidth();
        float h = getHeight();

        float leftPad   = dp(42);
        float rightPad  = dp(8);
        float topPad    = dp(8);
        float bottomPad = dp(52);

        float chartL = leftPad;
        float chartR = w - rightPad;
        float chartT = topPad;
        float chartB = h - bottomPad;
        float chartW = chartR - chartL;
        float chartH = chartB - chartT;

        // ── Compute y-axis max ──
        float maxVal = 0;
        for (Entry e : entries) maxVal = Math.max(maxVal, e.value);
        int step    = maxVal <= 400 ? 100 : 400;
        float yMax  = (float)(Math.ceil(maxVal / step) * step);
        int  ySteps = (int)(yMax / step);

        // ── Grid lines + Y labels ──
        labelPaint.setTextAlign(Paint.Align.RIGHT);
        for (int i = 0; i <= ySteps; i++) {
            float val = i * step;
            float y   = chartB - (val / yMax) * chartH;
            canvas.drawLine(chartL, y, chartR, y, gridPaint);
            canvas.drawText(String.valueOf((int) val), chartL - dp(4), y + sp(4), labelPaint);
        }

        // ── Bars + X labels ──
        float slotW  = chartW / entries.size();
        float barW   = slotW * 0.45f;
        float radius = dp(3);

        for (int i = 0; i < entries.size(); i++) {
            Entry e          = entries.get(i);
            float slotCenter = chartL + i * slotW + slotW / 2f;
            float barL       = slotCenter - barW / 2f;
            float barR       = slotCenter + barW / 2f;
            float barH       = (e.value / yMax) * chartH;
            float barT       = chartB - barH;

            // Draw bar
            canvas.drawRoundRect(new RectF(barL, barT, barR, chartB), radius, radius, barPaint);

            // Draw x-axis label (rotated 45°)
            canvas.save();
            canvas.translate(slotCenter, chartB + dp(6));
            canvas.rotate(40);
            labelPaint.setTextAlign(Paint.Align.LEFT);
            String lbl = e.label.length() > 11 ? e.label.substring(0, 10) + "…" : e.label;
            canvas.drawText(lbl, 0, 0, labelPaint);
            canvas.restore();
        }
    }

    private float dp(float dp) {
        return dp * getResources().getDisplayMetrics().density;
    }

    private float sp(float sp) {
        return sp * getResources().getDisplayMetrics().scaledDensity;
    }
}
