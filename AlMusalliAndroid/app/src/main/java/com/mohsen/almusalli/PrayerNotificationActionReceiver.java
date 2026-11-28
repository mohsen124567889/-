package com.mohsen.almusalli;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class PrayerNotificationActionReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        String prayer = intent.getStringExtra("prayer");
        if (prayer == null) prayer = "الصلاة";
        if ("com.mohsen.almusalli.ANSWER".equals(intent.getAction())) {
            String day = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
            context.getSharedPreferences("prayer_completed", Context.MODE_PRIVATE).edit()
                .putBoolean(day + "_" + prayer, true)
                .putLong(day + "_" + prayer + "_at", System.currentTimeMillis()).apply();
        }
        ((NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(prayer.hashCode());
    }
}