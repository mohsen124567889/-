package com.mohsen.almusalli;

import android.app.*;
import android.content.*;
import android.os.Build;

public class PrayerAlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        String name = intent.getStringExtra("prayer");
        if (name == null || name.trim().isEmpty()) name = "الصلاة";
        long scheduledAt = intent.getLongExtra("scheduledAt", System.currentTimeMillis());

        // Schedule tomorrow immediately so the alert remains active even if the app is not opened.
        AlarmScheduler.scheduleNextDay(context, name, scheduledAt);

        Intent full = new Intent(context, AlarmFullScreenActivity.class)
            .putExtra("prayer", name)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        int requestCode = name.hashCode() + 1000;
        PendingIntent fullPi = PendingIntent.getActivity(
            context, requestCode, full,
            PendingIntent.FLAG_UPDATE_CURRENT |
            (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0)
        );

        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(context, "prayer_call_alerts")
            : new Notification.Builder(context);

        builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("المُصلّي")
            .setContentText("حان الآن وقت صلاة " + name)
            .setSubText("تنبيه الصلاة")
            .setCategory(Notification.CATEGORY_ALARM)
            .setPriority(Notification.PRIORITY_MAX)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setShowWhen(true)
            .setUsesChronometer(false)
            .setFullScreenIntent(fullPi, true)
            .setContentIntent(fullPi);

        NotificationManager manager =
            (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        manager.notify(name.hashCode(), builder.build());
    }
}
