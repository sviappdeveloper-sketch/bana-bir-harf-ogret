package com.sviapp.birharfogret;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

/** Gunluk 10 bilgi (5 tur x 2, slot = tur * 2 + 0/1) ve 5 "Okudun mu?" sorusu (slot 10-14). */
final class Slots {
    static final int AYET = 0, WORDS = 1, HADIS = 2, SOZ = 3, TAVSIYE = 4, QURAN = 5, ASK = 6, HABIT = 7, RARE = 8, BOOK = 9;
    static final int FIRST_ASK = 10, FIRST_HABIT = 15, RARE_SLOT = 18, BOOK_SLOT = 20, EXTRA = 30, COUNT = 54, RETRY = 100;
    /** Tekrarlanan bilgi turleri; EXTRA sonrasindaki slotlar ek takimlardir: EXTRA + (takim - 1) * 12 + sira * 2 + tekrar. */
    private static final int[] INFO = {AYET, WORDS, HADIS, SOZ, TAVSIYE, RARE};
    private static final int[] MORE = {500, 1040, 620, 1130, 770, 1190, 830, 1280, 920, 1330, 680, 1150,
            520, 1060, 640, 1090, 790, 1215, 850, 1305, 940, 1340, 700, 1180};
    private static final int[] DEFAULTS = {480, 1020, 600, 1110, 720, 1200, 810, 1260, 900, 1320, 540, 750, 960, 1140, 1290, 1080, 1080, 1080, 660, 1170, 1230};

    static int type(int slot) {
        if (slot >= EXTRA) return INFO[(slot - EXTRA) % 12 / 2];
        if (slot >= BOOK_SLOT) return BOOK;
        if (slot >= RARE_SLOT) return RARE;
        return slot >= FIRST_HABIT ? HABIT : slot >= FIRST_ASK ? ASK : slot / 2;
    }

    /** Ekrana gelip okunan bilgi mi? (Soru, aliskanlik ya da kitap daveti degil.) */
    static boolean info(int type) { return type < QURAN || type == RARE; }

    /** Bir turun gun icindeki ilk vakti. */
    static int first(int type) { return type == QURAN ? FIRST_ASK : type == RARE ? RARE_SLOT : type == BOOK ? BOOK_SLOT : type * 2; }

    /** Bilginin kacinci takimi: 0, 1, 2. */
    static int set(int slot) { return slot >= EXTRA ? (slot - EXTRA) / 12 + 1 : 0; }

    static boolean again(int slot) { return info(type(slot)) && slot % 2 == 1; }

    /** Turun k. takiminin ilk vakti. */
    static int first(int type, int k) {
        if (k == 0) return first(type);
        int at = 0;
        while (INFO[at] != type) at++;
        return EXTRA + (k - 1) * 12 + at * 2;
    }

    /** Gunluk miktar: 1, 2 ya da 3 kat. */
    static int level(Context c) { return prefs(c).getInt("level", 1); }

    static boolean repeats(Context c) { return prefs(c).getBoolean("repeats", true); }

    static void setLevel(Context c, int level, boolean repeats) {
        Content.position(c); // bugunun yeri eski miktarla belli olsun
        prefs(c).edit().putInt("level", level).putBoolean("repeats", repeats).putInt("lvl" + today(), level).commit();
        scheduleAll(c);
    }

    /** Gunde gelen tam ekran sayisi (aliskanliklar haric). */
    static int daily(int level, boolean repeats) { return INFO.length * level * (repeats ? 2 : 1) + (FIRST_HABIT - FIRST_ASK) + 1; }

