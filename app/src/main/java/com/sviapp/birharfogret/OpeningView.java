package com.sviapp.birharfogret;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import android.view.ViewGroup;

/** Acilis: iki renkli ekranda Elif; sonra iki yari ayrilir ve ana ekran gorunur. */
final class OpeningView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float open;
    private boolean leaving;

    OpeningView(Context c) {
        super(c);
        setContentDescription("Bana Bir Harf Öğret");
        setOnClickListener(v -> leave());
        postDelayed(this::leave, 900);
    }

    private void leave() {
        if (leaving) return;
        leaving = true;
        ValueAnimator a = ValueAnimator.ofFloat(0, 1).setDuration(380);
        a.setInterpolator(new android.view.animation.AccelerateInterpolator(1.4f));
        a.addUpdateListener(v -> { open = (float) v.getAnimatedValue(); invalidate(); });
        a.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator x) {
                post(() -> { if (getParent() != null) ((ViewGroup) getParent()).removeView(OpeningView.this); });
            }
        });
        a.start();
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), mid = h / 2, shift = mid * open;
        Path p = ElifView.letter(w / 2, h * .25f, h * .5f);
        half(c, p, 0, mid, -shift, ElifView.GREEN, ElifView.GOLD, w);
        half(c, p, mid, h, shift, ElifView.GOLD, ElifView.GREEN, w);
        paint.setColor(ElifView.GREEN);
        paint.setTypeface(Look.font(getContext(), true));
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(Look.dp(getContext(), 28));
        c.drawText("Bana Bir Harf Öğret", w / 2, h * .875f + shift, paint);
    }

    private void half(Canvas c, Path p, float top, float bottom, float dy, int bg, int fg, float w) {
        c.save();
        c.translate(0, dy);
        c.clipRect(0, top, w, bottom);
        c.drawColor(bg);
        paint.setColor(fg);
        c.drawPath(p, paint);
        c.restore();
    }
}
