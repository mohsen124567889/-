package com.mohsen.almusalli;

import android.app.*;
import android.content.*;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.widget.RemoteViews;

public class PrayerAlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        String name = intent.getStringExtra("prayer");
        if (name == null || name.trim().isEmpty()) name = "الصلاة";
        long scheduledAt = intent.getLongExtra("scheduledAt", System.currentTimeMillis());

        // Re-arm the next occurrence before showing the current alert.
        AlarmScheduler.scheduleNextDay(context, name, scheduledAt);

        Intent full = new Intent(context, AlarmFullScreenActivity.class)
            .putExtra("prayer", name)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        int requestCode = name.hashCode() + 1000;
        PendingIntent fullPi = PendingIntent.getActivity(context, requestCode, full,
            PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));

        Intent reject = new Intent(context, NotificationActionReceiver.class)
            .setAction(NotificationActionReceiver.ACTION_REJECT)
            .putExtra("prayer", name);
        PendingIntent rejectPi = PendingIntent.getBroadcast(context, name.hashCode() + 2000, reject,
            PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));

        RemoteViews callView = new RemoteViews(context.getPackageName(), R.layout.notification_prayer_call);
        callView.setImageViewResource(R.id.call_app_icon, R.mipmap.ic_launcher);
        callView.setTextViewText(R.id.call_title, "المُصلّي · الهاتف");
        callView.setTextViewText(R.id.call_message, "مكالمة واردة باستخدام Wi-Fi عبر stc");
        callView.setOnClickPendingIntent(R.id.call_reject, rejectPi);
        callView.setOnClickPendingIntent(R.id.call_answer, fullPi);

        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(context, "prayer_call_alerts")
            : new Notification.Builder(context);

        Notification notification = builder
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("المُصلّي · الهاتف")
            .setContentText("مكالمة واردة باستخدام Wi-Fi عبر stc")
            .setCategory(Notification.CATEGORY_CALL)
            .setPriority(Notification.PRIORITY_MAX)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setShowWhen(false)
            .setFullScreenIntent(fullPi, true)
            .setContentIntent(fullPi)
            .setCustomContentView(callView)
            .setCustomBigContentView(callView)
            .setCustomHeadsUpContentView(callView)
            .build();

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        manager.notify(name.hashCode(), notification);
    }
}