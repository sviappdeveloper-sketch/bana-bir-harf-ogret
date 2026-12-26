package com.sviapp.birharfogret;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Kitap kapagi: iki renkli yuzeyde kitabin ilk harfi, renkler ortada yer degistirir. */
final class CoverView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String letter;
    private final int[] pair;

    CoverView(Context c, String title, int[] pair) {
        super(c);
        letter = title.substring(0, 1);
        this.pair = pair;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        paint.setTypeface(Look.font(c, true));
        paint.setTextAlign(Paint.Align.CENTER);
        setClipToOutline(true);
        setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override public void getOutline(View v, android.graphics.Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), Look.dp(v.getContext(), 6)); }
        });
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        paint.setTextSize(h * .62f);
        Paint.FontMetrics m = paint.getFontMetrics();
        float y = h / 2 - (m.ascent + m.descent) / 2;
        for (int i = 0; i < 2; i++) {
            c.save();
            c.clipRect(0, i * h / 2, w, (i + 1) * h / 2);
            c.drawColor(pair[i]);
            paint.setColor(pair[1 - i]);
            c.drawText(letter, w / 2, y, paint);
            c.restore();
        }
    }
}
