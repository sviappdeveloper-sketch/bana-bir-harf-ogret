package com.sviapp.birharfogret;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** Okudukca asagidan yukari dolan Elif. */
final class ElifView extends View {
    static final int GREEN = 0xFF0C4A3E, GOLD = 0xFFF5D27A, DIM = 0xFF23705F;
    private static final Path LETTER = new Path();
    static {
        LETTER.moveTo(99f, 692f);
        LETTER.quadTo(119f, 735f, 125f, 672f);
        LETTER.lineTo(149f, 428f);
        LETTER.quadTo(179f, 100f, 135f, 15f);
        LETTER.quadTo(125f, -3f, 116f, 0f);
        LETTER.quadTo(106f, 3f, 107f, 48f);
        LETTER.quadTo(108f, 86f, 99f, 173.5f);
        LETTER.quadTo(90f, 261f, 72f, 396f);
        LETTER.lineTo(51f, 562f);
        LETTER.quadTo(48f, 583f, 57f, 603f);
        LETTER.close();
    }
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float fill;

    ElifView(Context c) { super(c); }

    /** Yatayda cx merkezli, top noktasindan baslayan h yuksekliginde Elif. */
    static Path letter(float cx, float top, float h) {
        float s = h / 709.4f, sx = s * 1.55f;
        Matrix m = new Matrix();
        m.setScale(sx, -s);
        m.postTranslate(cx - 105.7f * sx, top + h);
        Path p = new Path();
        LETTER.transform(m, p);
        return p;
    }

    void show(float from, float to) {
        fill = to;
        if (from >= 0 && from != to) {
            ValueAnimator a = ValueAnimator.ofFloat(from, to).setDuration(700);
            a.addUpdateListener(v -> { fill = (float) v.getAnimatedValue(); invalidate(); });
            a.start();
        }
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        float h = getHeight(), pad = h * .02f, lh = h - 2 * pad;
        Path p = letter(getWidth() / 2f, pad, lh);
        paint.setColor(DIM);
        c.drawPath(p, paint);
        c.save();
        c.clipRect(0, pad + lh * (1 - fill), getWidth(), h);
        paint.setColor(GOLD);
        c.drawPath(p, paint);
        c.restore();
    }
}
