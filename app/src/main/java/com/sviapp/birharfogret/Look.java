package com.sviapp.birharfogret;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Renk ciftleri, yazi tipleri ve kucuk gorunum yardimcilari. */
final class Look {
    /** Tur sirasi: ayet, kelime, hadis, soz, tavsiye. */
    static final int[] BG = {0xFF0E4D3C, 0xFF16245C, 0xFF6A1B33, 0xFF2B2147, 0xFFA63A16};
    static final int[] FG = {0xFFF3E3B3, 0xFFFFC93C, 0xFFFFD9C7, 0xFFB9F0D4, 0xFFFFF0DC};
    /** Kelime ekrani: her kelime icin zit iki renk. */
    static final int[][] PAIRS = {
        {0xFF16245C, 0xFFFFC93C}, {0xFF7A1238, 0xFFFFC2D1}, {0xFF0B4F4A, 0xFFFFD6A0},
        {0xFF3A1D6E, 0xFFA8F0C6}, {0xFF8A2B0B, 0xFFCDEBFF}};

    /** Turun renk sirasi: Kur'an ayetle, nadir kelimeler kelimelerle ayni. */
    static int of(int type) { return type == Slots.QURAN ? Slots.AYET : type == Slots.RARE ? Slots.WORDS : type; }

    private static Typeface regular, bold, arabic;

    static Typeface font(Context c, boolean b) {
        if (regular == null) {
            regular = new Typeface.Builder(c.getAssets(), "rubik.ttf").setFontVariationSettings("'wght' 400").build();
            bold = new Typeface.Builder(c.getAssets(), "rubik.ttf").setFontVariationSettings("'wght' 700").build();
        }
        return b ? bold : regular;
    }

    static Typeface arabic(Context c) {
        if (arabic == null) arabic = Typeface.createFromAsset(c.getAssets(), "amiri.ttf");
        return arabic;
    }

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static TextView text(Context c, CharSequence s, float sp, int color, boolean b) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(font(c, b));
        t.setLineSpacing(0, 1.18f);
        return t;
    }

    static TextView arabicText(Context c, String s, float sp, int color) {
        // Durak isaretleri onceki kelimenin ustunde durur; aradaki bosluk onlari satir disina itiyor.
        TextView t = text(c, s.replaceAll(" (?=[\\u06D6-\\u06DC])", ""), sp, color, false);
        t.setPadding(0, dp(c, 10), 0, 0);
        t.setTypeface(arabic(c));
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
        t.setTextLocale(new java.util.Locale("ar"));
        t.setLineSpacing(0, 1.1f);
        return t;
    }

    /** En uzun kelimenin tek satira sigdigi en buyuk boyut (sp). */
    static int fit(TextView t, int min, int max, int widthPx) {
        android.text.TextPaint p = new android.text.TextPaint(t.getPaint());
        for (; max > min + 1; max--) {
            p.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, max, t.getResources().getDisplayMetrics()));
            float w = 0;
            for (String word : t.getText().toString().split("\\s+")) w = Math.max(w, p.measureText(word));
            if (w <= widthPx * .98f) break;
        }
        return max;
    }

    /** Kelimeler ortadan bolunmesin diye ust siniri fit() belirler. */
    static void autoSize(TextView t, int min, int max, int widthPx) {
        max = fit(t, min, max, widthPx);
        t.setAutoSizeTextTypeUniformWithConfiguration(min, max, 1, TypedValue.COMPLEX_UNIT_SP);
    }

    static TextView button(Context c, String s, int bg, int fg) {
        TextView t = text(c, s, 18, fg, true);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(c, 56));
        t.setPadding(dp(c, 20), dp(c, 10), dp(c, 20), dp(c, 10));
        GradientDrawable g = new GradientDrawable();
        g.setColor(bg);
        g.setCornerRadius(dp(c, 28));
        t.setBackground(new RippleDrawable(ColorStateList.valueOf((fg & 0xFFFFFF) | 0x33000000), g, null));
        t.setClickable(true);
        t.setFocusable(true);
        t.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View v, android.view.accessibility.AccessibilityNodeInfo n) {
                super.onInitializeAccessibilityNodeInfo(v, n);
                n.setClassName("android.widget.Button");
            }
        });
        return t;
    }

    static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout.LayoutParams lp(int w, int h, float weight) { return new LinearLayout.LayoutParams(w, h, weight); }

    static LinearLayout.LayoutParams wide(Context c, int topDp) {
        LinearLayout.LayoutParams p = lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0);
        p.topMargin = dp(c, topDp);
        return p;
    }

    interface Insets { void apply(int top, int bottom); }

    /** Icerik durum ve gezinme cubuklarinin altina tasar; ic boslugu cagiran verir. */
    static void edgeToEdge(Activity a, View root, boolean lightNav, Insets cb) {
        if (Build.VERSION.SDK_INT >= 30) {
            a.getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController w = a.getWindow().getDecorView().getWindowInsetsController();
            int m = WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            if (w != null) w.setSystemBarsAppearance(lightNav ? m : 0, m);
        } else {
            a.getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | (lightNav ? View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0));
        }
        root.setOnApplyWindowInsetsListener((v, i) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets s = i.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                cb.apply(s.top, s.bottom);
            } else cb.apply(i.getSystemWindowInsetTop(), i.getSystemWindowInsetBottom());
            return i;
        });
        root.requestApplyInsets();
    }

    private Look() {}
}
