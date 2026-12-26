package com.sviapp.birharfogret;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup.LayoutParams;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;

/** Ekrani kaplayan bilgi. "Okudum" ya da "Detay" secilmeden kapanmaz. */
public class ReminderActivity extends Activity {
    private int type, word, top, bottom;
    private FrameLayout root;
    private GestureDetector swipe;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true); }
        else getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        root = new FrameLayout(this);
        setContentView(root);
        swipe = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onFling(MotionEvent a, MotionEvent e, float vx, float vy) {
                if (type != Slots.WORDS || Math.abs(vx) < Math.abs(vy) || Math.abs(vx) < 400) return false;
                go(vx < 0 ? 1 : -1);
                return true;
            }
        });
        if (b != null) word = b.getInt("word");
        type = getIntent().getIntExtra("slot", 0) / 2;
        render(0);
        Look.edgeToEdge(this, root, false, (t, bo) -> { if (t != top || bo != bottom) { top = t; bottom = bo; render(0); } });
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        int t = i.getIntExtra("slot", 0) / 2;
        if (t != type) { type = t; word = 0; render(0); }
    }

    /** Ekran acildi: ustunu orten bildirim seridini sessiz bildirime cevir. */
    @Override protected void onResume() {
        super.onResume();
        root.postDelayed(() -> { if (Slots.unread(this) >= 0) Notifier.post(this, Slots.unread(this), true); }, 300);
    }

    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); b.putInt("word", word); }

    @Override public boolean dispatchTouchEvent(MotionEvent e) { return swipe.onTouchEvent(e) || super.dispatchTouchEvent(e); }

    /** Geri tusu bilgiyi kapatmaz. */
    @SuppressWarnings("deprecation") @Override public void onBackPressed() { if (type == Slots.WORDS && word > 0) go(-1); }

    private void go(int step) {
        int n = word + step;
        if (n < 0 || n > 4) return;
        word = n;
        render(step);
    }

    private void render(int step) {
        View v = type == Slots.WORDS ? wordView() : textView();
        root.removeAllViews();
        root.addView(v);
        if (step != 0) {
            v.setTranslationX(step * getResources().getDisplayMetrics().widthPixels * .35f);
            v.setAlpha(.2f);
            v.animate().translationX(0).alpha(1).setDuration(200).start();
        }
    }

    private View wordView() {
        JSONArray words = Content.today(this).optJSONArray("words");
        JSONObject w = words.optJSONObject(word);
        int a = Look.PAIRS[word][0], b = Look.PAIRS[word][1];
        LinearLayout col = Look.column(this);
        root.setBackgroundColor(a);
        int m = LayoutParams.MATCH_PARENT, side = Look.dp(this, 24);

        LinearLayout up = Look.column(this);
        up.setBackgroundColor(a);
        up.setPadding(side, top + Look.dp(this, 16), side, Look.dp(this, 20));
        up.addView(Look.text(this, (word + 1) + " / 5", 16, b, true));
        up.addView(half(w.optString("en"), b), Look.lp(m, 0, 1));
        TextView say = Look.text(this, "okunuşu: " + w.optString("oku"), 20, b, false);
        say.setGravity(Gravity.CENTER);
        up.addView(say, Look.wide(this, 0));

        LinearLayout down = Look.column(this);
        down.setBackgroundColor(b);
        down.setPadding(side, Look.dp(this, 20), side, bottom + Look.dp(this, 16));
        down.addView(half(w.optString("tr"), a), Look.lp(m, 0, 1));
        down.addView(buttons(a, b, word < 4), Look.wide(this, 12));

        col.addView(up, Look.lp(m, 0, 1));
        col.addView(down, Look.lp(m, 0, 1));
        return col;
    }

    private TextView half(String s, int color) {
        TextView t = Look.text(this, s, 72, color, true);
        t.setGravity(Gravity.CENTER);
        t.setMaxLines(s.contains(" ") ? 2 : 1);
        t.setLineSpacing(0, 1);
        Look.autoSize(t, 28, 88);
        return t;
    }

    private View textView() {
        JSONObject day = Content.today(this);
        String key = new String[]{"ayet", "", "hadis", "soz", "tavsiye"}[type];
        JSONObject o = day.optJSONObject(key);
        int bg = Look.BG[type], fg = Look.FG[type], m = LayoutParams.MATCH_PARENT, side = Look.dp(this, 24);
        root.setBackgroundColor(bg);
        LinearLayout col = Look.column(this);
        col.setPadding(side, top + Look.dp(this, 16), side, bottom + Look.dp(this, 16));
        col.addView(Look.text(this, Notifier.title(type), 18, fg, true));
        String ar = o.optString("arabic");
        if (!ar.isEmpty()) {
            TextView t = Look.arabicText(this, ar, 34, fg);
            t.setGravity(Gravity.CENTER);
            Look.autoSize(t, 16, 40);
            col.addView(t, Look.lp(m, 0, .75f));
        }
        TextView t = Look.text(this, o.optString("text"), 34, fg, true);
        t.setGravity(ar.isEmpty() ? Gravity.CENTER_VERTICAL : Gravity.CENTER);
        Look.autoSize(t, 16, 44);
        col.addView(t, Look.lp(m, 0, 1));
        String ref = o.optString("ref");
        if (!ref.isEmpty()) {
            TextView r = Look.text(this, ref, 18, fg, false);
            if (!ar.isEmpty()) r.setGravity(Gravity.CENTER);
            col.addView(r, Look.wide(this, 12));
        }
        col.addView(buttons(fg, bg, false), Look.wide(this, 24));
        return col;
    }

    private View buttons(int bg, int fg, boolean next) {
        LinearLayout row = new LinearLayout(this);
        TextView detail = Look.button(this, "Detay", 0, bg);
        detail.setOnClickListener(v -> openDetail());
        TextView ok = Look.button(this, next ? "Sonraki kelime" : "Okudum", bg, fg);
        ok.setOnClickListener(v -> { if (next) go(1); else done(); });
        row.addView(detail, Look.lp(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, 0));
        row.addView(ok, Look.lp(0, LayoutParams.WRAP_CONTENT, 1));
        return row;
    }

    private void done() {
        Slots.markRead(this);
        finishAndRemoveTask();
    }

    private void openDetail() {
        KeyguardManager k = getSystemService(KeyguardManager.class);
        if (k.isKeyguardLocked()) {
            k.requestDismissKeyguard(this, new KeyguardManager.KeyguardDismissCallback() {
                @Override public void onDismissSucceeded() { launchDetail(); }
            });
        } else launchDetail();
    }

    private void launchDetail() {
        startActivity(new Intent(this, MainActivity.class).putExtra("detail", type)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
        done();
    }
}
