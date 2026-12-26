package com.sviapp.birharfogret;

import android.content.Context;
import android.content.SharedPreferences;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

/** Kullanicinin ekledigi en fazla uc aliskanlik. Yapilanlar gun gun kimlikle saklanir. */
final class Habits {
    static final int MAX = 3;

    private static SharedPreferences p(Context c) { return Slots.prefs(c); }

    static String name(Context c, int i) { return p(c).getString("habit" + i, null); }

    static int count(Context c) {
        int n = 0;
        for (int i = 0; i < MAX; i++) if (name(c, i) != null) n++;
        return n;
    }

    static int free(Context c) {
        for (int i = 0; i < MAX; i++) if (name(c, i) == null) return i;
        return -1;
    }

    static void save(Context c, int i, String name, int minutes) {
        SharedPreferences.Editor e = p(c).edit();
        if (name(c, i) == null) e.putString("habitId" + i, Long.toString(System.currentTimeMillis())).putLong("habitDay" + i, LocalDate.now().toEpochDay());
        e.putString("habit" + i, name).commit();
        Slots.setMinutes(c, Slots.FIRST_HABIT + i, minutes);
    }

    static void delete(Context c, int i) {
        p(c).edit().remove("habit" + i).remove("habitId" + i).remove("habitDay" + i).commit();
        Slots.schedule(c, Slots.FIRST_HABIT + i);
        Slots.clear(c, Slots.FIRST_HABIT + i);
    }

    /** Aliskanlik o gun var miydi? */
    static boolean existed(Context c, int i, long day) { return name(c, i) != null && p(c).getLong("habitDay" + i, 0) <= day; }

    static boolean done(Context c, int i, long day) {
        return p(c).getStringSet("habitDone" + day, new HashSet<>()).contains(p(c).getString("habitId" + i, "-"));
    }

    static boolean done(Context c, int i) { return done(c, i, LocalDate.now().toEpochDay()); }

    static void mark(Context c, int i, boolean done) {
        String k = "habitDone" + LocalDate.now().toEpochDay();
        Set<String> s = new HashSet<>(p(c).getStringSet(k, new HashSet<>()));
        String id = p(c).getString("habitId" + i, "-");
        if (done) s.add(id); else s.remove(id);
        p(c).edit().putStringSet(k, s).commit();
    }

    static int doneToday(Context c) {
        int n = 0;
        for (int i = 0; i < MAX; i++) if (name(c, i) != null && done(c, i)) n++;
        return n;
    }

    private Habits() {}
}
