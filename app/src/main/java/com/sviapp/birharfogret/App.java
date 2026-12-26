package com.sviapp.birharfogret;

import android.app.Application;

public class App extends Application {
    @Override public void onCreate() {
        super.onCreate();
        Notifier.createChannel(this);
        Slots.scheduleAll(this);
    }
}
