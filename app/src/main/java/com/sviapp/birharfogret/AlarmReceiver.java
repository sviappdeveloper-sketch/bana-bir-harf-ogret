package com.sviapp.birharfogret;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        int slot = i.getIntExtra("slot", 0);
        if (i.getBooleanExtra("reposted", false)) {
            // Bildirim kaydirilip atildi: okunmadiysa geri koy.
            if (Slots.unread(c) >= 0) Notifier.post(c, Slots.unread(c), true);
            return;
        }
        if (i.getBooleanExtra("retry", false)) {
            slot = Slots.unread(c);
            if (slot < 0) { Notifier.cancel(c); return; }
        } else {
            Slots.schedule(c, slot);
            if (!Slots.active(c, slot)) return;
            if (Slots.type(slot) == Slots.ASK && Tracker.toAsk(c) < 0) return; // hepsi okunmus, sorma
            if (Slots.type(slot) == Slots.HABIT && (Habits.name(c, slot - Slots.FIRST_HABIT) == null || Habits.done(c, slot - Slots.FIRST_HABIT))) return;
            if (Slots.type(slot) == Slots.BOOK && Tracker.isRead(c, Slots.BOOK)) return;
            Slots.setUnread(c, slot);
            slot = Slots.unread(c);
        }
        Notifier.fire(c, slot, i.getBooleanExtra("retry", false));
    }
}
