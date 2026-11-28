package com.mohsen.almusalli;

import android.app.*;
import android.content.*;
import android.os.Build;

public class PrayerAlarmReceiver extends BroadcastReceiver {
    private PendingIntent screenIntent(Context context, String prayer, String action, int requestCode) {
        Intent i = new Intent(context, AlarmFullScreenActivity.class)
                .putExtra("prayer", prayer)
                .putExtra("call_action", action)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getActivity(context, requestCode, i, flags);
    }

    @Override public void onReceive(Context context, Intent intent) {
        String name = intent.getStringExtra("prayer");
        if (name == null) name = "الصلاة";

        PendingIntent fullPi = screenIntent(context, name, null, name.hashCode() + 1000);
        Intent answerIntent = new Intent(context, PrayerNotificationActionReceiver.class).setAction("com.mohsen.almusalli.ANSWER").putExtra("prayer", name);
        Intent ignoreIntent = new Intent(context, PrayerNotificationActionReceiver.class).setAction("com.mohsen.almusalli.IGNORE").putExtra("prayer", name);
        int actionFlags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        PendingIntent answerPi = PendingIntent.getBroadcast(context, name.hashCode()+2000, answerIntent, actionFlags);
        PendingIntent ignorePi = PendingIntent.getBroadcast(context, name.hashCode()+3000, ignoreIntent, actionFlags);

        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, "prayer_alerts_silent_v3")
                : new Notification.Builder(context);
        builder.setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("المُصلّي")
                .setContentText("حان وقت صلاة " + name)
                .setSubText("الوقت المحدد للصلاة")
                .setCategory(Notification.CATEGORY_ALARM)
                .setPriority(Notification.PRIORITY_MAX)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOngoing(false)
                .setAutoCancel(false)
                .setTimeoutAfter(60_000L)
                .setSilent(true)
                .setOnlyAlertOnce(true)
                .setFullScreenIntent(fullPi, true)
                .setContentIntent(fullPi)
                .addAction(android.R.drawable.ic_menu_view, "ردّ", answerPi)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "إغلاق", ignorePi);

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        manager.notify(name.hashCode(), builder.build());

        AlarmScheduler.schedule(context, name, System.currentTimeMillis() + 24L * 60L * 60L * 1000L);
    }
}