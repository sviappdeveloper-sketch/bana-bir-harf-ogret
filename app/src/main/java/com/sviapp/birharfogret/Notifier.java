package com.sviapp.birharfogret;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.provider.Settings;
import org.json.JSONObject;

final class Notifier {
    private static final String CH = "bilgi", CH_QUIET = "bekleyen";
    private static final int ID = 1;

    static void createChannel(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel(CH, "Günün bilgileri", NotificationManager.IMPORTANCE_HIGH);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(ch);
        nm.createNotificationChannel(new NotificationChannel(CH_QUIET, "Okunmayı bekleyen bilgi", NotificationManager.IMPORTANCE_LOW));
    }

    static Intent screen(Context c, int slot) {
        return new Intent(c, ReminderActivity.class).putExtra("slot", slot)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_USER_ACTION);
    }

    /** Vakti gelen bilgiyi tam ekran acar. Telefon gorusmesinde yalnizca bildirim birakir. */
    static void fire(Context c, int slot, boolean retry) {
        int mode = c.getSystemService(AudioManager.class).getMode();
        boolean call = mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION || mode == AudioManager.MODE_RINGTONE;
        if (!Slots.info(Slots.type(slot)) && App.reading) call = true;
        if (retry && night()) { post(c, slot, true); return; } // gece israr etme, bildirim yerinde kalsin
        post(c, slot, call);
        Slots.retry(c, slot, 5);
        if (!call && Settings.canDrawOverlays(c)) {
            try { c.startActivity(screen(c, slot)); } catch (RuntimeException ignored) { /* bildirim yerinde duruyor */ }
        }
    }

    private static boolean night() {
        int h = java.time.LocalTime.now().getHour();
        return h >= 23 || h < 7;
    }

    static void post(Context c, int slot, boolean quiet) {
        int f = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        PendingIntent open = PendingIntent.getActivity(c, 1, screen(c, slot), f);
        PendingIntent gone = PendingIntent.getBroadcast(c, 200,
                new Intent(c, AlarmReceiver.class).putExtra("reposted", true), f);
        int type = Slots.type(slot);
        boolean ask = !Slots.info(type);
        String text = type == Slots.BOOK ? "İstersen buradan oku." : type == Slots.HABIT ? "Bugün yaptın mı?" : ask ? "Cevaplamak için dokun." : summary(c, type, Slots.set(slot));
        Notification.Builder b = new Notification.Builder(c, quiet ? CH_QUIET : CH)
                .setSmallIcon(R.drawable.ic_b)
                .setColor(ElifView.GREEN)
                .setContentTitle(type == Slots.BOOK ? "10 dakika kitap oku" : type == Slots.HABIT ? Habits.name(c, slot - Slots.FIRST_HABIT) : ask ? question(c, Tracker.toAsk(c)) : title(type))
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setCategory(Notification.CATEGORY_REMINDER)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setAutoCancel(false)
                .setContentIntent(open)
                .setDeleteIntent(gone);
        if (!quiet) b.setFullScreenIntent(open, true);
        c.getSystemService(NotificationManager.class).notify(ID, b.build());
    }

    static void cancel(Context c) { c.getSystemService(NotificationManager.class).cancel(ID); }

    static String question(Context c, int type) {
        int n = Slots.level(c);
        switch (type) {
            case Slots.QURAN: return n > 1 ? "Bugün " + n + " sayfa Kur'an okudun mu?" : "Bugün Kur'an okudun mu?";
            case Slots.RARE: return "Bugünün nadir kelimelerini okudun mu?";
            case Slots.AYET: return n > 1 ? "Bugünün ayetlerini okudun mu?" : "Bugünün ayetini okudun mu?";
            case Slots.WORDS: return "Bugünün kelimelerini okudun mu?";
            case Slots.HADIS: return n > 1 ? "Bugünün hadislerini okudun mu?" : "Bugünün hadisini okudun mu?";
            case Slots.SOZ: return n > 1 ? "Bugünün sözlerini okudun mu?" : "Bugünün sözünü okudun mu?";
            default: return n > 1 ? "Bugünün tavsiyelerini okudun mu?" : "Bugünün tavsiyesini okudun mu?";
        }
    }

    static String title(int type) {
        if (type == Slots.RARE) return "Bugünün nadir kelimeleri";
        return type == Slots.WORDS ? "Bugünün 5 kelimesi" : "Günün " + new String[]{"ayeti", "", "hadisi", "sözü", "tavsiyesi"}[type];
    }

    static String summary(Context c, int type, int k) {
        if (type == Slots.QURAN) return Quran.label(c, Tracker.pageNow(c));
        JSONObject d = Content.today(c, k);
        switch (type) {
            case Slots.AYET: return d.optJSONObject("ayet").optString("text");
            case Slots.HADIS: return d.optJSONObject("hadis").optString("text");
            case Slots.SOZ: return d.optJSONObject("soz").optString("text");
            case Slots.TAVSIYE: return d.optJSONObject("tavsiye").optString("title");
            default:
                StringBuilder s = new StringBuilder();
                for (int i = 0; i < 5; i++) s.append(i == 0 ? "" : ", ").append(d.optJSONArray(type == Slots.RARE ? "rare" : "words").optJSONObject(i).optString("en"));
                return s.toString();
        }
    }

    private Notifier() {}
}
