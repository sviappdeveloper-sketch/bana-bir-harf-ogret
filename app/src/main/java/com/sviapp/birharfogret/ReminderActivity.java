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
    private int slot, type, set, word, top, bottom;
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
        slot = getIntent().getIntExtra("slot", 0);
        type = Slots.type(slot);
        set = Slots.set(slot);
        render();
        Look.edgeToEdge(this, root, false, (t, bo) -> { if (t != top || bo != bottom) { top = t; bottom = bo; render(); } });
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        show(i.getIntExtra("slot", 0));
    }

    private void show(int next) {
        boolean same = slot == next;
        slot = next;
        if (Slots.type(next) == type && Slots.set(next) == set && (same && type != Slots.ASK || Slots.info(type))) return;
        type = Slots.type(next);
        set = Slots.set(next);
        word = 0;
        readyAt = SystemClock.elapsedRealtime() + OPEN_GUARD;
        render();
    }

    /** Ekran acildi: ustunu orten bildirim seridini sessiz bildirime cevir. */
    @Override protected void onResume() {
        super.onResume();
        int u = Slots.unread(this);
        if (u < 0) { finishAndRemoveTask(); return; } // uygulama icinden okunmus
        if (u != slot || type == Slots.ASK) show(u);
        readyAt = SystemClock.elapsedRealtime() + OPEN_GUARD;
        root.postDelayed(() -> { if (Slots.unread(this) >= 0) Notifier.post(this, Slots.unread(this), true); }, 300);
    }

    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); b.putInt("word", word); }

    /** Geri tusu bilgiyi kapatmaz; kelimelerde bir oncekine doner. */
    @SuppressWarnings("deprecation") @Override public void onBackPressed() {
        if (cards() && word > 0) { word--; render(); }
    }

    /** Bes karttan olusan kelime ekranlari. */
    private boolean cards() { return type == Slots.WORDS || type == Slots.RARE; }

    private void tap() {
        long now = SystemClock.elapsedRealtime();
        if (now < readyAt) return; // ekran yeni acildi, yanlislikla dokunmus olabilir
        readyAt = now + TAP_GUARD;
        if (!Slots.info(type)) return; // soruda yalnizca cevaplar calisir
        if (cards() && word < 4) { word++; render(); return; }
        Tracker.markPart(this, type, set);
        close();
    }

    private void answer(Runnable save) {
        if (SystemClock.elapsedRealtime() < readyAt) return;
        save.run();
        close();
    }

    /** Bekleyen baska bir ekran varsa ona gecer, yoksa kapanir. */
    private void close() {
        Slots.clear(this, slot);
        int next = Slots.unread(this);
        if (next >= 0) { show(next); Notifier.post(this, next, true); } else finishAndRemoveTask();
    }

    private View askView() {
        if (type == Slots.HABIT) {
            int i = slot - Slots.FIRST_HABIT;
            return question(Habits.name(this, i), ElifView.GREEN, ElifView.GOLD, "Yaptım", "Yapmadım",
                    () -> Habits.mark(this, i, true), () -> Habits.mark(this, i, false));
        }
        if (type == Slots.BOOK) return question("Bugün 10 dakika kitap oku", ElifView.GREEN, ElifView.GOLD,
                new String[]{"Buradan oku", "Kendi kitabımı okudum", "Bugün değil"},
                new Runnable[]{this::readHere, () -> Tracker.markRead(this, Slots.BOOK), () -> { }});
        int asked = Math.max(0, Tracker.toAsk(this)), look = Look.of(asked);
        return question(Notifier.question(this, asked), Look.BG[look], Look.FG[look], "Okudum", "Henüz değil",
                () -> Tracker.markRead(this, asked), () -> { });
    }

    /** Kitabi acar; kilitliyse once kilidin acilmasini ister. */
    private void readHere() {
        Intent i = Books.open(this);
        android.app.KeyguardManager k = getSystemService(android.app.KeyguardManager.class);
        if (k.isKeyguardLocked()) k.requestDismissKeyguard(this, null);
        startActivity(i);
    }

    private View question(String text, int bg, int fg, String yes, String no, Runnable onYes, Runnable onNo) {
        return question(text, bg, fg, new String[]{yes, no}, new Runnable[]{onYes, onNo});
    }

    /** Ustte soru, altta secenekler. Ilk secenek zit renkte one cikar. */
    private View question(String text, int bg, int fg, String[] names, Runnable[] acts) {
        int fill = LayoutParams.MATCH_PARENT, width = getResources().getDisplayMetrics().widthPixels - Look.dp(this, 48);
        root.setBackgroundColor(bg);
        LinearLayout col = Look.column(this);
        TextView q = half(text == null ? "" : text, bg, fg);
        q.setMaxLines(5);
        Look.autoSize(q, 20, 56, width);
        q.setPadding(q.getPaddingLeft(), top, q.getPaddingRight(), 0);
        col.addView(q, Look.lp(fill, 0, names.length));
        for (int i = 0; i < names.length; i++) {
            final Runnable act = acts[i];
            boolean last = i == names.length - 1;
            TextView t = half(names[i], i == 0 ? fg : bg, i == 0 ? bg : fg);
            t.setMaxLines(2);
            Look.autoSize(t, 18, names.length > 2 ? 32 : 40, width);
            t.setPadding(t.getPaddingLeft(), 0, t.getPaddingRight(), last ? bottom : 0);
            t.setFocusable(true);
            t.setOnClickListener(v -> answer(act));
            if (i > 1) {
                View line = new View(this);
                line.setBackgroundColor((fg & 0xFFFFFF) | 0x40000000);
                col.addView(line, Look.lp(fill, Look.dp(this, 1), 0));
            }
            col.addView(t, Look.lp(fill, 0, 1));
        }
        return col;
    }

    private void render() {
        root.removeAllViews();
        root.addView(!Slots.info(type) ? askView() : cards() ? wordView() : textView());
    }

    private View wordView() {
        JSONObject w = Content.today(this, set).optJSONArray(type == Slots.RARE ? "rare" : "words").optJSONObject(word);
        int[] pair = Look.PAIRS[type == Slots.RARE ? (word + 2) % 5 : word];
        int a = pair[0], b = pair[1];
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
        if (oku.length() > 0) up.addView(oku, Look.lp(fill, wrap, 0));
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
        t.setMaxLines(s.contains(" ") ? 4 : 1);
        t.setLineSpacing(0, 1);
        t.setPadding(Look.dp(this, 24), 0, Look.dp(this, 24), 0);
        Look.autoSize(t, 20, 96, getResources().getDisplayMetrics().widthPixels - Look.dp(this, 48));
        return t;
    }

    private View textView() {
        JSONObject o = Content.today(this, set).optJSONObject(new String[]{"ayet", "", "hadis", "soz", "tavsiye"}[type]);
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
