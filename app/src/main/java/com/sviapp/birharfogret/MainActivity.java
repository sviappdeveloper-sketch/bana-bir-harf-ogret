package com.sviapp.birharfogret;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.NotificationManager;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup.LayoutParams;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** Bugunun bes bilgisi, detaylari ve ayarlar. Gecmis ve gelecek gun yoktur. */
public class MainActivity extends Activity {
    private static final int HOME = -1, SETUP = -2, TRACK = -3, PERMS = -4, TIMES = -5, TEST = -6, HABITS = -7, NOTES = -9, BOOK = -10, AMOUNT = -11;
    static final int LIBRARY = -8;
    private static final int GREEN = ElifView.GREEN, GOLD = ElifView.GOLD, MIST = 0xFFC8E3DB;
    private static final int INK = 0xFF17211E, SOFT = 0xFF50625D, LINE = 0xFFDDE6E3, TINT = 0xFFE6F1ED, PAPER = 0xFFFFFFFF;
    private static final String[] SHORT = {"Ayet", "İngilizce kelimeler", "Hadis", "Söz", "Tavsiye", "Kur'an", "", "", "Nadir kelimeler", "Kitap"};
    /** Tur sirasiyla satir harfleri. */
    private static final String[] HARF = {"\u0622", "Aa", "\u062D", "S", "T", "\u0642", "", "", "Ğ"};
    /** Takipte gorunenler: bilgiler ve kitap okuma. */
    private static final int[] TRACKED = java.util.Arrays.copyOf(Tracker.ORDER, Tracker.ORDER.length + 1);
    static { TRACKED[TRACKED.length - 1] = Slots.BOOK; }
    /** Bolumleri gorunen kitap. */
    private String book;
    /** Duzenlenen aliskanligin sirasi; -1 ise liste gorunur. */
    private int editing = -1, editMinutes;
    private boolean opening;
    private float shownFill = -1;
    private int page = HOME, top, bottom;
    private long shownDay;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (b != null) { page = b.getInt("page", HOME); book = b.getString("book"); }
        else {
            page = getIntent().getIntExtra("detail", HOME);
            opening = page == HOME;
        }
        render();
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        if (i.hasExtra("detail")) { page = i.getIntExtra("detail", HOME); render(); }
    }

    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); b.putInt("page", page); b.putString("book", book); }

    @Override protected void onResume() {
        super.onResume();
        if (shownDay != LocalDate.now().toEpochDay()) { page = HOME; render(); }
        else if (page < 0 && editing < 0) render();
        App.reading = true;
        int u = Slots.unread(this);
        if (u >= 0 && Slots.info(Slots.type(u)) && !getIntent().hasExtra("detail")) startActivity(Notifier.screen(this, u));
        else if (page == HOME) offerMore();
        getIntent().removeExtra("detail");
    }

    @Override protected void onPause() { super.onPause(); App.reading = false; }

    @Override public void onRequestPermissionsResult(int r, String[] p, int[] g) {
        if (g.length > 0 && g[0] != 0 && !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))
            startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
        render();
    }

    @SuppressWarnings("deprecation") @Override public void onBackPressed() {
        if (page == HOME) super.onBackPressed(); else goBack();
    }

    /** Ayarlarin alt sayfalari Ayarlar'a, digerleri ana ekrana doner. */
    private int parent() { return page == PERMS || page == TIMES || page == TEST || page == AMOUNT ? SETUP : page == HABITS ? TRACK : page == BOOK ? LIBRARY : HOME; }

    /** Alt menudeki sayfalar. */
    private boolean tab() { return page == HOME || page == LIBRARY || page == NOTES || page == TRACK; }

    private void goBack() {
        if (editing >= 0) { open(HABITS); return; }
        open(parent());
    }

    private void open(int p) {
        page = p;
        editing = -1;
        render();
    }

    private int dp(float v) { return Look.dp(this, v); }

    private void render() {
        shownDay = LocalDate.now().toEpochDay();
        if (page >= 0 && Slots.info(page) && !Tracker.isRead(this, page)) Tracker.markRead(this, page); // detayi acan okumustur
        View v = underBar(page == HOME ? home() : page == SETUP ? setup() : page == PERMS ? perms() : page == TIMES ? times() : page == TEST ? test() : page == HABITS ? habits() : page == TRACK ? track() : page == LIBRARY ? library() : page == BOOK ? chapters() : page == NOTES ? notes() : page == AMOUNT ? amount() : page == Slots.QURAN ? quran() : detail(page));
        OpeningView cover = findViewById(android.R.id.custom);
        if (cover != null) ((android.view.ViewGroup) cover.getParent()).removeView(cover);
        setContentView(v);
        if (cover == null && opening) { cover = new OpeningView(this); cover.setId(android.R.id.custom); }
        opening = false;
        if (cover != null) ((android.widget.FrameLayout) v).addView(cover);
        Look.edgeToEdge(this, v, true, (t, b) -> { if (t != top || b != bottom) { top = t; bottom = b; v.post(this::render); } });
    }

    /** Kayan icerik saatin altindan gecmesin diye durum cubugunun arkasina renk koyar. */
    private View underBar(View content) {
        android.widget.FrameLayout f = new android.widget.FrameLayout(this);
        if (tab()) {
            LinearLayout all = Look.column(this);
            all.addView(content, Look.lp(LayoutParams.MATCH_PARENT, 0, 1));
            line(all, 0);
            all.addView(tabs());
            f.addView(all);
        } else f.addView(content);
        View strip = new View(this);
        strip.setBackgroundColor(GREEN);
        f.addView(strip, new android.widget.FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, top));
        return f;
    }

    private static final int TAB_HEIGHT = 64;

    private View tabs() {
        LinearLayout bar = new LinearLayout(this);
        bar.setBackgroundColor(PAPER);
        bar.setPadding(dp(8), 0, dp(8), bottom);
        int[] to = {HOME, LIBRARY, NOTES, TRACK}, icon = {R.drawable.ic_b, R.drawable.ic_books, R.drawable.ic_notes, R.drawable.ic_track};
        String[] name = {"Bugün", "Kitaplık", "Notlar", "Takip"};
        for (int i = 0; i < to.length; i++) {
            final int target = to[i];
            boolean on = page == target;
            LinearLayout one = Look.column(this);
            one.setGravity(Gravity.CENTER);
            android.widget.ImageView im = new android.widget.ImageView(this);
            im.setImageResource(icon[i]);
            im.setScaleType(android.widget.ImageView.ScaleType.CENTER_INSIDE);
            im.setPadding(0, dp(4), 0, dp(4));
            im.setColorFilter(on ? GREEN : SOFT);
            if (on) {
                android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
                g.setColor(GOLD);
                g.setCornerRadius(dp(16));
                im.setBackground(g);
            }
            one.addView(im, Look.lp(dp(56), dp(30), 0));
            TextView t = Look.text(this, name[i], 13, on ? GREEN : SOFT, true);
            t.setLineSpacing(0, 1);
            t.setMaxLines(1);
            t.setPadding(0, dp(3), 0, 0);
            t.setGravity(Gravity.CENTER);
            one.addView(t);
            one.setSelected(on);
            pressable(one, v -> { if (page != target) open(target); });
            bar.addView(one, Look.lp(0, dp(TAB_HEIGHT), 1));
        }
        return bar;
    }

    // --- Ana ekran: sade liste ---

    /** Yuvarlak ust kenarli beyaz yuzey; yesil basligin altini doldurur. */
    private LinearLayout sheet(ScrollView sc, View head) {
        sc.setBackgroundColor(GREEN);
        sc.setFillViewport(true);
        LinearLayout all = Look.column(this);
        all.addView(head);
        LinearLayout body = Look.column(this);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        float r = dp(28);
        g.setColor(PAPER);
        g.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        body.setBackground(g);
        body.setPadding(dp(24), dp(20), dp(24), (tab() ? 0 : bottom) + dp(32));
        all.addView(body, Look.lp(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, 1));
        sc.addView(all);
        return body;
    }

    /** Ic sayfa: yesil baslikta geri, ad ve sayfanin harfi. */
    private LinearLayout page(ScrollView sc, String title, String sub, String harf) {
        android.widget.FrameLayout head = new android.widget.FrameLayout(this);
        if (harf != null) {
            TextView big = Look.text(this, harf, harf.length() > 1 ? 62 : 100, ElifView.DIM, true);
            big.setPadding(0, 0, 0, dp(20)); // Arapca harflerin alt ucu satirin disina tasar
            big.setLineSpacing(0, 1);
            big.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            android.widget.FrameLayout.LayoutParams p = new android.widget.FrameLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.END | Gravity.CENTER_VERTICAL);
            p.rightMargin = dp(20);
            p.topMargin = top / 2;
            head.addView(big, p);
        }
        LinearLayout t = Look.column(this);
        t.setPadding(dp(24), top + dp(8), dp(24), dp(28));
        if (tab()) t.setPadding(dp(24), top + dp(24), dp(24), dp(24));
        else t.addView(back());
        LinearLayout.LayoutParams tl = Look.wide(this, tab() ? 0 : 8);
        if (harf != null) tl.rightMargin = dp(88); // baslik buyuk harfe degmesin
        t.addView(Look.text(this, title, 28, PAPER, true), tl);
        if (sub != null) t.addView(Look.text(this, sub, 16, MIST, false), Look.wide(this, 4));
        head.addView(t);
        return sheet(sc, head);
    }

    private void line(LinearLayout to, int topDp) {
        View v = new View(this);
        v.setBackgroundColor(LINE);
        LinearLayout.LayoutParams p = Look.lp(LayoutParams.MATCH_PARENT, Math.max(1, dp(1)), 0);
        p.topMargin = dp(topDp);
        to.addView(v, p);
    }

    private void pressable(View v, View.OnClickListener l) {
        android.util.TypedValue t = new android.util.TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground, t, true);
        v.setBackgroundResource(t.resourceId);
        v.setFocusable(true);
        v.setOnClickListener(l);
    }

    /**
     * Ana ekran tek ekrana sigar ve kaymaz: satirlar sabit, ustteki Elif kalan yere gore boyutlanir.
     * Yalnizca cok buyuk yazi boyutunda ya da cok kisa ekranda sigmazsa kaydirma devreye girer.
     */
    private View home() {
        int w = LayoutParams.WRAP_CONTENT, count = Tracker.countToday(this);
        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        float scale = Math.max(1, dm.scaledDensity / dm.density);
        int screen = Math.max(getWindow().getDecorView().getHeight(), 0);
        if (screen == 0) screen = Build.VERSION.SDK_INT >= 30 ? getWindowManager().getCurrentWindowMetrics().getBounds().height() : dm.heightPixels;
        boolean warn = missing() > 0;
        int rows = Tracker.ORDER.length, n = Tracker.goal(this), level = Slots.level(this), fixed = top + bottom + dp(8 + 48 + 8) + dp(8 + 6 + TAB_HEIGHT + 2) + (warn ? dp(56) : 0);
        int row = Math.round(dp(60) * scale), least = Math.round(dp(50) * scale), hero = screen - fixed - rows * row;
        if (hero < dp(170)) { row = Math.max(least, (screen - fixed - dp(170)) / rows); hero = screen - fixed - rows * row; }
        boolean slim = hero < dp(130); // kisa ekran: ad ile ozet yan yana
        if (slim) { row = Math.round(dp(44) * scale); hero = screen - fixed - rows * row; }
        hero = Math.max(dp(110), hero);
        if (hero > dp(270)) { row = Math.min(dp(74), row + (hero - dp(270)) / rows); hero = screen - fixed - rows * row; }

        ScrollView sc = new ScrollView(this);
        sc.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sc.setVerticalScrollBarEnabled(false);
        LinearLayout head = Look.column(this);
        head.setPadding(dp(24), top + dp(8), dp(12), dp(8));

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.addView(Look.text(this, "Bana Bir Harf Öğret", 18, PAPER, true), Look.lp(0, w, 1));
        android.widget.ImageView gear = new android.widget.ImageView(this);
        gear.setImageResource(R.drawable.ic_settings);
        gear.setScaleType(android.widget.ImageView.ScaleType.CENTER);
        gear.setContentDescription("Ayarlar");
        pressable(gear, v -> open(SETUP));
        bar.addView(gear, Look.lp(dp(48), dp(48), 0));
        head.addView(bar, Look.lp(LayoutParams.MATCH_PARENT, dp(48), 0));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        ElifView elif = new ElifView(this);
        elif.setContentDescription("Elif, " + n + " bilgiden " + count + " tanesi kadar dolu");
        elif.show(shownFill, count / (float) n);
        shownFill = count / (float) n;
        top.addView(elif, Look.lp(Math.round(hero * .37f), LayoutParams.MATCH_PARENT, 0));
        LinearLayout says = Look.column(this);
        boolean tight = hero < dp(190);
        says.addView(Look.text(this, LocalDate.now().format(DateTimeFormatter.ofPattern("d MMMM EEEE", new Locale("tr"))), 15, MIST, false));
        says.addView(Look.text(this, count == 0 ? "Bugün henüz okumadın" : count == n ? "Bugün hepsini okudun" : "Bugün " + count + " bilgi okudun", tight ? 23 : 28, PAPER, true), Look.wide(this, tight ? 2 : 8));
        says.addView(Look.text(this, count == n ? level < 3 ? "Elif tamamlandı. Daha fazlası için dokun." : "Elif tamamlandı. Yarın yeniden başlayacak."
                : count == 0 ? n + " bilgi okuyunca Elif tamamlanacak." : (n - count) + " bilgi daha okuyunca Elif tamamlanacak.", tight ? 15 : 17, GOLD, false), Look.wide(this, tight ? 4 : 10));
        if (count == n && level < 3) pressable(says, v -> open(AMOUNT));
        LinearLayout.LayoutParams sp = Look.lp(0, w, 1);
        sp.leftMargin = dp(20);
        sp.rightMargin = dp(12);
        top.addView(says, sp);
        head.addView(top, Look.lp(LayoutParams.MATCH_PARENT, hero, 0));

        LinearLayout col = sheet(sc, head);
        col.setPadding(dp(24), dp(8), dp(24), dp(6));
        if (warn) {
            TextView t = Look.button(this, "Hatırlatmalar için " + missing() + " izin eksik, aç", GOLD, GREEN);
            t.setTextSize(16);
            t.setMinHeight(0);
            t.setPadding(dp(12), 0, dp(12), 0);
            t.setOnClickListener(v -> open(PERMS));
            LinearLayout.LayoutParams wp = Look.lp(LayoutParams.MATCH_PARENT, dp(48), 0);
            wp.bottomMargin = dp(8);
            col.addView(t, wp);
        }
        for (int type : Tracker.ORDER) {
            LinearLayout line = new LinearLayout(this);
            line.setGravity(Gravity.CENTER_VERTICAL);
            TextView harf = Look.text(this, HARF[type], 27, GREEN, true);
            harf.setGravity(Gravity.CENTER);
            harf.setLineSpacing(0, 1);
            harf.setPadding(0, dp(2), 0, dp(8));
            harf.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            line.addView(harf, Look.lp(dp(44), w, 0));
            LinearLayout txt = slim ? new LinearLayout(this) : Look.column(this);
            TextView name = Look.text(this, SHORT[type], 17, GREEN, true), sum = Look.text(this, Notifier.summary(this, type, Tracker.next(this, type)), 15, SOFT, false);
            name.setLineSpacing(0, 1);
            sum.setLineSpacing(0, 1);
            sum.setSingleLine(true);
            sum.setEllipsize(android.text.TextUtils.TruncateAt.END);
            txt.addView(name);
            if (slim) {
                sum.setPadding(dp(10), 0, 0, 0);
                txt.addView(sum, Look.lp(0, w, 1));
            } else txt.addView(sum, Look.wide(this, 2));
            LinearLayout.LayoutParams tp = Look.lp(0, w, 1);
            tp.leftMargin = dp(14);
            line.addView(txt, tp);
            boolean read = Tracker.isRead(this, type);
            LinearLayout.LayoutParams kp = Look.lp(read ? dp(28) : w, read ? dp(28) : w, 0);
            kp.leftMargin = dp(12);
            if (read) line.addView(tick("okundu"), kp);
            else if (level > 1) {
                TextView part = Look.text(this, Tracker.parts(this, type) + " / " + level, 15, SOFT, true);
                part.setContentDescription(level + " taneden " + Tracker.parts(this, type) + " okundu");
                line.addView(part, kp);
            }
            pressable(line, v -> open(type));
            col.addView(line, Look.lp(LayoutParams.MATCH_PARENT, row, 0));
        }
        return sc;
    }

    private TextView tick(String says) {
        TextView t = Look.text(this, "✓", 16, GREEN, true);
        t.setGravity(Gravity.CENTER);
        t.setLineSpacing(0, 1);
        t.setContentDescription(says);
        android.graphics.drawable.GradientDrawable o = new android.graphics.drawable.GradientDrawable();
        o.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        o.setColor(GOLD);
        t.setBackground(o);
        return t;
    }

    // --- Aliskanliklar ---

    private View habits() {
        ScrollView sc = new ScrollView(this);
        if (editing >= 0) return habitForm(sc);
        int n = Habits.count(this);
        LinearLayout col = page(sc, "Alışkanlıklar", n == 0 ? "En fazla 3 alışkanlık ekleyebilirsin" : "Bugün " + n + " alışkanlığın " + Habits.doneToday(this) + " tanesi yapıldı", null);
        boolean first = true;
        for (int i = 0; i < Habits.MAX; i++) {
            final int at = i;
            if (Habits.name(this, i) == null) continue;
            if (!first) line(col, 12);
            boolean done = Habits.done(this, i);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout txt = Look.column(this);
            txt.addView(Look.text(this, Habits.name(this, i), 19, GREEN, true));
            txt.addView(Look.text(this, "Her gün " + Slots.label(this, Slots.FIRST_HABIT + i), 15, SOFT, false));
            row.addView(txt, Look.lp(0, LayoutParams.WRAP_CONTENT, 1));
            TextView mark = Look.button(this, done ? "✓ Yaptım" : "Yaptım", done ? GOLD : TINT, GREEN);
            mark.setTextSize(16);
            mark.setMinHeight(dp(48));
            mark.setContentDescription(Habits.name(this, i) + (done ? ", yapıldı. Geri almak için dokun" : ", yaptım olarak işaretle"));
            mark.setOnClickListener(v -> {
                Habits.mark(this, at, !done);
                if (!done) Slots.clear(this, Slots.FIRST_HABIT + at);
                render();
            });
            row.addView(mark);
            col.addView(row, Look.wide(this, first ? 4 : 12));
            LinearLayout acts = new LinearLayout(this);
            TextView edit = Look.text(this, "Düzenle", 16, GREEN, true), del = Look.text(this, "Sil", 16, SOFT, true);
            for (TextView t : new TextView[]{edit, del}) {
                t.setGravity(Gravity.CENTER_VERTICAL);
                t.setMinHeight(dp(48));
                t.setMinWidth(dp(64));
                t.setPadding(0, 0, dp(24), 0);
                acts.addView(t);
            }
            pressable(edit, v -> { editing = at; editMinutes = Slots.minutes(this, Slots.FIRST_HABIT + at); render(); });
            pressable(del, v -> new android.app.AlertDialog.Builder(this)
                    .setMessage("“" + Habits.name(this, at) + "” silinsin mi? Takip kaydı da silinir.")
                    .setPositiveButton("Sil", (d, x) -> { Habits.delete(this, at); render(); })
                    .setNegativeButton("Vazgeç", null).show());
            col.addView(acts);
            first = false;
        }
        if (n == 0) col.addView(Look.text(this, "Örneğin “Su iç”, “20 dakika yürü” ya da “Annemi ara”. Seçtiğin saatte tam ekran sorarız: Yaptın mı?", 17, INK, false), Look.wide(this, 4));
        if (n < Habits.MAX) {
            TextView add = Look.button(this, "Alışkanlık ekle", GREEN, PAPER);
            add.setOnClickListener(v -> { editing = Habits.free(this); editMinutes = 18 * 60; render(); });
            col.addView(add, Look.wide(this, 24));
        } else col.addView(Look.text(this, "En fazla 3 alışkanlık eklenebilir. Yenisi için birini sil.", 15, SOFT, false), Look.wide(this, 20));
        return sc;
    }

    private View habitForm(ScrollView sc) {
        final int at = editing;
        String old = Habits.name(this, at);
        LinearLayout col = page(sc, old == null ? "Yeni alışkanlık" : "Alışkanlığı düzenle", null, null);
        TextView label = Look.text(this, "Adı", 17, GREEN, true);
        col.addView(label, Look.wide(this, 4));
        android.widget.EditText name = new android.widget.EditText(this);
        name.setId(android.R.id.edit);
        label.setLabelFor(android.R.id.edit);
        name.setText(old);
        name.setHint("Su iç");
        name.setTypeface(Look.font(this, false));
        name.setTextSize(19);
        name.setTextColor(INK);
        name.setHintTextColor(0xFF6B7B76);
        name.setSingleLine(true);
        name.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(40)});
        name.setMinHeight(dp(56));
        col.addView(name, Look.wide(this, 4));
        LinearLayout when = new LinearLayout(this);
        when.setGravity(Gravity.CENTER_VERTICAL);
        when.addView(Look.text(this, "Hatırlatma saati", 17, GREEN, true), Look.lp(0, LayoutParams.WRAP_CONTENT, 1));
        TextView time = chip(clock(editMinutes));
        time.setOnClickListener(v -> new TimePickerDialog(this, (p, h, m) -> { editMinutes = h * 60 + m; time.setText(clock(editMinutes)); }, editMinutes / 60, editMinutes % 60, true).show());
        when.addView(time);
        col.addView(when, Look.wide(this, 20));
        TextView save = Look.button(this, "Kaydet", GREEN, PAPER);
        save.setOnClickListener(v -> {
            String n = name.getText().toString().trim();
            if (n.isEmpty()) { name.setError("Alışkanlığın adını yaz"); name.requestFocus(); return; }
            Habits.save(this, at, n, editMinutes);
            getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(name.getWindowToken(), 0);
            open(HABITS);
        });
        col.addView(save, Look.wide(this, 28));
        if (old == null) {
            name.requestFocus();
            name.postDelayed(() -> getSystemService(android.view.inputmethod.InputMethodManager.class).showSoftInput(name, 0), 250);
        }
        return sc;
    }

    // --- Kitaplik ---

    private View library() {
        ScrollView sc = new ScrollView(this);
        JSONArray all = Books.all(this);
        boolean read = Tracker.isRead(this, Slots.BOOK);
        LinearLayout col = page(sc, "Kitaplık", read ? "Bugün kitap okudun" : "Bugün 10 dakika okuyunca Takip'e yazılır", null);
        String last = Books.last(this);
        if (last != null) {
            JSONObject b = Books.info(this, last);
            LinearLayout row = bookRow(b, 72, 104, "Kaldığın yer: " + Books.placeName(this, last));
            row.setOnClickListener(v -> startActivity(Books.reader(this, last, -1)));
            col.addView(row);
            TextView go = Look.button(this, "Devam et", GREEN, PAPER);
            go.setOnClickListener(v -> startActivity(Books.reader(this, last, -1)));
            col.addView(go, Look.wide(this, 12));
        }
        if (!read) {
            TextView own = Look.button(this, "Kendi kitabımı okudum", TINT, GREEN);
            own.setOnClickListener(v -> { Tracker.markRead(this, Slots.BOOK); Slots.clear(this, Slots.BOOK_SLOT); render(); });
            col.addView(own, Look.wide(this, last == null ? 4 : 10));
        }
        line(col, 24);
        col.addView(Look.text(this, "PDF'lerim", 21, GREEN, true), Look.wide(this, 20));
        JSONArray mine = Pdfs.all(this);
        for (int i = 0; i < mine.length(); i++) {
            JSONObject b = mine.optJSONObject(i);
            String id = b.optString("id");
            LinearLayout row = bookRow(b, 52, 76, b.optString("author"));
            row.setOnClickListener(v -> startActivity(Books.reader(this, id, -1)));
            TextView more = Look.text(this, "Düzenle", 15, GREEN, true);
            more.setGravity(Gravity.CENTER);
            more.setMinHeight(dp(48));
            more.setPadding(dp(8), 0, 0, 0);
            more.setContentDescription(b.optString("title") + ", düzenle");
            pressable(more, v -> editPdf(id, b.optString("title")));
            row.addView(more);
            col.addView(row, Look.wide(this, 8));
        }
        if (mine.length() == 0) col.addView(Look.text(this, "Telefonundaki PDF kitapları buraya ekleyip okuyabilirsin. Dosyalar yalnızca bu telefonda kalır.", 16, INK, false), Look.wide(this, 8));
        TextView add = Look.button(this, adding ? "Ekleniyor…" : "PDF ekle", TINT, GREEN);
        add.setEnabled(!adding);
        add.setOnClickListener(v -> pickPdf());
        col.addView(add, Look.wide(this, 14));
        String kind = "";
        for (int i = 0; i < all.length(); i++) {
            JSONObject b = all.optJSONObject(i);
            if (!kind.equals(b.optString("kind"))) {
                kind = b.optString("kind");
                line(col, 24);
                col.addView(Look.text(this, kind, 21, GREEN, true), Look.wide(this, 20));
            }
            LinearLayout row = bookRow(b, 52, 76, b.optString("author"));
            row.setOnClickListener(v -> { book = b.optString("id"); open(BOOK); });
            col.addView(row, Look.wide(this, 8));
        }
        col.addView(Look.text(this, "Bu eserlerin telif süresi dolmuştur. Metinler Vikikaynak'tan alındı (CC BY-SA), dönemin yazımı korundu.", 14, SOFT, false), Look.wide(this, 28));
        return sc;
    }

    private LinearLayout bookRow(JSONObject b, int w, int h, String sub) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(6), 0, dp(6));
        int at = 0;
        JSONArray all = Books.all(this);
        if (Pdfs.is(b.optString("id"))) at = Math.floorMod(b.optString("id").hashCode(), 5);
        else while (all.optJSONObject(at) != b && at < all.length() - 1) at++;
        row.addView(new CoverView(this, b.optString("title"), Look.PAIRS[at % Look.PAIRS.length]), Look.lp(dp(w), dp(h), 0));
        LinearLayout txt = Look.column(this);
        txt.addView(Look.text(this, b.optString("title"), 18, GREEN, true));
        TextView s = Look.text(this, sub, 15, SOFT, false);
        s.setMaxLines(2);
        s.setEllipsize(android.text.TextUtils.TruncateAt.END);
        txt.addView(s, Look.wide(this, 2));
        int seen = Books.chapter(this, b.optString("id"));
        boolean pdf = Pdfs.is(b.optString("id"));
        txt.addView(Look.text(this, seen < 0 ? b.optInt("chapters") + (pdf ? " sayfa" : " bölüm") : (seen + 1) + (pdf ? ". sayfadasın, toplam " : ". bölümdesin, toplam ") + b.optInt("chapters"), 14, SOFT, false), Look.wide(this, 2));
        LinearLayout.LayoutParams p = Look.lp(0, LayoutParams.WRAP_CONTENT, 1);
        p.leftMargin = dp(16);
        row.addView(txt, p);
        pressable(row, null);
        return row;
    }

    private boolean adding;

    private void pickPdf() {
        try {
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/pdf")
                    .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true), 2);
        } catch (android.content.ActivityNotFoundException e) {
            android.widget.Toast.makeText(this, "Bu telefonda dosya seçici bulunamadı.", android.widget.Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != 2 || result != RESULT_OK || data == null) return;
        java.util.List<Uri> uris = new java.util.ArrayList<>();
        if (data.getClipData() != null) for (int i = 0; i < data.getClipData().getItemCount(); i++) uris.add(data.getClipData().getItemAt(i).getUri());
        else if (data.getData() != null) uris.add(data.getData());
        adding = true;
        page = LIBRARY;
        render();
        new Thread(() -> {
            StringBuilder bad = new StringBuilder();
            int ok = 0;
            for (Uri u : uris) {
                String error = Pdfs.add(getApplicationContext(), u);
                if (error == null) ok++; else bad.append(bad.length() == 0 ? "" : "\n\n").append(error);
            }
            final int added = ok;
            runOnUiThread(() -> {
                adding = false;
                if (isDestroyed()) return;
                if (page == LIBRARY) render();
                if (bad.length() > 0) new android.app.AlertDialog.Builder(this).setTitle("Eklenemedi").setMessage(bad).setPositiveButton("Tamam", null).show();
                else android.widget.Toast.makeText(this, added == 1 ? "Kitap eklendi" : added + " kitap eklendi", android.widget.Toast.LENGTH_SHORT).show();
            });
        }).start();
    }

    private void editPdf(String id, String title) {
        android.widget.EditText e = new android.widget.EditText(this);
        e.setText(title);
        e.setSelection(e.length());
        e.setSingleLine(true);
        android.widget.FrameLayout f = new android.widget.FrameLayout(this);
        f.setPadding(dp(20), dp(8), dp(20), 0);
        f.addView(e);
        new android.app.AlertDialog.Builder(this).setTitle("Kitabın adı").setView(f)
                .setPositiveButton("Kaydet", (d, w) -> { String t = e.getText().toString().trim(); if (!t.isEmpty()) Pdfs.rename(this, id, t); render(); })
                .setNegativeButton("Vazgeç", null)
                .setNeutralButton("Sil", (d, w) -> new android.app.AlertDialog.Builder(this).setMessage("“" + title + "” kitaplıktan silinsin mi? Telefonundaki asıl dosya kalır.")
                        .setPositiveButton("Sil", (x, y) -> { Pdfs.delete(this, id); render(); }).setNegativeButton("Vazgeç", null).show())
                .show();
    }

    private View chapters() {
        ScrollView sc = new ScrollView(this);
        JSONObject b = Books.info(this, book);
        JSONArray cs = Books.chapters(this, book);
        int seen = Books.chapter(this, book);
        LinearLayout col = page(sc, b.optString("title"), b.optString("author"), null);
        if (!b.optString("about").isEmpty()) col.addView(Look.text(this, b.optString("about"), 17, INK, false));
        if (!b.optString("note").isEmpty()) col.addView(Look.text(this, b.optString("note"), 15, SOFT, false), Look.wide(this, 8));
        TextView go = Look.button(this, seen < 0 ? "Okumaya başla" : "Devam et", GREEN, PAPER);
        go.setOnClickListener(v -> startActivity(Books.reader(this, book, seen < 0 ? 0 : -1)));
        col.addView(go, Look.wide(this, 20));
        col.addView(Look.text(this, "Bölümler", 18, GREEN, true), Look.wide(this, 24));
        for (int i = 0; i < cs.length(); i++) {
            final int at = i;
            if (i > 0) line(col, 0);
            TextView t = Look.text(this, cs.optJSONObject(i).optString("t"), 17, i == seen ? GREEN : INK, i == seen);
            t.setGravity(Gravity.CENTER_VERTICAL);
            t.setMinHeight(dp(52));
            t.setPadding(0, dp(8), 0, dp(8));
            pressable(t, v -> startActivity(Books.reader(this, book, at)));
            col.addView(t);
        }
        return sc;
    }

    // --- Notlar ---

    private View notes() {
        ScrollView sc = new ScrollView(this);
        JSONArray all = Notes.all(this);
        LinearLayout col = page(sc, "Notlar", all.length() == 0 ? "Henüz not yok" : all.length() + " not, yalnızca bu telefonda", null);
        TextView add = Look.button(this, "Not ekle", GREEN, PAPER);
        add.setOnClickListener(v -> Notes.edit(this, null, null, this::render));
        col.addView(add, Look.wide(this, 4));
        if (all.length() == 0) col.addView(Look.text(this, "Aklında kalsın istediğin her şeyi yaz. Bir ayeti, hadisi ya da kitabı okurken de “Not” düğmesiyle ekleyebilirsin. Notlar yalnızca bu telefonda durur.", 17, INK, false), Look.wide(this, 20));
        for (int i = 0; i < all.length(); i++) {
            JSONObject n = all.optJSONObject(i);
            if (i > 0) line(col, 0);
            LinearLayout row = Look.column(this);
            row.setPadding(0, dp(16), 0, dp(16));
            if (!n.optString("about").isEmpty()) row.addView(Look.text(this, n.optString("about"), 15, GREEN, true));
            TextView t = Look.text(this, n.optString("t"), 17, INK, false);
            t.setMaxLines(6);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            row.addView(t, Look.wide(this, 2));
            row.addView(Look.text(this, java.time.Instant.ofEpochMilli(n.optLong("id")).atZone(java.time.ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d MMMM yyyy", new Locale("tr"))), 14, SOFT, false), Look.wide(this, 4));
            pressable(row, v -> Notes.edit(this, n, null, this::render));
            col.addView(row, Look.wide(this, i == 0 ? 8 : 0));
        }
        return sc;
    }

    // --- Takip: okudu / okumadi ---

    private View track() {
        ScrollView sc = new ScrollView(this);
        long today = LocalDate.now().toEpochDay(), first = Math.max(Tracker.firstDay(this), today - Tracker.HISTORY + 1);

        int quranDays = 0;
        for (long d = first; d <= today; d++) if (Tracker.parts(this, d, Slots.QURAN) > 0) quranDays++;
        long total = Math.max(1, today - first + 1);
        LinearLayout col = page(sc, "Takip", total == 1 ? "Takip bugün başladı." : "Son " + total + " günün " + quranDays + " gününde Kur'an okundu.", null);

        int habits = Habits.count(this);
        menu(col, "Alışkanlıklar", habits == 0 ? "3 alışkanlık ekleyebilirsin" : "Bugün " + habits + " alışkanlığın " + Habits.doneToday(this) + " tanesi yapıldı", HABITS, true);
        line(col, 0);
        col.addView(Look.text(this, "Bugün", 18, GREEN, true), Look.wide(this, 20));
        for (int t : TRACKED) {
            boolean read = Tracker.isRead(this, t);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(44));
            row.addView(Look.text(this, SHORT[t], 17, INK, false), Look.lp(0, LayoutParams.WRAP_CONTENT, 1));
            row.addView(Look.text(this, read ? "✓ Okudu" : Tracker.parts(this, t) > 0 ? Tracker.parts(this, t) + " / " + Slots.level(this) + " okudu" : Tracker.due(this, t) ? "Okumadı" : "Vakti gelmedi", 17, read ? GREEN : SOFT, read));
            col.addView(row);
        }
        for (int i = 0; i < Habits.MAX; i++) {
            if (Habits.name(this, i) == null) continue;
            boolean done = Habits.done(this, i);
            int now = java.time.LocalTime.now().getHour() * 60 + java.time.LocalTime.now().getMinute();
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(44));
            row.addView(Look.text(this, Habits.name(this, i), 17, INK, false), Look.lp(0, LayoutParams.WRAP_CONTENT, 1));
            row.addView(Look.text(this, done ? "✓ Yaptı" : now >= Slots.minutes(this, Slots.FIRST_HABIT + i) ? "Yapmadı" : "Vakti gelmedi", 17, done ? GREEN : SOFT, done));
            col.addView(row);
        }
        for (long d = today - 1; d >= first; d--) {
            line(col, 16);
            col.addView(Look.text(this, LocalDate.ofEpochDay(d).format(DateTimeFormatter.ofPattern("d MMMM EEEE", new Locale("tr"))), 18, GREEN, true), Look.wide(this, 16));
            StringBuilder yes = new StringBuilder(), no = new StringBuilder();
            for (int t : TRACKED) {
                int part = Tracker.parts(this, d, t);
                StringBuilder to = part > 0 ? yes : no;
                to.append(to.length() == 0 ? "" : ", ").append(SHORT[t]);
                if (part > 0 && !Tracker.isRead(this, d, t)) to.append(" (").append(part).append(" / ").append(Tracker.level(this, d)).append(")");
            }
            if (yes.length() > 0) col.addView(Look.text(this, "✓ Okudu: " + yes, 16, INK, false), Look.wide(this, 6));
            if (no.length() > 0) col.addView(Look.text(this, "Okumadı: " + no, 16, SOFT, false), Look.wide(this, 4));
            StringBuilder did = new StringBuilder(), didNot = new StringBuilder();
            for (int i = 0; i < Habits.MAX; i++) {
                if (!Habits.existed(this, i, d)) continue;
                StringBuilder to = Habits.done(this, i, d) ? did : didNot;
                to.append(to.length() == 0 ? "" : ", ").append(Habits.name(this, i));
            }
            if (did.length() > 0) col.addView(Look.text(this, "✓ Yaptı: " + did, 16, INK, false), Look.wide(this, 4));
            if (didNot.length() > 0) col.addView(Look.text(this, "Yapmadı: " + didNot, 16, SOFT, false), Look.wide(this, 4));
        }
        col.addView(Look.text(this, "Cevaplanmayanlar okumadı ya da yapmadı sayılır.", 15, SOFT, false), Look.wide(this, 28));
        return sc;
    }

    // --- Kur'an: bugunun sayfasi ---

    private View quran() {
        int no = Tracker.pageNow(this), level = Slots.level(this), part = Tracker.next(this, Slots.QURAN);
        ScrollView sc = new ScrollView(this);
        LinearLayout col = page(sc, "Kur'an", Quran.label(this, no) + (level > 1 ? ", bugün " + (part + 1) + " / " + level : ""), HARF[Slots.QURAN]);
        JSONArray parts = Quran.page(this, no);
        for (int i = 0; i < parts.length(); i++) {
            JSONObject p = parts.optJSONObject(i);
            JSONArray vs = p.optJSONArray("v");
            if (vs.optJSONArray(0).optInt(0) == 1 && (i > 0 || parts.length() > 1)) {
                TextView h = Look.text(this, p.optString("ad") + " Suresi", 17, GREEN, true);
                h.setGravity(Gravity.CENTER);
                col.addView(h, Look.wide(this, 24));
            }
            if (p.has("b")) {
                TextView b = Look.arabicText(this, p.optString("b"), 26, INK);
                b.setGravity(Gravity.CENTER);
                col.addView(b, Look.wide(this, 16));
            }
            StringBuilder ar = new StringBuilder();
            for (int k = 0; k < vs.length(); k++)
                ar.append(k == 0 ? "" : " ").append(vs.optJSONArray(k).optString(1)).append('\u00A0').append(Quran.end(vs.optJSONArray(k).optInt(0)));
            TextView t = Look.arabicText(this, ar.toString(), 28, INK);
            t.setLineSpacing(0, 1.3f);
            col.addView(t, Look.wide(this, 4));
        }
        line(col, 28);
        col.addView(Look.text(this, "Meal", 18, GREEN, true), Look.wide(this, 24));
        for (int i = 0; i < parts.length(); i++) {
            JSONObject p = parts.optJSONObject(i);
            if (parts.length() > 1) col.addView(Look.text(this, p.optString("ad") + " Suresi", 16, SOFT, true), Look.wide(this, 16));
            JSONArray vs = p.optJSONArray("v");
            for (int k = 0; k < vs.length(); k++) {
                TextView t = Look.text(this, vs.optJSONArray(k).optInt(0) + ". " + vs.optJSONArray(k).optString(2), 17, INK, false);
                t.setLineSpacing(0, 1.3f);
                col.addView(t, Look.wide(this, 8));
            }
        }
        col.addView(Look.text(this, "Arapça metin: Tanzil. Meal: Elmalılı Hamdi Yazır (sadeleştirilmiş).", 14, SOFT, false), Look.wide(this, 20));
        noteButton(col, "Kur'an, " + Quran.label(this, no));
        if (Tracker.isRead(this, Slots.QURAN)) {
            TextView done = Look.text(this, "✓ Bugün okudun. Sonraki sayfa yarın gelecek.", 17, GREEN, true);
            col.addView(done, Look.wide(this, 24));
        } else {
            TextView ok = Look.button(this, part < level - 1 ? "Okudum, sonraki sayfa" : "Okudum", GREEN, PAPER);
            ok.setOnClickListener(v -> {
                Tracker.markPart(this, Slots.QURAN, part);
                int u = Slots.unread(this);
                if (u < 0) { Slots.cancelRetry(this); Notifier.cancel(this); }
                open(Tracker.isRead(this, Slots.QURAN) ? HOME : Slots.QURAN);
            });
            col.addView(ok, Look.wide(this, 24));
        }
        return sc;
    }

    // --- Detay ---

    private View detail(int type) {
        ScrollView sc = new ScrollView(this);
        int level = Slots.level(this);
        if (type == Slots.WORDS || type == Slots.RARE) {
            boolean rare = type == Slots.RARE;
            LinearLayout col = page(sc, SHORT[type], (rare ? "Türkçede az duyulan " : "Bugünün ") + 5 * level + (rare ? " kelime" : " kelimesi"), HARF[type]);
            for (int k = 0; k < level; k++) {
                JSONArray ws = Content.today(this, k).optJSONArray(rare ? "rare" : "words");
                for (int i = 0; i < ws.length(); i++) {
                    if (i > 0 || k > 0) line(col, 20);
                    word(col, ws.optJSONObject(i));
                }
            }
            noteButton(col, SHORT[type]);
            return sc;
        }
        String key = new String[]{"ayet", "", "hadis", "soz", "tavsiye"}[type];
        if (level == 1) {
            JSONObject o = Content.today(this).optJSONObject(key);
            LinearLayout col = page(sc, heading(type, o), o.has("ref") ? o.optString("ref") : Notifier.title(type), HARF[type]);
            body(col, type, o);
            return sc;
        }
        LinearLayout col = page(sc, "Bugünün " + new String[]{"ayetleri", "", "hadisleri", "sözleri", "tavsiyeleri"}[type], level + " tane", HARF[type]);
        for (int k = 0; k < level; k++) {
            JSONObject o = Content.today(this, k).optJSONObject(key);
            if (k > 0) { line(col, 36); col.addView(new View(this), Look.lp(1, dp(24), 0)); }
            if (!o.optString("title").isEmpty()) col.addView(Look.text(this, o.optString("title"), 23, GREEN, true));
            if (o.has("ref")) col.addView(Look.text(this, o.optString("ref"), 16, SOFT, false), Look.wide(this, 2));
            body(col, type, o);
        }
        return sc;
    }

    private String heading(int type, JSONObject o) { return o.optString("title").isEmpty() ? Notifier.title(type) : o.optString("title"); }

    private void body(LinearLayout col, int type, JSONObject o) {
        if (o.has("arabic")) col.addView(Look.arabicText(this, o.optString("arabic"), 27, INK), Look.wide(this, 0));
        TextView main = Look.text(this, o.optString("text"), 20, INK, false);
        main.setLineSpacing(0, 1.3f);
        col.addView(main, Look.wide(this, 16));
        line(col, 24);
        if (type == Slots.AYET) {
            section(col, o.optBoolean("kisa") ? "Kısa açıklama" : "Tefsir", paras(o, "tefsir"));
            section(col, "Üzerinde düşün", o.optString("dusun"));
            section(col, "Kaynaklar", o.optString("source"));
        } else if (type == Slots.HADIS) {
            section(col, "Yorum", paras(o, "yorum"));
            section(col, "Bugün uygula", o.optString("uygula"));
        } else if (type == Slots.SOZ) {
            section(col, "Anlamı", o.optString("anlam"));
            section(col, "Bugün için", o.optString("hayat"));
        } else {
            if (o.optJSONArray("hazirlik").length() > 0) section(col, "Ön hazırlık", list(o, "hazirlik", false));
            section(col, "Adım adım", list(o, "adimlar", true));
            section(col, "Neden işe yarar", o.optString("neden"));
            section(col, "Küçük bir ipucu", o.optString("ipucu"));
        }
        noteButton(col, type == Slots.AYET || type == Slots.HADIS ? o.optString("ref") : heading(type, o));
    }

    private View back() {
        TextView b = Look.text(this, editing >= 0 ? "‹ Alışkanlıklar" : page == HABITS ? "‹ Takip" : page == BOOK ? "‹ Kitaplık" : parent() == SETUP ? "‹ Ayarlar" : "‹ Bugün", 17, GOLD, true);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setMinHeight(dp(48));
        b.setMinWidth(dp(96));
        pressable(b, v -> goBack());
        b.setLayoutParams(Look.lp(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, 0));
        return b;
    }

    private void word(LinearLayout to, JSONObject w) {
        to.addView(Look.text(this, w.optString("en"), 24, GREEN, true), Look.wide(this, 20));
        to.addView(Look.text(this, w.optString("tr"), 19, INK, false), Look.wide(this, 2));
        if (w.has("oku")) to.addView(Look.text(this, "okunuşu: " + w.optString("oku") + " (" + w.optString("tur") + ")", 15, SOFT, false), Look.wide(this, 2));
        JSONArray s = w.optJSONArray("s");
        for (int i = 0; i < s.length(); i++) {
            boolean two = !s.optJSONObject(i).optString("tr").isEmpty();
            to.addView(Look.text(this, s.optJSONObject(i).optString("en"), 17, two ? INK : SOFT, two), Look.wide(this, two ? 14 : 8));
            if (two) to.addView(Look.text(this, s.optJSONObject(i).optString("tr"), 16, SOFT, false), Look.wide(this, 2));
        }
    }

    private void noteButton(LinearLayout to, String about) {
        TextView b = Look.button(this, "Not al", TINT, GREEN);
        b.setOnClickListener(v -> Notes.edit(this, null, about, () -> android.widget.Toast.makeText(this, "Notlara eklendi", android.widget.Toast.LENGTH_SHORT).show()));
        to.addView(b, Look.wide(this, 32));
    }

    private void section(LinearLayout to, String title, String text) {
        to.addView(Look.text(this, title, 18, GREEN, true), Look.wide(this, 24));
        TextView t = Look.text(this, text, 17, INK, false);
        t.setLineSpacing(0, 1.35f);
        to.addView(t, Look.wide(this, 8));
    }

    private String paras(JSONObject o, String k) {
        StringBuilder s = new StringBuilder();
        JSONArray a = o.optJSONArray(k);
        for (int i = 0; i < a.length(); i++) s.append(i == 0 ? "" : "\n\n").append(a.optString(i));
        return s.toString();
    }

    private String list(JSONObject o, String k, boolean numbered) {
        StringBuilder s = new StringBuilder();
        JSONArray a = o.optJSONArray(k);
        for (int i = 0; i < a.length(); i++)
            s.append(i == 0 ? "" : "\n\n").append(numbered ? (i + 1) + ". " : "• ").append(a.optString(i));
        return s.toString();
    }

    // --- Ayarlar: izinler, saatler, deneme ---

    private boolean okNotify() { return getSystemService(NotificationManager.class).areNotificationsEnabled(); }
    private boolean okFull() { return Build.VERSION.SDK_INT < 34 || getSystemService(NotificationManager.class).canUseFullScreenIntent(); }
    private boolean okOverlay() { return Settings.canDrawOverlays(this); }
    private boolean okExact() { return Build.VERSION.SDK_INT < 31 || getSystemService(AlarmManager.class).canScheduleExactAlarms(); }
    private int missing() { return (okNotify() ? 0 : 1) + (okFull() ? 0 : 1) + (okOverlay() ? 0 : 1) + (okExact() ? 0 : 1); }

    private View setup() {
        ScrollView sc = new ScrollView(this);
        LinearLayout col = page(sc, "Ayarlar", null, null);
        int miss = missing(), n = Habits.count(this);
        menu(col, "Günlük miktar", amountName(Slots.level(this)) + ", günde " + 5 * Slots.level(this) + " İngilizce kelime", AMOUNT, true);
        menu(col, "İzinler", miss == 0 ? "Hepsi açık" : miss + " izin eksik", PERMS, false);
        menu(col, "Saatler", "Bilgilerin ve soruların saatleri", TIMES, false);
        menu(col, "Alışkanlıklar", n == 0 ? "Henüz eklenmedi" : n + " / 3 eklendi", HABITS, false);
        menu(col, "Hatırlatmayı dene", "Tam ekran nasıl göründüğüne bak", TEST, false);
        return sc;
    }

    // --- Gunluk miktar ---

    private static String amountName(int level) { return level == 1 ? "Normal" : level + " kat"; }

    private View amount() {
        ScrollView sc = new ScrollView(this);
        LinearLayout col = page(sc, "Günlük miktar", "İstediğin zaman değiştirebilirsin", null);
        int now = Slots.level(this);
        boolean rep = Slots.repeats(this);
        for (int i = 1; i <= 3; i++) {
            final int level = i;
            if (i > 1) line(col, 0);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(16), 0, dp(16));
            LinearLayout txt = Look.column(this);
            txt.addView(Look.text(this, amountName(i), 21, GREEN, true));
            txt.addView(Look.text(this, 5 * i + " İngilizce, " + 5 * i + " nadir kelime. " + (i == 1 ? "Ayet, hadis, söz ve tavsiyeden birer tane, Kur'an'dan 1 sayfa." : "Ayet, hadis, söz ve tavsiyeden " + (i == 2 ? "ikişer" : "üçer") + " tane, Kur'an'dan " + i + " sayfa."), 16, INK, false), Look.wide(this, 4));
            txt.addView(Look.text(this, "Günde " + Slots.daily(i, rep) + " tam ekran hatırlatma", 15, SOFT, false), Look.wide(this, 4));
            row.addView(txt, Look.lp(0, LayoutParams.WRAP_CONTENT, 1));
            LinearLayout.LayoutParams p = Look.lp(dp(28), dp(28), 0);
            p.leftMargin = dp(16);
            if (i == now) row.addView(tick("seçili"), p);
            else {
                View ring = new View(this);
                android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
                g.setShape(android.graphics.drawable.GradientDrawable.OVAL);
                g.setStroke(dp(2), 0xFF7E908A);
                ring.setBackground(g);
                row.addView(ring, p);
            }
            row.setSelected(i == now);
            pressable(row, v -> choose(level, Slots.repeats(this)));
            col.addView(row);
        }
        line(col, 0);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout txt = Look.column(this);
        txt.addView(Look.text(this, "Tekrarlar", 19, GREEN, true));
        txt.addView(Look.text(this, rep ? "Her bilgi günde 2 kez geliyor" : "Her bilgi günde 1 kez geliyor", 15, SOFT, false));
        row.addView(txt, Look.lp(0, LayoutParams.WRAP_CONTENT, 1));
        TextView b = Look.button(this, rep ? "Kapat" : "Aç", TINT, GREEN);
        b.setTextSize(16);
        b.setMinHeight(dp(48));
        b.setContentDescription(rep ? "Tekrarları kapat" : "Tekrarları aç");
        b.setOnClickListener(v -> choose(Slots.level(this), !rep));
        row.addView(b);
        col.addView(row, Look.wide(this, 20));
        return sc;
    }

    private void choose(int level, boolean repeats) {
        Slots.setLevel(this, level, repeats);
        render();
    }

    /** Bir haftanin cogunda her seyi okuyana, her miktar icin yalnizca bir kez, bir ust miktari onerir. */
    private void offerMore() {
        int level = Slots.level(this), full = Tracker.fullDays(this);
        if (level > 2 || full < 5 || Slots.prefs(this).getBoolean("offered" + level, false)) return;
        Slots.prefs(this).edit().putBoolean("offered" + level, true).apply();
        new android.app.AlertDialog.Builder(this)
                .setTitle("Günlük miktarı artıralım mı?")
                .setMessage("Son 7 günün " + full + " gününde hepsini okudun. İstersen günde " + 5 * (level + 1) + " kelimeye ve " + (level + 1) + " ayete çıkabilirsin. Ayarlar'dan geri alabilirsin.")
                .setPositiveButton((level + 1) + " kata çıkar", (d, w) -> choose(level + 1, Slots.repeats(this)))
                .setNegativeButton("Böyle iyi", null).show();
    }

    private void menu(LinearLayout to, String name, String sub, int target, boolean first) {
        if (!first) line(to, 0);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(80));
        LinearLayout txt = Look.column(this);
        txt.addView(Look.text(this, name, 19, GREEN, true));
        txt.addView(Look.text(this, sub, 15, SOFT, false));
        row.addView(txt, Look.lp(0, LayoutParams.WRAP_CONTENT, 1));
        TextView go = Look.text(this, "›", 26, GREEN, false);
        go.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(go);
        pressable(row, v -> open(target));
        to.addView(row);
    }

    private View perms() {
        ScrollView sc = new ScrollView(this);
        LinearLayout col = page(sc, "İzinler", "Hatırlatmaların ekranı kaplaması için", null);
        Uri pkg = Uri.parse("package:" + getPackageName());
        perm(col, "Bildirim", "Bilgiler vaktinde gelsin", okNotify(), v -> {
            if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
            else startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
        });
        line(col, 14);
        perm(col, "Üstte gösterme", "Telefonu kullanırken de açılsın", okOverlay(),
                v -> startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkg)));
        if (Build.VERSION.SDK_INT >= 34) {
            line(col, 14);
            perm(col, "Tam ekran", "Ekran kilitliyken açılsın", okFull(),
                    v -> startActivity(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, pkg)));
        }
        if (Build.VERSION.SDK_INT >= 31) {
            line(col, 14);
            perm(col, "Tam saatinde", "Seçtiğin dakikada gelsin", okExact(),
                    v -> startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkg)));
        }
        line(col, 14);
        perm(col, "Pil kısıtlaması", "Gecikme olursa listeden kısıtlamasız yap", getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName()),
                v -> startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)));
        return sc;
    }

    private View times() {
        ScrollView sc = new ScrollView(this);
        LinearLayout col = page(sc, "Saatler", "Değiştirmek için saate dokun", null);
        int level = Slots.level(this), cols = Slots.repeats(this) ? 2 : 1;
        for (int k = 0; k < level; k++) {
            if (k > 0) line(col, 20);
            LinearLayout head = new LinearLayout(this);
            head.setGravity(Gravity.CENTER_VERTICAL);
            head.addView(Look.text(this, level == 1 ? "Bilgiler" : (k + 1) + ". bilgiler", 18, GREEN, true), Look.lp(0, LayoutParams.WRAP_CONTENT, 1));
            for (int r = 0; r < cols; r++) {
                TextView t = Look.text(this, cols == 1 ? "Saat" : r == 0 ? "İlk" : "Tekrar", 15, SOFT, false);
                t.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams p = Look.lp(dp(80), LayoutParams.WRAP_CONTENT, 0);
                p.leftMargin = dp(8);
                head.addView(t, p);
            }
            col.addView(head, Look.wide(this, k == 0 ? 0 : 16));
            for (int t : Tracker.ORDER) {
                if (t == Slots.QURAN) continue; // Kur'an sorularla hatirlatilir
                LinearLayout row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.addView(Look.text(this, SHORT[t], 17, INK, false), Look.lp(0, LayoutParams.WRAP_CONTENT, 1));
                for (int r = 0; r < cols; r++) {
                    LinearLayout.LayoutParams p = Look.lp(dp(80), dp(48), 0);
                    p.leftMargin = dp(8);
                    row.addView(time(Slots.first(t, k) + r), p);
                }
                col.addView(row, Look.wide(this, 8));
            }
        }
        line(col, 20);
        col.addView(Look.text(this, "“Okudun mu?” soruları", 18, GREEN, true), Look.wide(this, 16));
        LinearLayout row = new LinearLayout(this);
        for (int i = Slots.FIRST_ASK; i < Slots.FIRST_HABIT; i++) {
            LinearLayout.LayoutParams p = Look.lp(0, dp(48), 1);
            if (i > Slots.FIRST_ASK) p.leftMargin = dp(6);
            row.addView(time(i), p);
        }
        col.addView(row, Look.wide(this, 10));
        line(col, 20);
        LinearLayout read = new LinearLayout(this);
        read.setGravity(Gravity.CENTER_VERTICAL);
        read.addView(Look.text(this, "Kitap okuma", 18, GREEN, true), Look.lp(0, LayoutParams.WRAP_CONTENT, 1));
        read.addView(time(Slots.BOOK_SLOT), Look.lp(dp(80), dp(48), 0));
        col.addView(read, Look.wide(this, 16));
        return sc;
    }

    private View test() {
        ScrollView sc = new ScrollView(this);
        LinearLayout col = page(sc, "Hatırlatmayı dene", "Dokunduktan 10 saniye sonra gelir", null);
        int[] types = {Slots.AYET, Slots.WORDS, Slots.RARE, Slots.HADIS, Slots.SOZ, Slots.TAVSIYE, Slots.QURAN, Slots.BOOK};
        for (int t : types) {
            final int slot = Slots.first(t);
            if (t != Slots.AYET) line(col, 0);
            TextView b = Look.text(this, t == Slots.QURAN ? "“Okudun mu?” sorusu" : t == Slots.BOOK ? "Kitap okuma" : SHORT[t], 18, GREEN, true);
            b.setGravity(Gravity.CENTER_VERTICAL);
            b.setMinHeight(dp(60));
            pressable(b, v -> {
                boolean none = t == Slots.QURAN && Tracker.toAsk(this) < 0 || t == Slots.BOOK && Tracker.isRead(this, t);
                if (!none) Slots.test(this, slot);
                android.widget.Toast.makeText(this, none ? "Bugün okundu, soru gelmez" : "10 saniye sonra gelecek", android.widget.Toast.LENGTH_SHORT).show();
            });
            col.addView(b);
        }
        return sc;
    }

    private void perm(LinearLayout to, String name, String why, boolean ok, View.OnClickListener l) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout txt = Look.column(this);
        txt.addView(Look.text(this, name, 17, INK, true));
        txt.addView(Look.text(this, why, 15, SOFT, false));
        row.addView(txt, Look.lp(0, LayoutParams.WRAP_CONTENT, 1));
        if (ok) {
            TextView t = Look.text(this, "Açık", 16, SOFT, false);
            t.setPadding(dp(20), 0, 0, 0);
            row.addView(t);
        } else {
            TextView b = Look.button(this, "Aç", GREEN, PAPER);
            b.setTextSize(16);
            b.setMinHeight(dp(48));
            b.setContentDescription(name + " iznini aç");
            b.setOnClickListener(l);
            LinearLayout.LayoutParams p = Look.lp(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, 0);
            p.leftMargin = dp(12);
            row.addView(b, p);
        }
        to.addView(row, Look.wide(this, 14));
    }

    private static String clock(int m) { return String.format(Locale.ROOT, "%02d.%02d", m / 60, m % 60); }

    private TextView chip(String s) {
        TextView t = Look.button(this, s, TINT, GREEN);
        t.setTextSize(16);
        t.setMinHeight(dp(48));
        t.setMaxLines(1);
        t.setPadding(dp(4), 0, dp(4), 0);
        t.setMinWidth(dp(58));
        return t;
    }

    private View time(int slot) {
        TextView t = chip(Slots.label(this, slot));
        t.setOnClickListener(v -> {
            int m = Slots.minutes(this, slot);
            new TimePickerDialog(this, (p, h, mi) -> { Slots.setMinutes(this, slot, h * 60 + mi); t.setText(Slots.label(this, slot)); }, m / 60, m % 60, true).show();
        });
        return t;
    }
}
