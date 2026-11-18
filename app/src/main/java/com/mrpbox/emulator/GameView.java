package com.mrpbox.emulator;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

/**
 * Draws the emulator frame buffer at the resolution configured in settings.
 *
 * <p>Frame copying and RGB565 conversion run on a dedicated render thread.
 * The UI thread only draws the most recently completed bitmap, so a slow
 * device cannot stall the emulator while it is uploading a frame.</p>
 */
public class GameView extends View {
    private final Object bitmapLock = new Object();

    private Bitmap frontBitmap;
    private Bitmap backBitmap;
    private volatile int frameW = 240;
    private volatile int frameH = 320;

    private final Paint paint = new Paint();
    private final Paint fpsPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fpsBackgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect dst = new Rect();
    private final RectF fpsBackground = new RectF();
    private boolean tracking;
    private int displayMode = AppSettings.DISPLAY_FIT_TOP;
    private volatile boolean showFps;
    private volatile int fps;
    private int fpsFrames;
    private long fpsWindowStart;

    private volatile boolean running;
    private Thread renderThread;

    public GameView(Context context) {
        super(context);
        setBackgroundColor(Color.BLACK);
        setFocusable(true);
        setFocusableInTouchMode(true);
        paint.setFilterBitmap(false);
        paint.setAntiAlias(false);
        paint.setDither(false);
        fpsPaint.setColor(Color.WHITE);
        fpsPaint.setTextSize(dp(11));
        fpsPaint.setTypeface(Typeface.DEFAULT_BOLD);
        fpsPaint.setShadowLayer(dp(1), 0, dp(1), 0xAA000000);
        fpsBackgroundPaint.setColor(0x88000000);
    }

    private final Runnable frameLoop = new Runnable() {
        @Override
        public void run() {
            renderLoop();
        }
    };

    private void renderLoop() {
        while (running) {
            try {
                if (getWindowVisibility() != VISIBLE || getVisibility() != VISIBLE) {
                    Thread.sleep(50);
                    continue;
                }

                int w = EmulatorActivity.nativeGetFrameWidth();
                int h = EmulatorActivity.nativeGetFrameHeight();
                if (w > 0 && h > 0 && (w != frameW || h != frameH || frontBitmap == null)) {
                    applyFrameSize(w, h);
                }

                boolean updated = false;
                Bitmap localBack;
                synchronized (bitmapLock) {
                    localBack = backBitmap;
                }
                if (localBack != null && EmulatorActivity.nativeCopyFrame(localBack)) {
                    synchronized (bitmapLock) {
                        Bitmap tmp = frontBitmap;
                        frontBitmap = backBitmap;
                        backBitmap = tmp;
                    }
                    countFrame();
                    postInvalidateOnAnimation();
                    updated = true;
                }
                if (!updated) {
                    Thread.sleep(2);
                }
            } catch (InterruptedException e) {
                break;
            } catch (Throwable ignored) {
                // A render failure must never kill the emulator process.
                try {
                    Thread.sleep(50);
                } catch (InterruptedException e) {
                    break;
                }
            }
        }
    }

