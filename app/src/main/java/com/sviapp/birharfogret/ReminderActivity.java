package com.sviapp.birharfogret;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup.LayoutParams;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONObject;

/** Ekrani kaplayan bilgi. Dokununca siradaki kelimeye gecer, sonuncuda kapanir. */
public class ReminderActivity extends Activity {
    private static final long OPEN_GUARD = 1000, TAP_GUARD = 250;
    private int type, word, top, bottom;
    private long readyAt;
    private FrameLayout root;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true); }
        else getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        root = new FrameLayout(this);
        root.setOnClickListener(v -> tap());
        setContentView(root);
        if (b != null) word = b.getInt("word");
        type = getIntent().getIntExtra("slot", 0) / 2;
        render();
        Look.edgeToEdge(this, root, false, (t, bo) -> { if (t != top || bo != bottom) { top = t; bottom = bo; render(); } });
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        int t = i.getIntExtra("slot", 0) / 2;
        if (t != type) { type = t; word = 0; readyAt = SystemClock.elapsedRealtime() + OPEN_GUARD; render(); }
    }

    /** Ekran acildi: ustunu orten bildirim seridini sessiz bildirime cevir. */
    @Override protected void onResume() {
        super.onResume();
        readyAt = SystemClock.elapsedRealtime() + OPEN_GUARD;
        root.postDelayed(() -> { if (Slots.unread(this) >= 0) Notifier.post(this, Slots.unread(this), true); }, 300);
    }

    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); b.putInt("word", word); }

    /** Geri tusu bilgiyi kapatmaz; kelimelerde bir oncekine doner. */
    @SuppressWarnings("deprecation") @Override public void onBackPressed() {
        if (type == Slots.WORDS && word > 0) { word--; render(); }
    }

    private void tap() {
        long now = SystemClock.elapsedRealtime();
        if (now < readyAt) return; // ekran yeni acildi, yanlislikla dokunmus olabilir
        readyAt = now + TAP_GUARD;
        if (type == Slots.WORDS && word < 4) { word++; render(); return; }
        Slots.markRead(this);
        finishAndRemoveTask();
    }

    private void render() {
        root.removeAllViews();
        root.addView(type == Slots.WORDS ? wordView() : textView());
    }

    private View wordView() {
        JSONObject w = Content.today(this).optJSONArray("words").optJSONObject(word);
        int a = Look.PAIRS[word][0], b = Look.PAIRS[word][1];
        LinearLayout col = Look.column(this);
        root.setBackgroundColor(a);
        int side = Look.dp(this, 24), wrap = LayoutParams.WRAP_CONTENT, fill = LayoutParams.MATCH_PARENT;
        LinearLayout up = Look.column(this);
        up.setBackgroundColor(a);
        up.setGravity(Gravity.CENTER);
        up.setPadding(side, top, side, 0);
        TextView en = Look.text(this, w.optString("en"), 72, b, true);
        en.setTextSize(Look.fit(en, 20, 96, getResources().getDisplayMetrics().widthPixels - 2 * side));
        en.setGravity(Gravity.CENTER);
        en.setMaxLines(1);
        en.setLineSpacing(0, 1);
        up.addView(en, Look.lp(fill, wrap, 0));
        TextView oku = Look.text(this, w.optString("oku"), 28, b, false);
        oku.setGravity(Gravity.CENTER);
        up.addView(oku, Look.lp(fill, wrap, 0));
        TextView down = half(w.optString("tr"), b, a);
        down.setPadding(side, 0, side, bottom);
        col.addView(up, Look.lp(fill, 0, 1));
        col.addView(down, Look.lp(LayoutParams.MATCH_PARENT, 0, 1));
        return col;
    }

    private TextView half(String s, int bg, int fg) {
        TextView t = Look.text(this, s, 72, fg, true);
        t.setBackgroundColor(bg);
        t.setGravity(Gravity.CENTER);
        t.setMaxLines(s.contains(" ") ? 2 : 1);
        t.setLineSpacing(0, 1);
        t.setPadding(Look.dp(this, 24), 0, Look.dp(this, 24), 0);
        Look.autoSize(t, 20, 96, getResources().getDisplayMetrics().widthPixels - Look.dp(this, 48));
        return t;
    }

    private View textView() {
        JSONObject o = Content.today(this).optJSONObject(new String[]{"ayet", "", "hadis", "soz", "tavsiye"}[type]);
        int fg = Look.FG[type], side = Look.dp(this, 28);
        root.setBackgroundColor(Look.BG[type]);
        LinearLayout col = Look.column(this);
        col.setPadding(side, top + Look.dp(this, 24), side, bottom + Look.dp(this, 24));
        TextView t = Look.text(this, o.optString("text"), 34, fg, true);
        t.setGravity(Gravity.CENTER_VERTICAL);
        Look.autoSize(t, 14, 46, getResources().getDisplayMetrics().widthPixels - 2 * side);
        col.addView(t, Look.lp(LayoutParams.MATCH_PARENT, 0, 1));
        String ref = o.optString("ref");
        if (!ref.isEmpty()) col.addView(Look.text(this, ref, 17, fg, false), Look.wide(this, 16));
        return col;
    }
}
