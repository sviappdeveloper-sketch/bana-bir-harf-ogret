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
    private static final int NAVY = 0xFF16245C, INK = 0xFF1B1B24, SOFT = 0xFF5C5C68, LINE = 0xFFE3E4EA, PAPER = 0xFFFFFFFF;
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
        View v = underBar(page == HOME ? home() : page == SETUP ? setup() : detail(page));
        setContentView(v);
        Look.edgeToEdge(this, v, true, (t, b) -> { if (t != top || b != bottom) { top = t; bottom = b; v.post(this::render); } });
    }

    /** Kayan icerik saatin altindan gecmesin diye durum cubugunun arkasina renk koyar. */
    private View underBar(View content) {
        android.widget.FrameLayout f = new android.widget.FrameLayout(this);
        f.addView(content);
        View strip = new View(this);
        strip.setBackgroundColor(PAPER);
        f.addView(strip, new android.widget.FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, top));
        return f;
    }

    // --- Ana ekran: sade liste ---

    private LinearLayout page(ScrollView sc) {
        sc.setBackgroundColor(PAPER);
        LinearLayout col = Look.column(this);
        col.setPadding(dp(24), top + dp(8), dp(24), bottom + dp(40));
        sc.addView(col);
        return col;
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
        int w = LayoutParams.WRAP_CONTENT;
        ScrollView sc = new ScrollView(this);
        LinearLayout col = page(sc);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout names = Look.column(this);
        names.addView(Look.text(this, "Bana Bir Harf Öğret", 20, NAVY, true));
        names.addView(Look.text(this, LocalDate.now().format(DateTimeFormatter.ofPattern("d MMMM EEEE", new Locale("tr"))), 15, SOFT, false));
        head.addView(names, Look.lp(0, w, 1));
        android.widget.ImageView gear = new android.widget.ImageView(this);
        gear.setImageResource(R.drawable.ic_gear);
        gear.setScaleType(android.widget.ImageView.ScaleType.CENTER);
        gear.setContentDescription("Ayarlar");
        pressable(gear, v -> open(SETUP));
        LinearLayout.LayoutParams gp = Look.lp(dp(48), dp(48), 0);
        gp.rightMargin = -dp(12);
        head.addView(gear, gp);
        col.addView(head, Look.wide(this, 8));

        if (missing() > 0) {
            TextView t = Look.text(this, "Hatırlatmalar için " + missing() + " izin eksik. Açmak için dokun.", 16, NAVY, true);
            t.setGravity(Gravity.CENTER_VERTICAL);
            t.setMinHeight(dp(48));
            pressable(t, v -> open(SETUP));
            col.addView(t, Look.wide(this, 12));
        }

        String[] names5 = {"Ayet", "Kelimeler", "Hadis", "Söz", "Tavsiye"};
        for (int t = 0; t < 5; t++) {
            final int type = t;
            if (t == 0) { View gap = new View(this); col.addView(gap, Look.lp(1, dp(16), 0)); } else line(col, 0);
            LinearLayout row = Look.column(this);
            row.setPadding(0, dp(18), 0, dp(18));
            row.addView(Look.text(this, names5[t], 18, NAVY, true));
            TextView s = Look.text(this, Notifier.summary(this, t), 16, SOFT, false);
            s.setSingleLine(true);
            s.setEllipsize(android.text.TextUtils.TruncateAt.END);
            row.addView(s, Look.wide(this, 4));
            pressable(row, v -> open(type));
            col.addView(row);
        }
        return sc;
    }

    // --- Detay ---

    private View detail(int type) {
        JSONObject day = Content.today(this);
        ScrollView sc = new ScrollView(this);
        LinearLayout col = page(sc);
        col.addView(back());

        if (type == Slots.WORDS) {
            col.addView(Look.text(this, "Kelimeler", 26, NAVY, true), Look.wide(this, 8));
            JSONArray ws = day.optJSONArray("words");
            for (int i = 0; i < ws.length(); i++) {
                if (i > 0) line(col, 20);
                word(col, ws.optJSONObject(i));
            }
            return sc;
        }
        JSONObject o = day.optJSONObject(new String[]{"ayet", "", "hadis", "soz", "tavsiye"}[type]);
        String title = o.optString("title");
        col.addView(Look.text(this, title.isEmpty() ? Notifier.title(type) : title, 26, NAVY, true), Look.wide(this, 8));
        if (o.has("arabic")) col.addView(Look.arabicText(this, o.optString("arabic"), 27, INK), Look.wide(this, 16));
        TextView main = Look.text(this, o.optString("text"), 20, INK, false);
        main.setLineSpacing(0, 1.3f);
        col.addView(main, Look.wide(this, 16));
        if (o.has("ref")) col.addView(Look.text(this, o.optString("ref"), 15, SOFT, false), Look.wide(this, 8));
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
        TextView b = Look.text(this, "‹ Bugün", 17, NAVY, true);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setMinHeight(dp(48));
        b.setMinWidth(dp(96));
        pressable(b, v -> open(HOME));
        b.setLayoutParams(Look.lp(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, 0));
        return b;
    }

    private void word(LinearLayout to, JSONObject w) {
        to.addView(Look.text(this, w.optString("en"), 24, NAVY, true), Look.wide(this, 20));
        to.addView(Look.text(this, w.optString("tr"), 19, INK, false), Look.wide(this, 2));
        to.addView(Look.text(this, "okunuşu: " + w.optString("oku") + " (" + w.optString("tur") + ")", 15, SOFT, false), Look.wide(this, 2));
        JSONArray s = w.optJSONArray("s");
        for (int i = 0; i < s.length(); i++) {
            to.addView(Look.text(this, s.optJSONObject(i).optString("en"), 17, INK, true), Look.wide(this, 14));
            to.addView(Look.text(this, s.optJSONObject(i).optString("tr"), 16, SOFT, false), Look.wide(this, 2));
        }
    }

    private void section(LinearLayout to, String title, String text) {
        to.addView(Look.text(this, title, 18, NAVY, true), Look.wide(this, 24));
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
        int ink = NAVY;
        ScrollView sc = new ScrollView(this);
        LinearLayout col = page(sc);
        col.addView(back());
        col.addView(Look.text(this, "Ayarlar", 26, ink, true), Look.wide(this, 8));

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
            if (t > 0) line(col, 0);
            TextView b = Look.text(this, Slots.NAMES[t], 17, NAVY, true);
            b.setGravity(Gravity.CENTER_VERTICAL);
            b.setMinHeight(dp(52));
            pressable(b, v -> {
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
            TextView b = Look.button(this, "Aç", NAVY, PAPER);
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
