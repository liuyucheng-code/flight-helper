package com.laoxu.flightlog;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;

/** 日历格子：画日期与当天次数，处理轻点 +1 / 长按 -1 */
public class DayView extends View {

    public interface Listener {
        void onDelta(String key, int delta);
    }

    private static final long LONG_PRESS_MS = 480;

    private String key;
    private int day;
    private int count;
    private boolean today;
    private ThemeDef th;
    private Listener listener;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable longPressTask = new Runnable() {
        @Override
        public void run() {
            longFired = true;
            performHaptic();
            if (listener != null) listener.onDelta(key, -1);
        }
    };

    private boolean longFired;
    private boolean down;
    private float downX, downY;

    public DayView(Context c) {
        super(c);
    }

    public void bind(String key, int day, int count, boolean today, ThemeDef th, Listener l) {
        this.key = key;
        this.day = day;
        this.count = count;
        this.today = today;
        this.th = th;
        this.listener = l;
        invalidate();
    }

    public void setCount(int n) {
        if (n == count) return;
        count = n;
        invalidate();
        animate().scaleX(1.12f).scaleY(1.12f).setDuration(90).withEndAction(new Runnable() {
            @Override
            public void run() {
                animate().scaleX(1f).scaleY(1f).setDuration(120).start();
            }
        }).start();
    }

    private void performHaptic() {
        try {
            View v = this;
            v.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (th == null) return;
        float w = getWidth();
        float h = getHeight();
        float pad = dp(1.5f);
        float rad = dp(15);

        if (count > 0) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(th.soft());
            rect.set(pad, pad, w - pad, h - pad);
            canvas.drawRoundRect(rect, rad, rad, paint);
        }

        if (today) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1.6f));
            paint.setColor(th.accent);
            float inset = dp(1.4f);
            rect.set(inset, inset, w - inset, h - inset);
            canvas.drawRoundRect(rect, rad, rad, paint);
            paint.setStyle(Paint.Style.FILL);
        }

        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(count > 0 ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        paint.setTextSize(sp(count > 0 ? 16f : 15.5f));
        paint.setColor(count > 0 ? th.accent : th.text);

        Paint.FontMetrics fm = paint.getFontMetrics();
        float numCenterY = count > 0 ? h * 0.41f : h * 0.5f;
        canvas.drawText(String.valueOf(day), w / 2f, numCenterY - (fm.ascent + fm.descent) / 2f, paint);

        if (count > 0) {
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextSize(sp(10f));
            paint.setColor(th.accent);
            Paint.FontMetrics fm2 = paint.getFontMetrics();
            float cntCenterY = h * 0.72f;
            canvas.drawText("×" + count, w / 2f, cntCenterY - (fm2.ascent + fm2.descent) / 2f, paint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                down = true;
                longFired = false;
                downX = e.getX();
                downY = e.getY();
                animate().scaleX(0.93f).scaleY(0.93f).setDuration(70).start();
                handler.postDelayed(longPressTask, LONG_PRESS_MS);
                return true;

            case MotionEvent.ACTION_MOVE:
                if (down && (Math.abs(e.getX() - downX) > dp(14) || Math.abs(e.getY() - downY) > dp(14))) {
                    cancelPress();
                }
                return true;

            case MotionEvent.ACTION_UP:
                handler.removeCallbacks(longPressTask);
                releaseVisual();
                if (!longFired && listener != null) {
                    listener.onDelta(key, +1);
                }
                longFired = false;
                return true;

            case MotionEvent.ACTION_CANCEL:
                cancelPress();
                return true;
        }
        return super.onTouchEvent(e);
    }

    private void cancelPress() {
        handler.removeCallbacks(longPressTask);
        releaseVisual();
        longFired = false;
    }

    private void releaseVisual() {
        down = false;
        animate().scaleX(1f).scaleY(1f).setDuration(110).start();
    }

    @Override
    protected void onDetachedFromWindow() {
        handler.removeCallbacks(longPressTask);
        super.onDetachedFromWindow();
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private float sp(float v) {
        return v * getResources().getDisplayMetrics().scaledDensity;
    }
}
