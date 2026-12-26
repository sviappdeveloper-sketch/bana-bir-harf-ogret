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
    private static final int HOME = -1, SETUP = -2, TRACK = -3;
    private static final int GREEN = ElifView.GREEN, GOLD = ElifView.GOLD, MIST = 0xFFC8E3DB;
    private static final int INK = 0xFF17211E, SOFT = 0xFF50625D, LINE = 0xFFDDE6E3, PAPER = 0xFFFFFFFF;
    private static final String[] SHORT = {"Ayet", "Kelimeler", "Hadis", "Söz", "Tavsiye", "Kur'an"};
    /** Tur sirasiyla satir harfleri. */
    private static final String[] HARF = {"\u0622", "Aa", "\u062D", "S", "T", "\u0642"};
    private boolean opening;
    private int shownCount = -1;
    private int page = HOME, top, bottom;
    private long shownDay;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (b != null) page = b.getInt("page", HOME);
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

    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); b.putInt("page", page); }

    @Override protected void onResume() {
        super.onResume();
        if (shownDay != LocalDate.now().toEpochDay()) { page = HOME; render(); }
        else if (page < 0) render();
        App.reading = true;
        int u = Slots.unread(this);
        if (u >= 0 && u < Slots.FIRST_ASK && !getIntent().hasExtra("detail")) startActivity(Notifier.screen(this, u));
        getIntent().removeExtra("detail");
    }

    @Override protected void onPause() { super.onPause(); App.reading = false; }

    @Override public void onRequestPermissionsResult(int r, String[] p, int[] g) {
        if (g.length > 0 && g[0] != 0 && !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))
            startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
        render();
    }

    @SuppressWarnings("deprecation") @Override public void onBackPressed() {
        if (page == HOME) super.onBackPressed(); else open(HOME);
    }

    private void open(int p) {
        page = p;
        render();
    }

    private int dp(float v) { return Look.dp(this, v); }

    private void render() {
        shownDay = LocalDate.now().toEpochDay();
        if (page >= 0 && page < Slots.QURAN && !Tracker.isRead(this, page)) Tracker.markRead(this, page); // detayi acan okumustur
        View v = underBar(page == HOME ? home() : page == SETUP ? setup() : page == TRACK ? track() : page == Slots.QURAN ? quran() : detail(page));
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
        f.addView(content);
        View strip = new View(this);
        strip.setBackgroundColor(GREEN);
        f.addView(strip, new android.widget.FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, top));
        return f;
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
        body.setPadding(dp(24), dp(20), dp(24), bottom + dp(32));
        all.addView(body, Look.lp(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, 1));
        sc.addView(all);
        return body;
    }

    /** Ic sayfa: yesil baslikta geri, ad ve sayfanin harfi. */
    private LinearLayout page(ScrollView sc, String title, String sub, String harf) {
        android.widget.FrameLayout head = new android.widget.FrameLayout(this);
        if (harf != null) {
            TextView big = Look.text(this, harf, 100, ElifView.DIM, true);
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
        t.addView(back());
        t.addView(Look.text(this, title, 28, PAPER, true), Look.wide(this, 8));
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

    private View home() {
        int w = LayoutParams.WRAP_CONTENT, count = Tracker.countToday(this);
        ScrollView sc = new ScrollView(this);
        LinearLayout head = Look.column(this);
        head.setPadding(dp(24), top + dp(8), dp(12), dp(12));

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.addView(Look.text(this, "Bana Bir Harf Öğret", 18, PAPER, true), Look.lp(0, w, 1));
        android.widget.ImageView gear = new android.widget.ImageView(this);
        gear.setImageResource(R.drawable.ic_settings);
        gear.setScaleType(android.widget.ImageView.ScaleType.CENTER);
        gear.setContentDescription("Ayarlar");
        pressable(gear, v -> open(SETUP));
        bar.addView(gear, Look.lp(dp(48), dp(48), 0));
        head.addView(bar);

        LinearLayout hero = new LinearLayout(this);
        hero.setGravity(Gravity.CENTER_VERTICAL);
        ElifView elif = new ElifView(this);
        elif.setContentDescription("Elif, altıda " + count + " dolu");
        elif.show(shownCount < 0 ? -1 : shownCount / 6f, count / 6f);
        shownCount = count;
        hero.addView(elif, Look.lp(dp(96), dp(264), 0));
        LinearLayout says = Look.column(this);
        says.addView(Look.text(this, LocalDate.now().format(DateTimeFormatter.ofPattern("d MMMM EEEE", new Locale("tr"))), 16, MIST, false));
        says.addView(Look.text(this, count == 0 ? "Bugün henüz okumadın" : count == 6 ? "Bugün hepsini okudun" : "Bugün " + count + " bilgi okudun", 28, PAPER, true), Look.wide(this, 8));
        says.addView(Look.text(this, count == 6 ? "Elif tamamlandı. Yarın yeniden başlayacak."
                : count == 0 ? "6 bilgi okuyunca Elif tamamlanacak." : (6 - count) + " bilgi daha okuyunca Elif tamamlanacak.", 17, GOLD, false), Look.wide(this, 10));
        LinearLayout.LayoutParams sp = Look.lp(0, w, 1);
        sp.leftMargin = dp(20);
        sp.rightMargin = dp(12);
        hero.addView(says, sp);
        head.addView(hero, Look.wide(this, 4));

        LinearLayout col = sheet(sc, head);
        col.setPadding(dp(24), dp(12), dp(24), bottom + dp(16));
        if (missing() > 0) {
            TextView t = Look.button(this, "Hatırlatmalar için " + missing() + " izin eksik, aç", GOLD, GREEN);
            t.setTextSize(16);
            t.setOnClickListener(v -> open(SETUP));
            col.addView(t, Look.wide(this, 8));
        }
        for (int type : Tracker.ORDER) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(64));
            TextView harf = Look.text(this, HARF[type], 28, GREEN, true);
            harf.setGravity(Gravity.CENTER);
            harf.setLineSpacing(0, 1);
            harf.setPadding(0, dp(4), 0, dp(10));
            harf.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.addView(harf, Look.lp(dp(44), w, 0));
            LinearLayout txt = Look.column(this);
            txt.addView(Look.text(this, SHORT[type], 17, GREEN, true));
            TextView s = Look.text(this, Notifier.summary(this, type), 15, SOFT, false);
            s.setSingleLine(true);
            s.setEllipsize(android.text.TextUtils.TruncateAt.END);
            txt.addView(s);
            LinearLayout.LayoutParams tp = Look.lp(0, w, 1);
            tp.leftMargin = dp(14);
            row.addView(txt, tp);
            if (Tracker.isRead(this, type)) {
                TextView tick = Look.text(this, "✓", 16, GREEN, true);
                tick.setGravity(Gravity.CENTER);
                tick.setLineSpacing(0, 1);
                tick.setContentDescription("okundu");
                android.graphics.drawable.GradientDrawable o = new android.graphics.drawable.GradientDrawable();
                o.setShape(android.graphics.drawable.GradientDrawable.OVAL);
                o.setColor(GOLD);
                tick.setBackground(o);
                LinearLayout.LayoutParams kp = Look.lp(dp(28), dp(28), 0);
                kp.leftMargin = dp(12);
                row.addView(tick, kp);
            }
            pressable(row, v -> open(type));
            col.addView(row);
        }
        TextView track = Look.button(this, "Takibi gör", GREEN, PAPER);
        track.setTextSize(17);
        track.setOnClickListener(v -> open(TRACK));
        col.addView(track, Look.wide(this, 8));
        return sc;
    }

    // --- Takip: okudu / okumadi ---

    private View track() {
        ScrollView sc = new ScrollView(this);
        long today = LocalDate.now().toEpochDay(), first = Math.max(Tracker.firstDay(this), today - Tracker.HISTORY + 1);

        int quranDays = 0;
        for (long d = first; d <= today; d++) if (Tracker.isRead(this, d, Slots.QURAN)) quranDays++;
        long total = Math.max(1, today - first + 1);
        LinearLayout col = page(sc, "Takip", total == 1 ? "Takip bugün başladı." : "Son " + total + " günün " + quranDays + " gününde Kur'an okundu.", null);

        col.addView(Look.text(this, "Bugün", 18, GREEN, true), Look.wide(this, 4));
        for (int t : Tracker.ORDER) {
            boolean read = Tracker.isRead(this, t);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(44));
            row.addView(Look.text(this, SHORT[t], 17, INK, false), Look.lp(0, LayoutParams.WRAP_CONTENT, 1));
            row.addView(Look.text(this, read ? "✓ Okudu" : Tracker.due(this, t) ? "Okumadı" : "Vakti gelmedi", 17, read ? GREEN : SOFT, read));
            col.addView(row);
        }
        for (long d = today - 1; d >= first; d--) {
            line(col, 16);
            col.addView(Look.text(this, LocalDate.ofEpochDay(d).format(DateTimeFormatter.ofPattern("d MMMM EEEE", new Locale("tr"))), 18, GREEN, true), Look.wide(this, 16));
            StringBuilder yes = new StringBuilder(), no = new StringBuilder();
            for (int t : Tracker.ORDER) {
                StringBuilder to = Tracker.isRead(this, d, t) ? yes : no;
                to.append(to.length() == 0 ? "" : ", ").append(SHORT[t]);
            }
            if (yes.length() > 0) col.addView(Look.text(this, "✓ Okudu: " + yes, 16, INK, false), Look.wide(this, 6));
            if (no.length() > 0) col.addView(Look.text(this, "Okumadı: " + no, 16, SOFT, false), Look.wide(this, 4));
        }
        col.addView(Look.text(this, "Cevaplanmayanlar okumadı sayılır.", 15, SOFT, false), Look.wide(this, 28));
        return sc;
    }

    // --- Kur'an: bugunun sayfasi ---

    private View quran() {
        int no = Tracker.page(this);
        ScrollView sc = new ScrollView(this);
        LinearLayout col = page(sc, "Kur'an", Quran.label(this, no), HARF[Slots.QURAN]);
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
        if (Tracker.isRead(this, Slots.QURAN)) {
            TextView done = Look.text(this, "✓ Bugün okudun. Sonraki sayfa yarın gelecek.", 17, GREEN, true);
            col.addView(done, Look.wide(this, 24));
        } else {
            TextView ok = Look.button(this, "Okudum", GREEN, PAPER);
            ok.setOnClickListener(v -> {
                Tracker.markRead(this, Slots.QURAN);
                int u = Slots.unread(this);
                if (u < 0) { Slots.cancelRetry(this); Notifier.cancel(this); }
                open(HOME);
            });
            col.addView(ok, Look.wide(this, 24));
        }
        return sc;
    }

    // --- Detay ---

    private View detail(int type) {
        JSONObject day = Content.today(this);
        ScrollView sc = new ScrollView(this);
        if (type == Slots.WORDS) {
            LinearLayout col = page(sc, "Kelimeler", "Bugünün 5 kelimesi", HARF[type]);
            JSONArray ws = day.optJSONArray("words");
            for (int i = 0; i < ws.length(); i++) {
                if (i > 0) line(col, 20);
                word(col, ws.optJSONObject(i));
            }
            return sc;
        }
        JSONObject o = day.optJSONObject(new String[]{"ayet", "", "hadis", "soz", "tavsiye"}[type]);
        String title = o.optString("title");
        LinearLayout col = page(sc, title.isEmpty() ? Notifier.title(type) : title, o.has("ref") ? o.optString("ref") : Notifier.title(type), HARF[type]);
        if (o.has("arabic")) col.addView(Look.arabicText(this, o.optString("arabic"), 27, INK), Look.wide(this, 0));
        TextView main = Look.text(this, o.optString("text"), 20, INK, false);
        main.setLineSpacing(0, 1.3f);
        col.addView(main, Look.wide(this, 16));
        line(col, 24);
        if (type == Slots.AYET) {
            section(col, "Tefsir", paras(o, "tefsir"));
            section(col, "Üzerinde düşün", o.optString("dusun"));
            section(col, "Kaynaklar", o.optString("source"));
        } else if (type == Slots.HADIS) {
            section(col, "Yorum", paras(o, "yorum"));
            section(col, "Bugün uygula", o.optString("uygula"));
        } else if (type == Slots.SOZ) {
            section(col, "Anlamı", o.optString("anlam"));
            section(col, "Bugün için", o.optString("hayat"));
        } else {
            section(col, "Ön hazırlık", list(o, "hazirlik", false));
            section(col, "Adım adım", list(o, "adimlar", true));
            section(col, "Neden işe yarar", o.optString("neden"));
            section(col, "Küçük bir ipucu", o.optString("ipucu"));
        }
        return sc;
    }

    private View back() {
        TextView b = Look.text(this, "‹ Bugün", 17, GOLD, true);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setMinHeight(dp(48));
        b.setMinWidth(dp(96));
        pressable(b, v -> open(HOME));
        b.setLayoutParams(Look.lp(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, 0));
        return b;
    }

    private void word(LinearLayout to, JSONObject w) {
        to.addView(Look.text(this, w.optString("en"), 24, GREEN, true), Look.wide(this, 20));
        to.addView(Look.text(this, w.optString("tr"), 19, INK, false), Look.wide(this, 2));
        to.addView(Look.text(this, "okunuşu: " + w.optString("oku") + " (" + w.optString("tur") + ")", 15, SOFT, false), Look.wide(this, 2));
        JSONArray s = w.optJSONArray("s");
        for (int i = 0; i < s.length(); i++) {
            to.addView(Look.text(this, s.optJSONObject(i).optString("en"), 17, INK, true), Look.wide(this, 14));
            to.addView(Look.text(this, s.optJSONObject(i).optString("tr"), 16, SOFT, false), Look.wide(this, 2));
        }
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
        int ink = GREEN;
        ScrollView sc = new ScrollView(this);
        LinearLayout col = page(sc, "Ayarlar", "İzinler, saatler ve deneme", null);

        col.addView(Look.text(this, "Tam ekran için izinler", 20, ink, true), Look.wide(this, 4));
        Uri pkg = Uri.parse("package:" + getPackageName());
        perm(col, "Bildirim gönderme", "Bilgilerin vaktinde gelmesi için.", okNotify(), v -> {
            if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
            else startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
        });
        perm(col, "Diğer uygulamaların üzerinde gösterme", "Telefonu kullanırken de ekranı kaplaması için.", okOverlay(),
                v -> startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkg)));
        if (Build.VERSION.SDK_INT >= 34) perm(col, "Tam ekran bildirim", "Ekran kilitliyken açılması için.", okFull(),
                v -> startActivity(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, pkg)));
        if (Build.VERSION.SDK_INT >= 31) perm(col, "Tam saatinde çalışma", "Seçtiğin dakikada gelmesi için.", okExact(),
                v -> startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkg)));
        if (!getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName()))
            perm(col, "Pil kısıtlaması (isteğe bağlı)", "Bildirimler gecikirse listeden bu uygulamayı kısıtlamasız yap.", false,
                v -> startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)));

        col.addView(Look.text(this, "Saatler", 20, ink, true), Look.wide(this, 36));
        for (int t = 0; t < 5; t++) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(Look.text(this, Slots.NAMES[t], 17, INK, false), Look.lp(0, LayoutParams.WRAP_CONTENT, 1));
            for (int r = 0; r < 2; r++) row.addView(time(t * 2 + r, ink), Look.lp(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, 0));
            col.addView(row, Look.wide(this, 4));
        }

        col.addView(Look.text(this, "“Okudun mu?” soruları", 17, INK, true), Look.wide(this, 20));
        for (int i = Slots.FIRST_ASK; i < Slots.COUNT; i++) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(Look.text(this, (i - Slots.FIRST_ASK + 1) + ". soru", 17, INK, false), Look.lp(0, LayoutParams.WRAP_CONTENT, 1));
            row.addView(time(i, ink), Look.lp(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, 0));
            col.addView(row, Look.wide(this, 4));
        }

        col.addView(Look.text(this, "Şimdi dene", 20, ink, true), Look.wide(this, 36));
        col.addView(Look.text(this, "Seçtiğin bilgi 10 saniye sonra gelir. Bu sürede ekranı kilitleyebilir ya da başka bir uygulamaya geçebilirsin.", 16, SOFT, false), Look.wide(this, 4));
        for (int t = 0; t < 6; t++) {
            final int slot = t * 2; // 5 * 2 = ilk soru
            if (t > 0) line(col, 0);
            TextView b = Look.text(this, t == 5 ? "Okudun mu? sorusu" : Slots.NAMES[t], 17, GREEN, true);
            b.setGravity(Gravity.CENTER_VERTICAL);
            b.setMinHeight(dp(52));
            pressable(b, v -> {
                if (slot >= Slots.FIRST_ASK && Tracker.toAsk(this) < 0) {
                    android.widget.Toast.makeText(this, "Bugün hepsi okundu, sorulacak bir şey yok", android.widget.Toast.LENGTH_SHORT).show();
                    return;
                }
                Slots.test(this, slot);
                android.widget.Toast.makeText(this, "10 saniye sonra gelecek", android.widget.Toast.LENGTH_SHORT).show();
            });
            col.addView(b, Look.wide(this, t == 0 ? 8 : 0));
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
            t.setPadding(dp(20), 0, dp(8), 0);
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

    private View time(int slot, int ink) {
        TextView t = Look.button(this, Slots.label(this, slot), 0, ink);
        t.setPadding(dp(12), 0, dp(12), 0);
        t.setMinHeight(dp(48));
        t.setOnClickListener(v -> {
            int m = Slots.minutes(this, slot);
            new TimePickerDialog(this, (p, h, mi) -> { Slots.setMinutes(this, slot, h * 60 + mi); t.setText(Slots.label(this, slot)); }, m / 60, m % 60, true).show();
        });
        return t;
    }
}
