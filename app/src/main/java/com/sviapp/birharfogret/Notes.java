package com.sviapp.birharfogret;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.text.InputType;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Notlar yalnizca telefonda, en yenisi basta durur. */
final class Notes {
    static JSONArray all(Context c) {
        try { return new JSONArray(Slots.prefs(c).getString("notes", "[]")); } catch (JSONException e) { return new JSONArray(); }
    }

    private static void store(Context c, JSONArray a) { Slots.prefs(c).edit().putString("notes", a.toString()).commit(); }

    private static void save(Context c, long id, String text, String about) {
        JSONArray old = all(c), a = new JSONArray();
        try {
            JSONObject n = new JSONObject().put("id", id == 0 ? System.currentTimeMillis() : id).put("t", text).put("about", about == null ? "" : about);
            if (id == 0) a.put(n);
            for (int i = 0; i < old.length(); i++) a.put(old.getJSONObject(i).getLong("id") == id ? n : old.getJSONObject(i));
        } catch (JSONException e) { throw new IllegalStateException(e); }
        store(c, a);
    }

    private static void delete(Context c, long id) {
        JSONArray old = all(c), a = new JSONArray();
        for (int i = 0; i < old.length(); i++) if (old.optJSONObject(i).optLong("id") != id) a.put(old.optJSONObject(i));
        store(c, a);
    }

    /** Yeni not ya da var olanin duzenlenmesi. note bos ise yenidir. */
    static void edit(Activity a, JSONObject note, String about, Runnable done) {
        long id = note == null ? 0 : note.optLong("id");
        String subject = note == null ? about : note.optString("about");
        EditText e = new EditText(a);
        e.setId(android.R.id.edit);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        e.setMinLines(4);
        e.setMaxLines(10);
        e.setGravity(Gravity.TOP);
        e.setTextSize(18);
        e.setTypeface(Look.font(a, false));
        e.setHint("Notunu yaz");
        if (note != null) { e.setText(note.optString("t")); e.setSelection(e.length()); }
        FrameLayout f = new FrameLayout(a);
        f.setPadding(Look.dp(a, 20), Look.dp(a, 8), Look.dp(a, 20), 0);
        f.addView(e);
        AlertDialog.Builder b = new AlertDialog.Builder(a)
                .setTitle(subject == null || subject.isEmpty() ? (id == 0 ? "Yeni not" : "Not") : subject)
                .setView(f)
                .setPositiveButton("Kaydet", (d, w) -> {
                    String t = e.getText().toString().trim();
                    if (!t.isEmpty()) save(a, id, t, subject);
                    done.run();
                })
                .setNegativeButton("Vazgeç", null);
        if (id != 0) b.setNeutralButton("Sil", (d, w) -> new AlertDialog.Builder(a).setMessage("Bu not silinsin mi?")
                .setPositiveButton("Sil", (x, y) -> { delete(a, id); done.run(); }).setNegativeButton("Vazgeç", null).show());
        AlertDialog d = b.create();
        d.setCanceledOnTouchOutside(false); // yazilan not yanlislikla kaybolmasin
        d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        d.show();
        e.requestFocus();
    }

    private Notes() {}
}