    /** Bu slot su anki ayarla kullaniliyor mu? */
    static boolean active(Context c, int slot) {
        if (slot > BOOK_SLOT && slot < EXTRA) return false;
        if (type(slot) == HABIT) return Habits.name(c, slot - FIRST_HABIT) != null;
        return set(slot) < level(c) && (repeats(c) || !again(slot));
    }

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("app", Context.MODE_PRIVATE); }

    static long startDay(Context c) {
        SharedPreferences p = prefs(c);
        if (!p.contains("start")) p.edit().putLong("start", LocalDate.now().toEpochDay()).commit();
        return p.getLong("start", 0);
    }

    static int minutes(Context c, int slot) { return prefs(c).getInt("t" + slot, slot >= EXTRA ? MORE[slot - EXTRA] : DEFAULTS[slot]); }

    static void setMinutes(Context c, int slot, int m) {
        prefs(c).edit().putInt("t" + slot, m).apply();
        schedule(c, slot);
    }

    static String label(Context c, int slot) {
        int m = minutes(c, slot);
        return String.format(java.util.Locale.ROOT, "%02d.%02d", m / 60, m % 60);
    }

    static void scheduleAll(Context c) {
        startDay(c);
        for (int i = 0; i < COUNT; i++) if (i <= BOOK_SLOT || i >= EXTRA) schedule(c, i);
    }

    static void schedule(Context c, int slot) {
        if (!active(c, slot)) {
            c.getSystemService(AlarmManager.class).cancel(pending(c, slot, slot));
            return;
        }
        int m = minutes(c, slot);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime at = LocalDateTime.of(LocalDate.now(), LocalTime.of(m / 60, m % 60));
        if (!at.isAfter(now)) at = at.plusDays(1);
        set(c, slot, slot, at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
    }

    /** Okunmadan kapatilan bildirimi birkac dakika sonra yeniden acar. */
    static void retry(Context c, int slot, int minutes) {
        set(c, RETRY, slot, System.currentTimeMillis() + minutes * 60000L);
    }

    /** Ayarlardaki deneme: okunmamis yapip 10 saniye sonra acar. */
    static void test(Context c, int slot) {
        set(c, RETRY + 1, slot, System.currentTimeMillis() + 10000);
    }

    static void cancelRetry(Context c) {
        c.getSystemService(AlarmManager.class).cancel(pending(c, RETRY, 0));
    }

    private static PendingIntent pending(Context c, int request, int slot) {
        Intent i = new Intent(c, AlarmReceiver.class).putExtra("slot", slot).putExtra("retry", request == RETRY);
        return PendingIntent.getBroadcast(c, request, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void set(Context c, int request, int slot, long at) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        PendingIntent p = pending(c, request, slot);
        if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms())
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
        else
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
    }

    // --- Okunmayi ya da cevabi bekleyen ekran ---

    private static long today() { return LocalDate.now().toEpochDay(); }

    private static String key(int slot) {
        int t = type(slot);
        return t == HABIT ? "wait" + slot : t == ASK ? "ask" : t == BOOK ? "book" : "unread";
    }

    static void setUnread(Context c, int slot) {
        String k = key(slot);
        prefs(c).edit().putInt(k, slot).putLong(k + "Day", today()).commit();
    }

    /** Bekleyen slot ya da -1. Once okunmamis bilgi, sonra soru. Dunden kalan gosterilmez. */
    static int unread(Context c) {
        SharedPreferences p = prefs(c);
        if (p.getLong("unreadDay", -1) == today() && p.contains("unread") && set(p.getInt("unread", 0)) < level(c)) return p.getInt("unread", -1);
        for (int i = 0; i < Habits.MAX; i++) {
            String k = key(FIRST_HABIT + i);
            if (p.getLong(k + "Day", -1) == today() && Habits.name(c, i) != null && !Habits.done(c, i)) return FIRST_HABIT + i;
        }
        if (p.getLong("bookDay", -1) == today() && p.contains("book") && !Tracker.isRead(c, BOOK)) return BOOK_SLOT;
        if (p.getLong("askDay", -1) == today() && p.contains("ask") && Tracker.toAsk(c) >= 0) return p.getInt("ask", -1);
        return -1;
    }

    /** Ekrandaki bekleyeni kapatir; baska bekleyen yoksa bildirimi de kaldirir. */
    static void clear(Context c, int slot) {
        String k = key(slot);
        prefs(c).edit().remove(k).remove(k + "Day").commit();
        if (unread(c) < 0) { cancelRetry(c); Notifier.cancel(c); }
    }

    private Slots() {}
}
