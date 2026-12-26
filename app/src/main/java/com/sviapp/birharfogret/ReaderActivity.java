package com.sviapp.birharfogret;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup.LayoutParams;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.time.LocalDate;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** Kitap sayfasi. Gunun 10 dakikasi dolana kadar ustte geri sayar, dolunca "Kitap" okundu sayilir. */
public class ReaderActivity extends Activity {
    static final int GOAL = 10 * 60;
    private static final int GREEN = ElifView.GREEN, GOLD = ElifView.GOLD, INK = 0xFF17211E, PAPER = 0xFFFFFFFF;
    private final Handler clock = new Handler(Looper.getMainLooper());
    private String book;
    private int chapter, top, bottom;
    private float place;
    private long ticked;
    private ScrollView scroll;
    private TextView timer;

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

    @Override protected void onResume() {
        super.onResume();
        App.reading = true;
        ticked = SystemClock.elapsedRealtime();
        clock.post(tick);
    }

    @Override protected void onPause() {
        super.onPause();
        App.reading = false;
        clock.removeCallbacks(tick);
        keep();
    }

    // --- Geri sayim ---

    private SharedPreferences prefs() { return Slots.prefs(this); }

    private int spent() { return prefs().getLong("readDay", -1) == LocalDate.now().toEpochDay() ? prefs().getInt("readSec", 0) : 0; }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            long now = SystemClock.elapsedRealtime();
            int sec = (int) ((now - ticked) / 1000);
            if (sec > 0 && !Tracker.isRead(ReaderActivity.this, Slots.BOOK)) {
                ticked += sec * 1000L;
                int total = spent() + sec;
                prefs().edit().putLong("readDay", LocalDate.now().toEpochDay()).putInt("readSec", total).apply();
                if (total >= GOAL) finishGoal();
            }
            showTime();
            clock.postDelayed(this, 1000);
        }
    };

    private void finishGoal() {
        Tracker.markRead(this, Slots.BOOK);
        Slots.clear(this, Slots.BOOK_SLOT);
        android.widget.Toast.makeText(this, "10 dakika doldu. Bugün okudun, istersen devam et.", android.widget.Toast.LENGTH_LONG).show();
    }

    private void showTime() {
        boolean done = Tracker.isRead(this, Slots.BOOK);
        int left = Math.max(0, GOAL - spent());
        timer.setText(done ? "✓ Okundu" : String.format(Locale.ROOT, "%02d:%02d", left / 60, left % 60));
        if (done) getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    // --- Yer ---

    private void keep() {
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

    private int dp(float v) { return Look.dp(this, v); }

    private float size() { return prefs().getFloat("readerSize", 19); }

    private void resize(float by) {
        keep();
        prefs().edit().putFloat("readerSize", Math.max(15, Math.min(32, size() + by))).apply();
        render();
    }

    private TextView tool(String s, String says, View.OnClickListener l) {
        TextView t = Look.text(this, s, 17, PAPER, true);
        t.setGravity(Gravity.CENTER);
        t.setMinWidth(dp(48));
        t.setMinHeight(dp(48));
        t.setContentDescription(says);
        t.setFocusable(true);
        t.setOnClickListener(l);
        return t;
    }

    private void render() {
        JSONObject info = Books.info(this, book);
        JSONArray all = Books.chapters(this, book);
        JSONObject ch = all.optJSONObject(chapter);
        String title = info.optString("title"), part = ch.optString("t");
        boolean verse = info.optBoolean("verse");

        LinearLayout root = Look.column(this);
        root.setBackgroundColor(PAPER);
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(GREEN);
        bar.setPadding(dp(8), top + dp(4), dp(8), dp(4));
        bar.addView(tool("‹", "Kapat", v -> finish()));
        timer = Look.text(this, "", 18, GOLD, true);
        timer.setFontFeatureSettings("tnum");
        timer.setGravity(Gravity.CENTER_VERTICAL);
        bar.addView(timer, Look.lp(0, LayoutParams.WRAP_CONTENT, 1));
        bar.addView(tool("A−", "Yazıyı küçült", v -> resize(-2)));
        bar.addView(tool("A+", "Yazıyı büyüt", v -> resize(2)));
        bar.addView(tool("Not", "Not al", v -> Notes.edit(this, null, title + ", " + part,
                () -> android.widget.Toast.makeText(this, "Notlara eklendi", android.widget.Toast.LENGTH_SHORT).show())));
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
