package com.sviapp.birharfogret;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import org.json.JSONArray;
import org.json.JSONObject;

/** Kitaplik: assets/books. Her kitapta kalinan bolum ve yer hatirlanir. */
final class Books {
    private static JSONArray index;
    private static String loadedId;
    private static JSONArray loaded;

    private static JSONArray read(Context c, String file) {
        try (InputStream in = c.getAssets().open("books/" + file + ".json")) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] b = new byte[16384];
            for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
            return new JSONArray(out.toString("UTF-8"));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    static synchronized JSONArray all(Context c) {
        if (index == null) index = read(c, "index");
        return index;
    }

    static JSONObject info(Context c, String id) {
        JSONArray a = all(c);
        for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i).optString("id").equals(id)) return a.optJSONObject(i);
        return null;
    }

    static synchronized JSONArray chapters(Context c, String id) {
        if (!id.equals(loadedId)) { loaded = read(c, id); loadedId = id; }
        return loaded;
    }

    private static SharedPreferences p(Context c) { return Slots.prefs(c); }

    /** Kalinan bolum; hic acilmadiysa -1. */
    static int chapter(Context c, String id) { return p(c).getInt("bookAt_" + id, -1); }

    /** Bolum icindeki yer, 0-1. */
    static float place(Context c, String id) { return p(c).getFloat("bookPlace_" + id, 0); }

    static void remember(Context c, String id, int chapter, float place) {
        p(c).edit().putInt("bookAt_" + id, chapter).putFloat("bookPlace_" + id, place).putString("lastBook", id).apply();
    }

    static String last(Context c) {
        String id = p(c).getString("lastBook", null);
        return id == null || info(c, id) == null ? null : id;
    }

    static Intent reader(Context c, String id, int chapter) {
        return new Intent(c, ReaderActivity.class).putExtra("book", id).putExtra("chapter", chapter).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }

    /** Son kitabi kaldigi yerden acar; kitap secilmediyse kitapliga goturur. */
    static Intent open(Context c) {
        String id = last(c);
        if (id != null) return reader(c, id, -1);
        return new Intent(c, MainActivity.class).putExtra("detail", MainActivity.LIBRARY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    }

    private Books() {}
}
