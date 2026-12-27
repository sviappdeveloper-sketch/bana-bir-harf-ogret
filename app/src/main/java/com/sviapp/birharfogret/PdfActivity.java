package com.sviapp.birharfogret;

import android.graphics.Bitmap;
import android.graphics.pdf.PdfRenderer;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.text.InputType;
import android.view.Gravity;
import android.view.ViewGroup.LayoutParams;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONObject;

/** Kullanicinin ekledigi PDF'i sayfa sayfa gosterir. */
public class PdfActivity extends TimedActivity implements PageView.Host {
    /** PdfRenderer tek is parcacigindan kullanilabilir; acma, cizme ve kapama hep burada. */
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private ParcelFileDescriptor source;
    private PdfRenderer pdf;
    private String book, title;
    private int page, pages, top, bottom, asked;
    private PageView view;
    private TextView number;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        book = getIntent().getStringExtra("book");
        JSONObject info = Books.info(this, book);
        if (info == null || !Pdfs.file(this, book).exists()) { finish(); return; }
        title = info.optString("title");
        pages = Math.max(1, info.optInt("chapters"));
        page = Math.max(0, Math.min(pages - 1, Books.chapter(this, book)));
        java.io.File f = Pdfs.file(this, book);
        worker.execute(() -> {
            try {
                source = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
                pdf = new PdfRenderer(source);
            } catch (java.io.IOException | RuntimeException e) { fail(); }
        });
        view = new PageView(this, this);
        view.setContentDescription(title);
        render();
        view.post(() -> draw(true));
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        worker.execute(() -> {
            if (pdf != null) pdf.close();
            pdf = null;
            try { if (source != null) source.close(); } catch (java.io.IOException ignored) { /* kapaniyor */ }
        });
        worker.shutdown();
    }

    private void fail() {
        runOnUiThread(() -> {
            if (isDestroyed()) return;
            android.widget.Toast.makeText(this, "Bu sayfa açılamadı.", android.widget.Toast.LENGTH_LONG).show();
        });
    }

    @Override void keep() { if (title != null) Books.remember(this, book, page, 0); }

    // --- Sayfa ---

    @Override public void turn(int by) { go(page + by); }

    @Override public void sharpen(float zoom) { draw(false); }

    private void go(int to) {
        to = Math.max(0, Math.min(pages - 1, to));
        if (to == page) return;
        page = to;
        keep();
        label();
        draw(true);
    }

    private void draw(boolean fresh) {
        final int no = page, turn = ++asked, w = view.getWidth();
        if (w == 0 || isDestroyed()) return;
        final float zoom = view.zoom();
        worker.execute(() -> {
            if (turn != asked || pdf == null) return; // bu arada baska sayfaya gecilmis
            try (PdfRenderer.Page p = pdf.openPage(no)) {
                float ratio = p.getHeight() / (float) p.getWidth();
                double bw = w * Math.min(3, zoom), limit = 12_000_000; // bellek siniri
                if (bw * bw * ratio > limit) bw = Math.sqrt(limit / ratio);
                Bitmap b = Bitmap.createBitmap((int) bw, Math.max(1, (int) (bw * ratio)), Bitmap.Config.ARGB_8888);
                b.eraseColor(0xFFFFFFFF);
                p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                runOnUiThread(() -> { if (turn == asked) view.show(b, ratio, fresh); });
            } catch (RuntimeException | OutOfMemoryError e) { fail(); }
        });
    }

    private void label() {
        number.setText((page + 1) + " / " + pages);
        number.setContentDescription("Sayfa " + (page + 1) + ", toplam " + pages + ". Sayfaya gitmek için dokun");
    }

    private void ask() {
        EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_NUMBER);
        e.setHint("1 - " + pages);
        e.setTextSize(20);
        FrameLayout f = new FrameLayout(this);
        f.setPadding(dp(20), dp(8), dp(20), 0);
        f.addView(e);
        android.app.AlertDialog d = new android.app.AlertDialog.Builder(this).setTitle("Sayfaya git").setView(f)
                .setPositiveButton("Git", (x, y) -> {
                    try { go(Integer.parseInt(e.getText().toString().trim()) - 1); } catch (NumberFormatException ignored) { /* bos birakildi */ }
                }).setNegativeButton("Vazgeç", null).create();
        d.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        d.show();
        e.requestFocus();
    }

    private void render() {
        if (view.getParent() != null) ((android.view.ViewGroup) view.getParent()).removeView(view);
        LinearLayout root = Look.column(this);
        root.setBackgroundColor(0xFFFFFFFF);
        LinearLayout bar = bar(top);
        bar.addView(tool("−", "Uzaklaştır", v -> view.step(1 / 1.4f)));
        bar.addView(tool("+", "Yakınlaştır", v -> view.step(1.4f)));
        TextView note = tool("Not", "Not al", null);
        note.setOnClickListener(v -> Notes.edit(this, null, title + ", sayfa " + (page + 1),
                () -> android.widget.Toast.makeText(this, "Notlara eklendi", android.widget.Toast.LENGTH_SHORT).show()));
        bar.addView(note);
        root.addView(bar);
        root.addView(view, Look.lp(LayoutParams.MATCH_PARENT, 0, 1));
        LinearLayout foot = new LinearLayout(this);
        foot.setGravity(Gravity.CENTER_VERTICAL);
        foot.setPadding(dp(16), dp(8), dp(16), bottom + dp(8));
        TextView back = Look.button(this, "Önceki", 0xFFE6F1ED, GREEN), next = Look.button(this, "Sonraki", GREEN, 0xFFFFFFFF);
        back.setOnClickListener(v -> turn(-1));
        next.setOnClickListener(v -> turn(1));
        number = Look.text(this, "", 17, GREEN, true);
        number.setGravity(Gravity.CENTER);
        number.setMinHeight(dp(48));
        number.setFocusable(true);
        number.setOnClickListener(v -> ask());
        for (TextView t : new TextView[]{back, next}) { t.setTextSize(16); t.setMinHeight(dp(48)); t.setPadding(dp(8), 0, dp(8), 0); }
        foot.addView(back, Look.lp(0, LayoutParams.WRAP_CONTENT, 1));
        foot.addView(number, Look.lp(0, LayoutParams.WRAP_CONTENT, 1.2f));
        foot.addView(next, Look.lp(0, LayoutParams.WRAP_CONTENT, 1));
        root.addView(foot);
        label();
        setContentView(root);
        showTime();
        Look.edgeToEdge(this, root, true, (t, b) -> { if (t != top || b != bottom) { top = t; bottom = b; root.post(() -> { render(); view.post(() -> draw(false)); }); } });
    }
}
