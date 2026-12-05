package com.mohsen.almusalli;

import android.app.*;
import android.content.*;
import android.os.Build;
import android.widget.RemoteViews;

public class PrayerAlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        boolean isTest = intent.getBooleanExtra("isTest", false);
        String name = intent.getStringExtra("prayer");
        if (name == null || name.trim().isEmpty()) name = "الصلاة";
        long scheduledAt = intent.getLongExtra("scheduledAt", System.currentTimeMillis());

        if (isTest) AlarmScheduler.consumeTest(context);
        else AlarmScheduler.scheduleNextDay(context, name, scheduledAt);

        Intent full = new Intent(context, AlarmFullScreenActivity.class)
            .putExtra("prayer", isTest ? "اختبار التطبيق" : name)
            .putExtra("isTest", isTest)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        int requestCode = (isTest ? 987654 : name.hashCode()) + 1000;
        PendingIntent fullPi = PendingIntent.getActivity(context, requestCode, full,
            PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));

        Intent reject = new Intent(context, NotificationActionReceiver.class)
            .setAction(NotificationActionReceiver.ACTION_REJECT)
            .putExtra("prayer", isTest ? "اختبار التطبيق" : name)
            .putExtra("isTest", isTest);
        PendingIntent rejectPi = PendingIntent.getBroadcast(context, requestCode + 1000, reject,
            PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));

        RemoteViews callView = new RemoteViews(context.getPackageName(), R.layout.notification_prayer_call);
        callView.setImageViewResource(R.id.call_app_icon, R.mipmap.ic_launcher);
        callView.setTextViewText(R.id.call_title, "المُصلّي  •  الهاتف  •  الفرض المعين");
        callView.setTextViewText(R.id.call_message,
            "مكالمة واردة من تطبيق المُصلّي · " + (isTest ? "اختبار التطبيق" : "صلاة " + name));
        callView.setOnClickPendingIntent(R.id.call_reject, rejectPi);
        callView.setOnClickPendingIntent(R.id.call_answer, fullPi);

        RemoteViews headsUpView = new RemoteViews(context.getPackageName(), R.layout.notification_prayer_heads_up);
        headsUpView.setImageViewResource(R.id.heads_app_icon, R.mipmap.ic_launcher);
        headsUpView.setTextViewText(R.id.heads_title, "المُصلّي · " + (isTest ? "اختبار" : "صلاة " + name));
        headsUpView.setTextViewText(R.id.heads_message, "مكالمة واردة من تطبيق المُصلّي");
        headsUpView.setOnClickPendingIntent(R.id.heads_reject, rejectPi);
        headsUpView.setOnClickPendingIntent(R.id.heads_answer, fullPi);

        // Ensure the channel exists even when the alarm fires after reboot before the UI is opened.
        MainActivity.createChannel(context);
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(context, MainActivity.channelId(context))
            : new Notification.Builder(context);
        builder.setSmallIcon(R.drawable.ic_stat_prayer)
            .setContentTitle("المُصلّي · الهاتف · الفرض المعين")
            .setContentText("مكالمة واردة من تطبيق المُصلّي · " + (isTest ? "اختبار التطبيق" : "صلاة " + name))
            .setCategory(Notification.CATEGORY_CALL)
            .setPriority(Notification.PRIORITY_MAX)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true).setAutoCancel(false).setShowWhen(false)
            .setFullScreenIntent(fullPi, true).setContentIntent(fullPi)
            .setCustomContentView(callView).setCustomBigContentView(callView)
            .setCustomHeadsUpContentView(headsUpView);
        if (Build.VERSION.SDK_INT < 26) {
            String savedTone = context.getSharedPreferences("prayer_alarms", Context.MODE_PRIVATE).getString("alarm_tone_uri", "");
            android.net.Uri tone = savedTone == null || savedTone.isEmpty()
                ? android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM)
                : android.net.Uri.parse(savedTone);
            builder.setSound(tone, android.media.AudioManager.STREAM_ALARM);
        }
        Notification notification = builder.build();
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            int notificationId = isTest ? 987654 : name.hashCode();
            manager.notify(notificationId, notification);

            // Publish a second, short-lived heads-up card without a full-screen intent.
            // Some OEM notification managers prioritize the full-screen notification
            // and suppress its custom heads-up view while the device is unlocked.
            Notification.Builder headsUpBuilder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, MainActivity.channelId(context))
                : new Notification.Builder(context);
            headsUpBuilder.setSmallIcon(R.drawable.ic_stat_prayer)
                .setContentTitle("المُصلّي · " + (isTest ? "اختبار التطبيق" : "صلاة " + name))
                .setContentText("مكالمة واردة من تطبيق المُصلّي")
                .setCategory(Notification.CATEGORY_CALL)
                .setPriority(Notification.PRIORITY_MAX)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setOngoing(false)
                .setOnlyAlertOnce(false)
                .setContentIntent(fullPi)
                .setCustomContentView(headsUpView)
                .setCustomBigContentView(headsUpView)
                .setCustomHeadsUpContentView(headsUpView)
                .setTimeoutAfter(12000);
            if (Build.VERSION.SDK_INT >= 26) {
                headsUpBuilder.setSilent(true);
            } else {
                headsUpBuilder.setSound(null);
            }
            int headsUpId = isTest ? 987655 : (name.hashCode() ^ 0x40000000);
            manager.notify(headsUpId, headsUpBuilder.build());
        }
    }
}