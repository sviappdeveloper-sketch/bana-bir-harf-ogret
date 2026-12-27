package com.sviapp.birharfogret;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.time.LocalDate;
import org.json.JSONArray;
import org.json.JSONObject;

/** Yalnizca bugunun icerigini verir; baska bir gune erisim bilerek yoktur. */
final class Content {
    private static JSONArray days;

    static JSONObject today(Context c) { return today(c, 0); }

    /** Bugunun k. takimi (gunluk miktar 2 ya da 3 katsa 0'dan buyuk olur). */
    static synchronized JSONObject today(Context c, int k) {
        try {
            if (days == null) {
                InputStream in = c.getAssets().open("content.json");
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] b = new byte[8192];
                for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
                in.close();
                days = new JSONObject(out.toString("UTF-8")).getJSONArray("days");
            }
            return days.getJSONObject(Math.floorMod(position(c) + k, days.length()));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** Icerikteki yer: her gun, o gunku miktar kadar ilerler. */
    static synchronized int position(Context c) {
        android.content.SharedPreferences p = Slots.prefs(c);
        long today = LocalDate.now().toEpochDay(), day = p.getLong("posDay", -1);
        if (day == today) return p.getInt("pos", 0);
        int pos = day < 0 ? (int) (today - Slots.startDay(c)) : p.getInt("pos", 0) + (int) (today - day) * Slots.level(c);
        p.edit().putInt("pos", pos).putLong("posDay", today).putInt("lvl" + today, Slots.level(c)).commit();
        return pos;
    }

    private Content() {}
}
