package com.mrpbox.emulator;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/**
 * Small hand-drawn toolbar icons (search / sort / refresh) so the home screen
 * does not depend on emoji or platform drawables.  The rounded background and
 * stroke colours match the rest of the library UI.
 */
public class ToolbarIconView extends View {
    public static final int ICON_SEARCH = 0;
    public static final int ICON_SORT = 1;
    public static final int ICON_REFRESH = 2;

    private final Paint backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final int icon;
    private boolean active;
    private final int backgroundColor;
    private final int activeBackgroundColor;
    private final int iconColor;
    private final int activeIconColor;

    public ToolbarIconView(Context context, int icon) {
        super(context);
        this.icon = icon;
        AppTheme.Palette palette = AppTheme.palette(context);
        if (palette.dark) {
            backgroundColor = 0xFF22314A;
            activeBackgroundColor = 0xFF2E4463;
            iconColor = 0xFF9DB8E8;
            activeIconColor = 0xFFD6E4FF;
        } else {
            backgroundColor = 0xFFEEF2FF;
            activeBackgroundColor = 0xFFD9E7FF;
            iconColor = 0xFF1565C0;
            activeIconColor = 0xFF0D47A1;
        }
        setClickable(true);
        setFocusable(false);
        setSoundEffectsEnabled(false);
    }

    public void setActive(boolean value) {
        if (active != value) {
            active = value;
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        float cx = w / 2f;
        float cy = h / 2f;
        float size = Math.min(w, h);

        rect.set(w * 0.035f, h * 0.035f, w * 0.965f, h * 0.965f);
        backgroundPaint.setColor(active ? activeBackgroundColor : backgroundColor);
        canvas.drawRoundRect(rect, size * 0.32f, size * 0.32f, backgroundPaint);

        strokePaint.setColor(active ? activeIconColor : iconColor);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(size * 0.072f);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);

        float s = size * 0.18f;
        if (icon == ICON_SEARCH) {
            canvas.drawCircle(cx - s * 0.30f, cy - s * 0.30f, s * 0.78f, strokePaint);
            canvas.drawLine(cx + s * 0.30f, cy + s * 0.30f,
                    cx + s * 0.98f, cy + s * 0.98f, strokePaint);
        } else if (icon == ICON_SORT) {
            float left = cx - s * 1.0f;
            canvas.drawLine(left, cy - s * 0.78f, cx + s, cy - s * 0.78f, strokePaint);
            canvas.drawLine(left, cy, cx + s * 0.55f, cy, strokePaint);
            canvas.drawLine(left, cy + s * 0.78f, cx + s * 0.10f, cy + s * 0.78f, strokePaint);
        } else {
            RectF arc = new RectF(cx - s, cy - s, cx + s, cy + s);
            canvas.drawArc(arc, -55f, 285f, false, strokePaint);
            double angle = Math.toRadians(-55);
            float ax = cx + s * (float) Math.cos(angle);
            float ay = cy + s * (float) Math.sin(angle);
            canvas.drawLine(ax, ay, ax - s * 0.52f, ay - s * 0.10f, strokePaint);
            canvas.drawLine(ax, ay, ax + s * 0.10f, ay + s * 0.52f, strokePaint);
        }
    }
}
