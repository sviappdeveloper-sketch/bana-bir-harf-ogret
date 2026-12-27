package com.sviapp.birharfogret;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup.LayoutParams;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;

/** Kitap sayfasi. Gunun 10 dakikasi dolana kadar ustte geri sayar, dolunca "Kitap" okundu sayilir. */
public class ReaderActivity extends TimedActivity {
    private static final int INK = 0xFF17211E, PAPER = 0xFFFFFFFF;
    private String book;
    private int chapter, top, bottom;
    private float place;
    private ScrollView scroll;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        start(b);
    }

    @Override protected void onNewIntent(android.content.Intent i) {
        super.onNewIntent(i);
        keep();
        setIntent(i);
        start(null);
    }

    private void start(Bundle b) {
        book = getIntent().getStringExtra("book");
        int asked = b != null ? -1 : getIntent().getIntExtra("chapter", -1), at = Books.chapter(this, book);
        chapter = asked >= 0 ? asked : Math.max(0, at);
        place = asked >= 0 && asked != at ? 0 : Books.place(this, book);
        chapter = Math.min(chapter, Books.chapters(this, book).length() - 1);
        render();
    }

    // --- Yer ---

    @Override void keep() {
        if (scroll == null) return;
        int range = scroll.getChildAt(0).getHeight() - scroll.getHeight();
        if (scroll.getHeight() > 0) place = range > 0 ? Math.min(1, scroll.getScrollY() / (float) range) : 0;
        Books.remember(this, book, chapter, place);
    }

    private void go(int to) {
        chapter = to;
        place = 0;
        Books.remember(this, book, chapter, 0);
        render();
    }

    // --- Gorunum ---

    private float size() { return prefs().getFloat("readerSize", 19); }

    private void resize(float by) {
        keep();
        prefs().edit().putFloat("readerSize", Math.max(15, Math.min(32, size() + by))).apply();
        render();
    }

    private void render() {
        JSONObject info = Books.info(this, book);
        JSONArray all = Books.chapters(this, book);
        JSONObject ch = all.optJSONObject(chapter);
        String title = info.optString("title"), part = ch.optString("t");
        boolean verse = info.optBoolean("verse");

        LinearLayout root = Look.column(this);
        root.setBackgroundColor(PAPER);
        LinearLayout bar = bar(top);
        bar.addView(tool("A−", "Yazıyı küçült", v -> resize(-2)));
        bar.addView(tool("A+", "Yazıyı büyüt", v -> resize(2)));
        bar.addView(noteTool(title + ", " + part));
        root.addView(bar);

        scroll = new ScrollView(this);
        LinearLayout col = Look.column(this);
        col.setPadding(dp(24), dp(24), dp(24), bottom + dp(32));
        col.addView(Look.text(this, title, 15, 0xFF50625D, false));
        col.addView(Look.text(this, part, 25, GREEN, true), Look.wide(this, 2));
        JSONArray ps = ch.optJSONArray("p");
        for (int i = 0; i < ps.length(); i++) {
            TextView t = Look.text(this, ps.optString(i), size(), INK, false);
            t.setLineSpacing(0, verse ? 1.35f : 1.45f);
            t.setTextIsSelectable(false);
            col.addView(t, Look.wide(this, i == 0 ? 20 : verse ? 18 : 12));
        }
        LinearLayout foot = new LinearLayout(this);
        if (chapter > 0) {
            TextView back = Look.button(this, "Önceki", 0xFFE6F1ED, GREEN);
            back.setOnClickListener(v -> go(chapter - 1));
            foot.addView(back, Look.lp(0, LayoutParams.WRAP_CONTENT, 1));
        }
        if (chapter < all.length() - 1) {
            TextView next = Look.button(this, "Sonraki bölüm", GREEN, PAPER);
            next.setOnClickListener(v -> go(chapter + 1));
            LinearLayout.LayoutParams p = Look.lp(0, LayoutParams.WRAP_CONTENT, 1.6f);
            if (chapter > 0) p.leftMargin = dp(12);
            foot.addView(next, p);
        }
        col.addView(foot, Look.wide(this, 36));
        scroll.addView(col);
        root.addView(scroll, Look.lp(LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(root);
        showTime();
        final float to = place;
        scroll.getViewTreeObserver().addOnGlobalLayoutListener(new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
            @Override public void onGlobalLayout() {
                scroll.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                scroll.scrollTo(0, Math.round(to * Math.max(0, col.getHeight() - scroll.getHeight())));
            }
        });
        Look.edgeToEdge(this, root, true, (t, b) -> { if (t != top || b != bottom) { top = t; bottom = b; root.post(this::render); } });
    }
}
