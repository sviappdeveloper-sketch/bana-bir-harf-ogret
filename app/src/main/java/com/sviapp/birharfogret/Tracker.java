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

    static boolean isRead(Context c, long day, int type) { return (mask(c, day) & (1 << type)) != 0; }

    static boolean isRead(Context c, int type) { return isRead(c, today(), type); }

    static void markRead(Context c, int type) {
        page(c); // gerekiyorsa once dunku sayfadan ilerle
        SharedPreferences.Editor e = Slots.prefs(c).edit().putInt("log" + today(), mask(c, today()) | (1 << type));
        if (type == Slots.QURAN) e.putLong("pageRead", today());
        e.commit();
    }

    static int countToday(Context c) {
        int n = 0;
        for (int t : ORDER) if (isRead(c, t)) n++;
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
            page = page % PAGES + 1;
            p.edit().putInt("page", page).remove("pageRead").commit();
        }
        return page;
    }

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
