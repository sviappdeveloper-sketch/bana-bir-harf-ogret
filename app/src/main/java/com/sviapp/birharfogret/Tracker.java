package com.sviapp.birharfogret;

import android.content.Context;
import android.content.SharedPreferences;
import java.time.LocalDate;
import java.time.LocalTime;

/** Gun gun okudu / okumadi kaydi ve Kur'an'da kalinan sayfa. Kaydi olmayan her sey "okumadi" sayilir. */
final class Tracker {
    static final int PAGES = 604, HISTORY = 30;
    static final int[] ORDER = {Slots.QURAN, Slots.AYET, Slots.WORDS, Slots.RARE, Slots.HADIS, Slots.SOZ, Slots.TAVSIYE};

    private static long today() { return LocalDate.now().toEpochDay(); }

    private static int mask(Context c, long day) { return Slots.prefs(c).getInt("log" + day, 0); }

    /** Kayittaki bit: ilk takim turun kendisi, ekler 10'dan sonra. */
    private static int bit(int type, int k) {
        if (k == 0) return type;
        if (type == Slots.QURAN) return 21 + k;
        return 10 + (k - 1) * 6 + (type == Slots.RARE ? 5 : type);
    }

    static int level(Context c, long day) { return day == today() ? Slots.level(c) : Slots.prefs(c).getInt("lvl" + day, 1); }

    private static int sets(Context c, long day, int type) { return type == Slots.BOOK ? 1 : level(c, day); }

    /** O gun bu turden kac tanesi okundu? */
    static int parts(Context c, long day, int type) {
        int n = 0, m = mask(c, day);
        for (int k = 0; k < sets(c, day, type); k++) if ((m & 1 << bit(type, k)) != 0) n++;
        return n;
    }

    static int parts(Context c, int type) { return parts(c, today(), type); }

    static boolean isRead(Context c, long day, int type) { return parts(c, day, type) == sets(c, day, type); }

    static boolean isRead(Context c, int type) { return isRead(c, today(), type); }

    /** Siradaki okunmamis takim; hepsi okunduysa sonuncusu. */
    static int next(Context c, int type) {
        int n = sets(c, today(), type), m = mask(c, today());
        for (int k = 0; k < n; k++) if ((m & 1 << bit(type, k)) == 0) return k;
        return n - 1;
    }

    static void markPart(Context c, int type, int k) { mark(c, type, 1 << bit(type, k)); }

    static void markRead(Context c, int type) {
        int bits = 0;
        for (int k = 0; k < sets(c, today(), type); k++) bits |= 1 << bit(type, k);
        mark(c, type, bits);
    }

    private static void mark(Context c, int type, int bits) {
        page(c); // gerekiyorsa once dunku sayfadan ilerle
        Slots.prefs(c).edit().putInt("log" + today(), mask(c, today()) | bits).commit();
        if (type == Slots.QURAN) Slots.prefs(c).edit().putLong("pageRead", today()).putInt("pageCount", parts(c, type)).commit();
    }

    static int countToday(Context c) { return count(c, today()); }

    private static int count(Context c, long day) {
        int n = 0;
        for (int t : ORDER) n += parts(c, day, t);
        return n;
    }

    static int goal(Context c) { return ORDER.length * Slots.level(c); }

    /** Son 7 gunun kacinda her sey okundu? (Bugun sayilmaz.) */
    static int fullDays(Context c) {
        int n = 0;
        for (long d = today() - 7; d < today(); d++) if (count(c, d) == ORDER.length * level(c, d)) n++;
        return n;
    }

    /** Takibin basladigi gun; oncesi listelenmez. */
    static long firstDay(Context c) {
        SharedPreferences p = Slots.prefs(c);
        if (!p.contains("trackStart")) p.edit().putLong("trackStart", today()).commit();
        return p.getLong("trackStart", today());
    }

    /** Bugunun sayfasi: okunduysa ertesi gun bir sonrakine gecer, okunmadiysa ayni kalir. */
    static int page(Context c) {
        SharedPreferences p = Slots.prefs(c);
        int page = p.getInt("page", 1);
        long read = p.getLong("pageRead", -1);
        if (read >= 0 && read < today()) {
            page = (page - 1 + Math.max(1, p.getInt("pageCount", 1))) % PAGES + 1;
            p.edit().putInt("page", page).remove("pageRead").commit();
        }
        return page;
    }

    /** Bugun siradaki sayfa. */
    static int pageNow(Context c) { return (page(c) - 1 + next(c, Slots.QURAN)) % PAGES + 1; }

    /** Bugun bu bilgi (ya da Kur'an sorusu) gelmis olmali mi? */
    static boolean due(Context c, int type) {
        int slot = Slots.first(type);
        return Slots.minutes(c, slot) <= LocalTime.now().getHour() * 60 + LocalTime.now().getMinute();
    }

    /** Sorulacak siradaki okunmamis tur: once Kur'an, sonra vakti gelmis bilgiler. Yoksa -1. */
    static int toAsk(Context c) {
        if (!isRead(c, Slots.QURAN)) return Slots.QURAN;
        for (int t : ORDER) if (due(c, t) && !isRead(c, t)) return t;
        return -1;
    }

    private Tracker() {}
}
