package com.sviapp.birharfogret;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup.LayoutParams;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.time.LocalDate;
import java.util.Locale;

/** Kitap ve PDF sayfalarinin ortak yani: 10 dakikalik geri sayim ve ust cubuk. */
abstract class TimedActivity extends Activity {
    static final int GOAL = 10 * 60, GREEN = ElifView.GREEN, GOLD = ElifView.GOLD;
    private final Handler clock = new Handler(Looper.getMainLooper());
    private long ticked;
    private TextView timer;

    /** Kalinan yeri kaydeder. */
    abstract void keep();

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

    SharedPreferences prefs() { return Slots.prefs(this); }

    private int spent() { return prefs().getLong("readDay", -1) == LocalDate.now().toEpochDay() ? prefs().getInt("readSec", 0) : 0; }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            long now = SystemClock.elapsedRealtime();
            int sec = (int) ((now - ticked) / 1000);
            if (sec > 0 && !Tracker.isRead(TimedActivity.this, Slots.BOOK)) {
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

    void showTime() {
        boolean done = Tracker.isRead(this, Slots.BOOK);
        int left = Math.max(0, GOAL - spent());
        timer.setText(done ? "✓ Okundu" : String.format(Locale.ROOT, "%02d:%02d", left / 60, left % 60));
        if (done) getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    // --- Ust cubuk ---

    int dp(float v) { return Look.dp(this, v); }

    TextView tool(String s, String says, View.OnClickListener l) {
        TextView t = Look.text(this, s, 17, 0xFFFFFFFF, true);
        t.setGravity(Gravity.CENTER);
        t.setMinWidth(dp(48));
        t.setMinHeight(dp(48));
        t.setContentDescription(says);
        t.setFocusable(true);
        t.setOnClickListener(l);
        return t;
    }

    TextView noteTool(String about) {
        return tool("Not", "Not al", v -> Notes.edit(this, null, about,
                () -> android.widget.Toast.makeText(this, "Notlara eklendi", android.widget.Toast.LENGTH_SHORT).show()));
    }

    LinearLayout bar(int top) {
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(GREEN);
        bar.setPadding(dp(8), top + dp(4), dp(8), dp(4));
        bar.addView(tool("‹", "Kapat", v -> finish()));
        timer = Look.text(this, "", 18, GOLD, true);
        timer.setFontFeatureSettings("tnum");
        timer.setGravity(Gravity.CENTER_VERTICAL);
        bar.addView(timer, Look.lp(0, LayoutParams.WRAP_CONTENT, 1));
        return bar;
    }
}
