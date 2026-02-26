package org.parrothat.picolarium;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

public class LabelOverlayView extends View {

    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private SkyRenderer.ScreenLabel[] labels = new SkyRenderer.ScreenLabel[0];
    private final float density;

    public LabelOverlayView(Context ctx) {
        super(ctx);
        density = getResources().getDisplayMetrics().density;

        textPaint.setTextSize(12f * density);
        textPaint.setColor(0xFFFFFFFF);

        bgPaint.setColor(0x88000000);
    }

    public void setLabels(SkyRenderer.ScreenLabel[] labels) {
        this.labels = (labels != null) ? labels : new SkyRenderer.ScreenLabel[0];
        postInvalidateOnAnimation();
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);

        SkyRenderer.ScreenLabel[] arr = labels;
        if (arr == null) return;

        for (SkyRenderer.ScreenLabel l : arr) {
            if (l == null) continue;

            String t = l.text;
            float x = l.x;
            float y = l.y;

            float pad = 4f * density;
            float w = textPaint.measureText(t);
            float h = textPaint.getTextSize();

            RectF r = new RectF(
                    x - w / 2f - pad,
                    y - h - pad,
                    x + w / 2f + pad,
                    y + pad
            );

            c.drawRoundRect(r, 6f * density, 6f * density, bgPaint);

            textPaint.setColor(l.argb);
            c.drawText(t, x - w / 2f, y, textPaint);
        }
    }
}