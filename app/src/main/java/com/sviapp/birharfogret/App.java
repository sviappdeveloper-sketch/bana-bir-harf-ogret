package com.sviapp.birharfogret;

import android.app.Application;

public class App extends Application {
    /** Kullanici uygulamada okurken soru ekrani araya girmesin. */
    static boolean reading;

    @Override public void onCreate() {
        super.onCreate();
        Notifier.createChannel(this);
        Tracker.firstDay(this);
        Slots.scheduleAll(this);
    }
}
