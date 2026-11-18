package com.mrpbox.emulator;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.LruCache;

/**
 * MRP files do not contain a standard icon, so the library generates a stable,
 * colourful icon from the game name.  The same name always gets the same icon.
 */
public final class IconFactory {
    private static final int[] COLORS = {
            0xFF1565C0, 0xFF00897B, 0xFF6A1B9A, 0xFFC62828,
            0xFF2E7D32, 0xFFEF6C00, 0xFF4527A0, 0xFF00838F,
            0xFFAD1457, 0xFF37474F, 0xFF5D4037, 0xFF283593
    };

    private static final LruCache<String, Bitmap> CACHE =
            new LruCache<String, Bitmap>(6 * 1024 * 1024) {
                @Override
                protected int sizeOf(String key, Bitmap value) {
                    return value.getByteCount();
                }
            };

    private IconFactory() {
    }

    public static Bitmap getIcon(String name, int sizePx) {
        int size = Math.max(32, sizePx);
        String key = (name == null ? "" : name) + "#" + size;
        Bitmap cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        Bitmap bitmap = create(name, size);
        CACHE.put(key, bitmap);
        return bitmap;
    }

    private static Bitmap create(String name, int size) {
        String text = name == null ? "" : name.trim();
        if (text.length() == 0) {
            text = "MRP";
        }

        int hash = text.hashCode();
        int index = (hash & 0x7FFFFFFF) % COLORS.length;
        int base = COLORS[index];
        int light = lighten(base, 0.20f);
        int dark = darken(base, 0.22f);

        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        RectF rect = new RectF(0, 0, size, size);
        float radius = size * 0.24f;
        paint.setShader(new LinearGradient(0, 0, size, size,
                new int[]{light, base, dark}, null, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rect, radius, radius, paint);
        paint.setShader(null);

        // A soft highlight in the top-right corner gives the flat icon depth.
        paint.setColor(0x22FFFFFF);
        canvas.drawCircle(size * 0.82f, size * 0.18f, size * 0.30f, paint);
        paint.setColor(0x11000000);
        canvas.drawCircle(size * 0.18f, size * 0.88f, size * 0.36f, paint);

        String glyph = glyphFor(text);
        paint.setColor(Color.WHITE);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(size * (glyph.length() > 1 ? 0.38f : 0.46f));
        paint.setShadowLayer(Math.max(1f, size * 0.025f), 0, size * 0.02f, 0x55000000);

        Paint.FontMetrics metrics = paint.getFontMetrics();
        float baseline = size * 0.5f - (metrics.ascent + metrics.descent) * 0.5f;
        canvas.drawText(glyph, size * 0.5f, baseline, paint);
        return bitmap;
    }

    private static String glyphFor(String text) {
        if (text.length() == 0) {
            return "M";
        }
        char first = text.charAt(0);
        if (first >= 0x80) {
            return String.valueOf(first);
        }
        int end = 1;
        while (end < text.length() && end < 2
                && Character.isLetterOrDigit(text.charAt(end))) {
            end++;
        }
        return text.substring(0, end).toUpperCase(java.util.Locale.US);
    }

    private static int lighten(int color, float amount) {
        int r = Math.min(255, (int) (Color.red(color) + (255 - Color.red(color)) * amount));
        int g = Math.min(255, (int) (Color.green(color) + (255 - Color.green(color)) * amount));
        int b = Math.min(255, (int) (Color.blue(color) + (255 - Color.blue(color)) * amount));
        return Color.rgb(r, g, b);
    }

    private static int darken(int color, float amount) {
        int r = Math.max(0, (int) (Color.red(color) * (1f - amount)));
        int g = Math.max(0, (int) (Color.green(color) * (1f - amount)));
        int b = Math.max(0, (int) (Color.blue(color) * (1f - amount)));
        return Color.rgb(r, g, b);
    }
}
