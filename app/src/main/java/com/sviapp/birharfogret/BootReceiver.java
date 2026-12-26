package com.sviapp.birharfogret;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        Slots.scheduleAll(c);
        if (Slots.unread(c) >= 0) Notifier.post(c, Slots.unread(c), true);
    }
}
