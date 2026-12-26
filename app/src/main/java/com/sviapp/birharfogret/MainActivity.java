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
    private static final int HOME = -1, SETUP = -2;
    private static final int INK = 0xFF1B1B24, SOFT = 0xFF55555F, PAPER = 0xFFFFFFFF;
    private int page = HOME, top, bottom;
    private long shownDay;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (b != null) page = b.getInt("page", HOME);
        else page = getIntent().getIntExtra("detail", HOME);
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
        else if (page == HOME || page == SETUP) render();
        int u = Slots.unread(this);
        if (u >= 0 && !getIntent().hasExtra("detail")) startActivity(Notifier.screen(this, u));
        getIntent().removeExtra("detail");
    }

    @Override public void onRequestPermissionsResult(int r, String[] p, int[] g) {
        if (g.length > 0 && g[0] != 0 && !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))
            startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
        render();
    }

    @SuppressWarnings("deprecation") @Override public void onBackPressed() {
        if (page == HOME) super.onBackPressed(); else open(HOME);
    }

    private void open(int p) { page = p; render(); }

    private int dp(float v) { return Look.dp(this, v); }

    private void render() {
        shownDay = LocalDate.now().toEpochDay();
        View v = page == HOME ? home() : page == SETUP ? underBar(setup(), PAPER) : underBar(detail(page), Look.BG[page]);
        setContentView(v);
        Look.edgeToEdge(this, v, page == SETUP || page == HOME, (t, b) -> { if (t != top || b != bottom) { top = t; bottom = b; v.post(this::render); } });
    }

    /** Kayan icerik saatin altindan gecmesin diye durum cubugunun arkasina renk koyar. */
    private View underBar(View content, int color) {
        android.widget.FrameLayout f = new android.widget.FrameLayout(this);
        f.addView(content);
        View strip = new View(this);
        strip.setBackgroundColor(color);
        f.addView(strip, new android.widget.FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, top));
        return f;
    }

    // --- Ana ekran: ekrani bastan sona dolduran bes renk bandi ---

    private View home() {
        int m = LayoutParams.MATCH_PARENT, w = LayoutParams.WRAP_CONTENT;
        LinearLayout col = Look.column(this);
        col.setBackgroundColor(Look.BG[Slots.TAVSIYE]);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setBackgroundColor(Look.FG[Slots.WORDS]);
        head.setPadding(dp(24), top + dp(14), dp(12), dp(14));
        LinearLayout names = Look.column(this);
        names.addView(Look.text(this, "Bana Bir Harf Öğret", 22, Look.BG[Slots.WORDS], true));
        names.addView(Look.text(this, LocalDate.now().format(DateTimeFormatter.ofPattern("d MMMM EEEE", new Locale("tr"))), 15, Look.BG[Slots.WORDS], false));
        head.addView(names, Look.lp(0, w, 1));
        int missing = missing();
        TextView set = Look.button(this, missing > 0 ? missing + " izin eksik" : "Ayarlar", missing > 0 ? Look.BG[Slots.WORDS] : 0,
                missing > 0 ? Look.FG[Slots.WORDS] : Look.BG[Slots.WORDS]);
        set.setTextSize(15);
        set.setMinHeight(dp(48));
        set.setOnClickListener(v -> open(SETUP));
        head.addView(set, Look.lp(w, w, 0));
        col.addView(head, Look.lp(m, w, 0));

        for (int t = 0; t < 5; t++) {
            final int type = t;
            LinearLayout band = Look.column(this);
            band.setGravity(Gravity.CENTER_VERTICAL);
            band.setBackgroundColor(Look.BG[t]);
            band.setPadding(dp(24), dp(10), dp(24), dp(10) + (t == 4 ? bottom : 0));
            LinearLayout line = new LinearLayout(this);
            line.addView(Look.text(this, Slots.NAMES[t], 15, Look.FG[t], true), Look.lp(0, w, 1));
            line.addView(Look.text(this, Slots.label(this, t * 2) + " ve " + Slots.label(this, t * 2 + 1), 15, Look.FG[t], false));
            band.addView(line, Look.lp(m, w, 0));
            TextView s = Look.text(this, Notifier.summary(this, t), 20, Look.FG[t], true);
            s.setMaxLines(3);
            s.setEllipsize(android.text.TextUtils.TruncateAt.END);
            band.addView(s, Look.wide(this, 4));
            band.setClickable(true);
            band.setFocusable(true);
            band.setOnClickListener(v -> open(type));
            col.addView(band, Look.lp(m, 0, 1));
        }
        return col;
    }

    // --- Detay ---

    private View detail(int type) {
        JSONObject day = Content.today(this);
        int bg = Look.BG[type], fg = Look.FG[type];
        ScrollView sc = new ScrollView(this);
        sc.setFillViewport(true);
        sc.setBackgroundColor(PAPER);
        LinearLayout col = Look.column(this);
        LinearLayout hero = Look.column(this);
        hero.setBackgroundColor(bg);
        hero.setPadding(dp(24), top + dp(8), dp(24), dp(28));
        hero.addView(back(fg));
        LinearLayout body = Look.column(this);
        body.setPadding(dp(24), dp(8), dp(24), bottom + dp(40));

        if (type == Slots.WORDS) {
            hero.addView(Look.text(this, "Bugünün 5 kelimesi", 30, fg, true), Look.wide(this, 8));
            JSONArray ws = day.optJSONArray("words");
            for (int i = 0; i < ws.length(); i++) body.addView(wordCard(ws.optJSONObject(i), Look.PAIRS[i]), Look.wide(this, 20));
        } else {
            String key = new String[]{"ayet", "", "hadis", "soz", "tavsiye"}[type];
            JSONObject o = day.optJSONObject(key);
            String title = o.optString("title");
            hero.addView(Look.text(this, title.isEmpty() ? Notifier.title(type) : title, 30, fg, true), Look.wide(this, 8));
            if (o.has("arabic")) hero.addView(Look.arabicText(this, o.optString("arabic"), 28, fg), Look.wide(this, 16));
            hero.addView(Look.text(this, o.optString("text"), 20, fg, false), Look.wide(this, 16));
            if (o.has("ref")) hero.addView(Look.text(this, o.optString("ref"), 15, fg, true), Look.wide(this, 12));
            if (type == Slots.AYET) {
                section(body, "Tefsir", bg, paras(o, "tefsir"));
                section(body, "Üzerinde düşün", bg, o.optString("dusun"));
                section(body, "Kaynaklar", bg, o.optString("source"));
            } else if (type == Slots.HADIS) {
                section(body, "Yorum", bg, paras(o, "yorum"));
                section(body, "Bugün uygula", bg, o.optString("uygula"));
            } else if (type == Slots.SOZ) {
                section(body, "Anlamı", bg, o.optString("anlam"));
                section(body, "Bugün için", bg, o.optString("hayat"));
            } else {
                section(body, "Ön hazırlık", bg, list(o, "hazirlik", false));
                section(body, "Adım adım", bg, list(o, "adimlar", true));
                section(body, "Neden işe yarar", bg, o.optString("neden"));
                section(body, "Küçük bir ipucu", bg, o.optString("ipucu"));
            }
        }
        col.addView(hero);
        col.addView(body);
        sc.addView(col);
        return sc;
    }

    private View back(int color) {
        TextView b = Look.text(this, "‹ Bugün", 17, color, true);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setMinHeight(dp(48));
        b.setMinWidth(dp(96));
        b.setOnClickListener(v -> open(HOME));
        b.setLayoutParams(Look.lp(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, 0));
        return b;
    }

    private View wordCard(JSONObject w, int[] pair) {
        LinearLayout card = Look.column(this);
        LinearLayout up = Look.column(this), down = Look.column(this);
        up.setBackgroundColor(pair[0]);
        up.setPadding(dp(20), dp(16), dp(20), dp(14));
        up.addView(Look.text(this, w.optString("en"), 30, pair[1], true));
        up.addView(Look.text(this, "okunuşu: " + w.optString("oku") + "  (" + w.optString("tur") + ")", 16, pair[1], false));
        down.setBackgroundColor(pair[1]);
        down.setPadding(dp(20), dp(12), dp(20), dp(14));
        down.addView(Look.text(this, w.optString("tr"), 24, pair[0], true));
        card.addView(up);
        card.addView(down);
        JSONArray s = w.optJSONArray("s");
        for (int i = 0; i < s.length(); i++) {
            card.addView(Look.text(this, s.optJSONObject(i).optString("en"), 18, INK, true), Look.wide(this, 14));
            card.addView(Look.text(this, s.optJSONObject(i).optString("tr"), 17, SOFT, false), Look.wide(this, 2));
        }
        return card;
    }

    private void section(LinearLayout to, String title, int color, String text) {
        to.addView(Look.text(this, title, 20, color, true), Look.wide(this, 24));
        TextView t = Look.text(this, text, 18, INK, false);
        t.setLineSpacing(0, 1.3f);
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
        int ink = Look.BG[Slots.WORDS], sun = Look.FG[Slots.WORDS];
        ScrollView sc = new ScrollView(this);
        sc.setBackgroundColor(PAPER);
        LinearLayout col = Look.column(this);
        col.setPadding(dp(24), top + dp(8), dp(24), bottom + dp(40));
        col.addView(back(ink));
        col.addView(Look.text(this, "Ayarlar", 30, ink, true), Look.wide(this, 8));

        col.addView(Look.text(this, "Tam ekran için izinler", 20, ink, true), Look.wide(this, 24));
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

        col.addView(Look.text(this, "Şimdi dene", 20, ink, true), Look.wide(this, 36));
        col.addView(Look.text(this, "Seçtiğin bilgi 10 saniye sonra gelir. Bu sürede ekranı kilitleyebilir ya da başka bir uygulamaya geçebilirsin.", 16, SOFT, false), Look.wide(this, 4));
        for (int t = 0; t < 5; t++) {
            final int slot = t * 2;
            TextView b = Look.button(this, Slots.NAMES[t], Look.BG[t], Look.FG[t]);
            b.setOnClickListener(v -> {
                Slots.test(this, slot);
                android.widget.Toast.makeText(this, "10 saniye sonra gelecek", android.widget.Toast.LENGTH_SHORT).show();
            });
            col.addView(b, Look.wide(this, 10));
        }
        sc.addView(col);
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
            TextView t = Look.text(this, "Açık", 16, Look.BG[Slots.AYET], true);
            t.setPadding(dp(20), 0, dp(8), 0);
            row.addView(t);
        } else {
            TextView b = Look.button(this, "Aç", Look.BG[Slots.WORDS], Look.FG[Slots.WORDS]);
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
