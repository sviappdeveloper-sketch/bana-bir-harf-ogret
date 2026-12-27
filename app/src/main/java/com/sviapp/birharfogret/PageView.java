package com.sviapp.birharfogret;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.OverScroller;

/** Tek PDF sayfasi: iki parmakla ya da cift dokunusla yakinlasir, yana kaydirinca sayfa degisir. */
final class PageView extends View {
    interface Host { void turn(int by); void sharpen(float zoom); }

    private static final float MAX = 4;
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF box = new RectF();
    private final Host host;
    private final ScaleGestureDetector pinch;
    private final GestureDetector touch;
    private final OverScroller scroller;
    private Bitmap page;
    private float downX, downY;
    private boolean swipe;
    private float ratio = 1.4f, zoom = 1, x, y;

    PageView(Context c, Host host) {
        super(c);
        this.host = host;
        setBackgroundColor(0xFFDDE6E3);
        scroller = new OverScroller(c);
        pinch = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector d) { zoomTo(zoom * d.getScaleFactor(), d.getFocusX(), d.getFocusY()); return true; }
            @Override public void onScaleEnd(ScaleGestureDetector d) { host.sharpen(zoom); }
        });
        touch = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { scroller.forceFinished(true); return true; }
            @Override public boolean onScroll(MotionEvent a, MotionEvent b, float dx, float dy) { x -= dx; y -= dy; settle(); return true; }
            @Override public boolean onFling(MotionEvent a, MotionEvent b, float vx, float vy) {
                scroller.fling((int) x, (int) y, (int) vx, (int) vy, (int) Math.min(0, getWidth() - w()), 0, (int) Math.min(0, getHeight() - h()), 0);
                postInvalidateOnAnimation();
                return true;
            }
            @Override public boolean onDoubleTap(MotionEvent e) { zoomTo(zoom > 1.05f ? 1 : 2.2f, e.getX(), e.getY()); host.sharpen(zoom); return true; }
            @Override public boolean onSingleTapConfirmed(MotionEvent e) { performClick(); return true; }
        });
    }

    private float w() { return getWidth() * zoom; }
    private float h() { return getWidth() * ratio * zoom; }

    float zoom() { return zoom; }

    void step(float by) { zoomTo(zoom * by, getWidth() / 2f, getHeight() / 3f); host.sharpen(zoom); }

    /** Yeni sayfa: yakinlik korunur, basa donulur. */
    void show(Bitmap b, float ratio, boolean fresh) {
        page = b;
        this.ratio = ratio;
        if (fresh) y = 0;
        settle();
    }

    private void zoomTo(float to, float fx, float fy) {
        to = Math.max(1, Math.min(MAX, to));
        float k = to / zoom;
        x = fx - (fx - x) * k;
        y = fy - (fy - y) * k;
        zoom = to;
        settle();
    }

    private void settle() {
        x = Math.max(Math.min(0, getWidth() - w()), Math.min(0, x));
        y = h() <= getHeight() ? (getHeight() - h()) / 2 : Math.max(getHeight() - h(), Math.min(0, y));
        invalidate();
    }

    @Override protected void onSizeChanged(int w, int h, int a, int b) { settle(); }

    @Override public void computeScroll() {
        if (scroller.computeScrollOffset()) { x = scroller.getCurrX(); y = scroller.getCurrY(); settle(); postInvalidateOnAnimation(); }
    }

    @Override public boolean performClick() { return super.performClick(); }

    @Override public boolean onTouchEvent(MotionEvent e) {
        int act = e.getActionMasked();
        if (act == MotionEvent.ACTION_DOWN) { downX = e.getX(); downY = e.getY(); swipe = zoom < 1.05f; }
        if (act == MotionEvent.ACTION_POINTER_DOWN) swipe = false;
        if (act == MotionEvent.ACTION_UP && swipe) {
            float dx = e.getX() - downX, dy = e.getY() - downY;
            if (Math.abs(dx) > getWidth() / 6f && Math.abs(dx) > Math.abs(dy) * 1.3f) host.turn(dx < 0 ? 1 : -1);
        }
        pinch.onTouchEvent(e);
        if (!pinch.isInProgress()) touch.onTouchEvent(e);
        return true;
    }

    @Override protected void onDraw(Canvas c) {
        box.set(x, y, x + w(), y + h());
        paint.setColor(0xFFFFFFFF);
        c.drawRect(box, paint);
        if (page != null) c.drawBitmap(page, null, box, paint);
    }
}
