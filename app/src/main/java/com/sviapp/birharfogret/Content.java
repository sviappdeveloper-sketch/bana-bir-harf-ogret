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

    static synchronized JSONObject today(Context c) {
        try {
            if (days == null) {
                InputStream in = c.getAssets().open("content.json");
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] b = new byte[8192];
                for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
                in.close();
                days = new JSONObject(out.toString("UTF-8")).getJSONArray("days");
            }
            return days.getJSONObject(indexFor(LocalDate.now().toEpochDay(), Slots.startDay(c), days.length()));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    static int indexFor(long today, long start, int count) {
        return (int) Math.floorMod(today - start, (long) count);
    }

    private Content() {}
}
