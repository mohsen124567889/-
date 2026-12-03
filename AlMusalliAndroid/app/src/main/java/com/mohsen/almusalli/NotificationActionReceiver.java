package com.mohsen.almusalli;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class NotificationActionReceiver extends BroadcastReceiver {
    public static final String ACTION_REJECT = "com.mohsen.almusalli.ACTION_REJECT";
    @Override public void onReceive(Context context, Intent intent) {
        AlarmSoundPlayer.stop();
        boolean isTest = intent.getBooleanExtra("isTest", false);
        String prayer = intent.getStringExtra("prayer");
        if (prayer == null || prayer.trim().isEmpty()) prayer = "الصلاة";
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) manager.cancel(isTest ? 987654 : prayer.hashCode());
    }
}