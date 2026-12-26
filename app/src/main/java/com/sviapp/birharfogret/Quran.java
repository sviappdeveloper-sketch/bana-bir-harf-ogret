package com.sviapp.birharfogret;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Locale;
import org.json.JSONArray;

/** Mushaf sayfalari: assets/quran/001.json - 604.json */
final class Quran {
    static JSONArray page(Context c, int no) {
        try (InputStream in = c.getAssets().open(String.format(Locale.ROOT, "quran/%03d.json", no))) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
            return new JSONArray(out.toString("UTF-8"));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    static String label(Context c, int no) {
        JSONArray p = page(c, no);
        StringBuilder s = new StringBuilder().append(no).append(". sayfa, ");
        for (int i = 0; i < p.length(); i++) s.append(i == 0 ? "" : ", ").append(p.optJSONObject(i).optString("ad"));
        return s.append(p.length() > 1 ? " sureleri" : " Suresi").toString();
    }

    /** Ayet sonu isareti, Arap rakamlariyla. */
    static String end(int verse) {
        StringBuilder s = new StringBuilder("\u06DD");
        for (char d : String.valueOf(verse).toCharArray()) s.append((char) (0x0660 + d - '0'));
        return s.toString();
    }

    private Quran() {}
}