    private void applyFrameSize(int w, int h) {
        if (w <= 0 || h <= 0) {
            return;
        }
        Bitmap newFront = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565);
        Bitmap newBack = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565);
        synchronized (bitmapLock) {
            frontBitmap = newFront;
            backBitmap = newBack;
            frameW = w;
            frameH = h;
        }
        post(new Runnable() {
            @Override
            public void run() {
                updateDst(getWidth(), getHeight());
                invalidate();
            }
        });
    }

    public void setDisplayMode(int mode) {
        if (mode < AppSettings.DISPLAY_FIT_TOP || mode > AppSettings.DISPLAY_CROP) {
            mode = AppSettings.DISPLAY_FIT_TOP;
        }
        if (displayMode != mode) {
            displayMode = mode;
            updateDst(getWidth(), getHeight());
            invalidate();
        }
    }

    public int getDisplayMode() {
        return displayMode;
    }

    public void setShowFps(boolean value) {
        if (showFps != value) {
            showFps = value;
            fpsFrames = 0;
            fps = 0;
            fpsWindowStart = SystemClock.elapsedRealtime();
            invalidate();
        }
    }

    public void setSmoothScaling(boolean value) {
        if (paint.isFilterBitmap() != value) {
            paint.setFilterBitmap(value);
            paint.setAntiAlias(value);
            invalidate();
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        fpsWindowStart = SystemClock.elapsedRealtime();
        if (renderThread != null) {
            return;
        }
        running = true;
        renderThread = new Thread(frameLoop, "mrpbox-render");
        renderThread.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        running = false;
        Thread thread = renderThread;
        renderThread = null;
        if (thread != null) {
            thread.interrupt();
            try {
                thread.join(500);
            } catch (InterruptedException ignored) {
            }
        }
        super.onDetachedFromWindow();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        updateDst(w, h);
    }

    private void updateDst(int w, int h) {
        if (w <= 0 || h <= 0) {
            return;
        }
        if (displayMode == AppSettings.DISPLAY_STRETCH) {
            dst.set(0, 0, w, h);
            return;
        }
        float scale;
        if (displayMode == AppSettings.DISPLAY_CROP) {
            scale = Math.max(w / (float) frameW, h / (float) frameH);
        } else {
            scale = Math.min(w / (float) frameW, h / (float) frameH);
        }
        int dw = Math.max(1, Math.round(frameW * scale));
        int dh = Math.max(1, Math.round(frameH * scale));
        int left = (w - dw) / 2;
        int top;
        if (displayMode == AppSettings.DISPLAY_FIT_TOP) {
            top = 0;
        } else {
            top = (h - dh) / 2;
        }
        dst.set(left, top, left + dw, top + dh);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (dst.isEmpty()) {
            updateDst(getWidth(), getHeight());
        }
        canvas.drawColor(Color.BLACK);
        synchronized (bitmapLock) {
            if (frontBitmap != null) {
                canvas.drawBitmap(frontBitmap, null, dst, paint);
            }
        }
        if (showFps) {
            drawFps(canvas);
        }
    }

    private void countFrame() {
        long now = SystemClock.elapsedRealtime();
        if (fpsWindowStart == 0) {
            fpsWindowStart = now;
        }
        fpsFrames++;
        long elapsed = now - fpsWindowStart;
        if (elapsed >= 1000) {
            fps = Math.round(fpsFrames * 1000f / elapsed);
            fpsFrames = 0;
            fpsWindowStart = now;
        }
    }

    private void drawFps(Canvas canvas) {
        String text = fps + " FPS";
        float paddingX = dp(7);
        float paddingY = dp(4);
        float width = fpsPaint.measureText(text);
        Paint.FontMetrics metrics = fpsPaint.getFontMetrics();
        float height = metrics.descent - metrics.ascent;
        float left = (dst.isEmpty() ? 0 : dst.left) + dp(8);
        float top = (dst.isEmpty() ? 0 : dst.top) + dp(8);
        fpsBackground.set(left, top, left + width + paddingX * 2,
                top + height + paddingY * 2);
        canvas.drawRoundRect(fpsBackground, dp(6), dp(6), fpsBackgroundPaint);
        canvas.drawText(text, left + paddingX, top + paddingY - metrics.ascent, fpsPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (dst.isEmpty()) {
            updateDst(getWidth(), getHeight());
        }
        float x = event.getX();
        float y = event.getY();
        int action = event.getActionMasked();

        if (action == MotionEvent.ACTION_DOWN) {
            tracking = dst.contains((int) x, (int) y);
            if (!tracking) {
                return false;
            }
        }
        if (!tracking) {
            return false;
        }

        int sx = (int) ((x - dst.left) * frameW / (float) dst.width());
        int sy = (int) ((y - dst.top) * frameH / (float) dst.height());
        if (sx < 0) sx = 0;
        if (sx >= frameW) sx = frameW - 1;
        if (sy < 0) sy = 0;
        if (sy >= frameH) sy = frameH - 1;

        if (action == MotionEvent.ACTION_DOWN) {
            EmulatorActivity.nativeMouse(2, sx, sy); // MR_MOUSE_DOWN
            return true;
        }
        if (action == MotionEvent.ACTION_MOVE) {
            EmulatorActivity.nativeMouse(12, sx, sy); // MR_MOUSE_MOVE
            return true;
        }
        if (action == MotionEvent.ACTION_UP) {
            tracking = false;
            EmulatorActivity.nativeMouse(3, sx, sy); // MR_MOUSE_UP
            performClick();
            return true;
        }
        if (action == MotionEvent.ACTION_CANCEL) {
            tracking = false;
            EmulatorActivity.nativeMouse(3, sx, sy);
            return true;
        }
        return false;
    }

    public Bitmap captureView() {
        int w = Math.max(1, getWidth());
        int h = Math.max(1, getHeight());
        Bitmap shot = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(shot);
        draw(canvas);
        return shot;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private int dp(int value) {
        return Math.round(getResources().getDisplayMetrics().density * value);
    }
}
