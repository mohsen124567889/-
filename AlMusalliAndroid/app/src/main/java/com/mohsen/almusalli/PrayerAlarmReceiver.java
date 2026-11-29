package com.mohsen.almusalli;

import android.app.*;
import android.content.*;
import android.os.Build;

public class PrayerAlarmReceiver extends BroadcastReceiver {
    public static final String CHANNEL = "prayer_fullscreen_v2";

    public static void createChannel(Context context) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            NotificationChannel channel = new NotificationChannel(CHANNEL, "مكالمات الصلاة", NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("واجهة تذكير الصلاة بملء الشاشة");
            channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            channel.setSound(null, null);
            channel.enableVibration(false);
            nm.createNotificationChannel(channel);
        }
    }

    @Override public void onReceive(Context context, Intent intent) {
        String prayer = intent.getStringExtra("prayer");
        if (prayer == null || prayer.trim().isEmpty()) prayer = "الصلاة";
        createChannel(context);

        Intent screen = new Intent(context, AlarmFullScreenActivity.class)
                .putExtra("prayer", prayer)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent fullScreen = PendingIntent.getActivity(context, prayer.hashCode(), screen, flags);

        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, CHANNEL) : new Notification.Builder(context);
        builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("المُصلّي — حان وقت صلاة " + prayer)
                .setContentText("تقبّل الله طاعتكم")
                .setCategory(Notification.CATEGORY_ALARM)
                .setPriority(Notification.PRIORITY_MAX)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOngoing(false)
                .setAutoCancel(true)
                .setFullScreenIntent(fullScreen, true)
                .setContentIntent(fullScreen);

        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        nm.notify(prayer.hashCode(), builder.build());
    }
}
