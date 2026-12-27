package com.sviapp.birharfogret;

import android.content.Context;
import android.database.Cursor;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Kullanicinin ekledigi PDF'ler: kopyasi uygulamanin kendi klasorunde durur, telefondan cikmaz. */
final class Pdfs {
    static final String PREFIX = "pdf:";

    static boolean is(String id) { return id != null && id.startsWith(PREFIX); }

    static File file(Context c, String id) { return new File(new File(c.getFilesDir(), "pdf"), id.substring(PREFIX.length()) + ".pdf"); }

    static JSONArray all(Context c) {
        try { return new JSONArray(Slots.prefs(c).getString("pdfs", "[]")); } catch (JSONException e) { return new JSONArray(); }
    }

    private static void store(Context c, JSONArray a) { Slots.prefs(c).edit().putString("pdfs", a.toString()).commit(); }

    static JSONObject info(Context c, String id) {
        JSONArray a = all(c);
        for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i).optString("id").equals(id)) return a.optJSONObject(i);
        return null;
    }

    /** Secilen dosyayi kopyalar ve listeye ekler. Hata olursa kullaniciya gosterilecek cumleyi, olmazsa null dondurur. */
    static String add(Context c, Uri uri) {
        String name = "PDF kitap";
        try (Cursor q = c.getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (q != null && q.moveToFirst() && q.getString(0) != null) name = q.getString(0);
        } catch (RuntimeException ignored) { /* ad alinamadi, varsayilan kalir */ }
        name = name.replaceAll("(?i)\\.pdf$", "").replaceAll("[_\\s]+", " ").trim();
        if (name.isEmpty()) name = "PDF kitap";
        String id = PREFIX + java.util.UUID.randomUUID();
        File f = file(c, id);
        f.getParentFile().mkdirs();
        try (InputStream in = c.getContentResolver().openInputStream(uri); OutputStream out = new FileOutputStream(f)) {
            if (in == null) throw new IOException();
            byte[] b = new byte[65536];
            for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
        } catch (IOException | RuntimeException e) {
            f.delete();
            return c.getFilesDir().getUsableSpace() < 50_000_000L ? "Telefonda yer kalmamış. Yer açıp yeniden dene." : "“" + name + "” okunamadı. Dosyayı telefona indirip yeniden dene.";
        }
        int pages;
        try (ParcelFileDescriptor d = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY); PdfRenderer r = new PdfRenderer(d)) {
            pages = r.getPageCount();
        } catch (SecurityException e) {
            f.delete();
            return "“" + name + "” şifreli. Şifresiz bir kopyasını ekle.";
        } catch (IOException | RuntimeException e) {
            f.delete();
            return "“" + name + "” geçerli bir PDF değil.";
        }
        try {
            JSONArray old = all(c), a = new JSONArray();
            a.put(new JSONObject().put("id", id).put("title", name).put("author", "PDF, senin eklediğin").put("chapters", pages));
            for (int i = 0; i < old.length(); i++) a.put(old.getJSONObject(i));
            store(c, a);
        } catch (JSONException e) { throw new IllegalStateException(e); }
        return null;
    }

    static void rename(Context c, String id, String title) {
        JSONArray a = all(c);
        try {
            for (int i = 0; i < a.length(); i++) if (a.getJSONObject(i).getString("id").equals(id)) a.getJSONObject(i).put("title", title);
        } catch (JSONException e) { throw new IllegalStateException(e); }
        store(c, a);
    }

    static void delete(Context c, String id) {
        JSONArray old = all(c), a = new JSONArray();
        for (int i = 0; i < old.length(); i++) if (!old.optJSONObject(i).optString("id").equals(id)) a.put(old.optJSONObject(i));
        store(c, a);
        file(c, id).delete();
        Slots.prefs(c).edit().remove("bookAt_" + id).remove("bookPlace_" + id).apply();
    }

    private Pdfs() {}
}
