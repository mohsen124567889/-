package com.mohsen.almusalli;

import android.app.*;
import android.content.*;
import android.os.Build;
import android.widget.RemoteViews;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Handler;
import android.os.Looper;

public class PrayerAlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        boolean isTest = intent.getBooleanExtra("isTest", false);
        String name = intent.getStringExtra("prayer");
        if (name == null || name.trim().isEmpty()) name = "الصلاة";
        long scheduledAt = intent.getLongExtra("scheduledAt", System.currentTimeMillis());

        // Test calls are one-shot and never alter the real prayer schedule.
        if (!isTest) AlarmScheduler.scheduleNextDay(context, name, scheduledAt);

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
        callView.setTextViewText(R.id.call_title, "المُصلّي · الهاتف");
        callView.setTextViewText(R.id.call_message, "مكالمة واردة من تطبيق المُصلّي");
        callView.setTextViewText(R.id.call_prayer, isTest ? "اختبار التطبيق" : "الفرض: " + name);
        callView.setOnClickPendingIntent(R.id.call_reject, rejectPi);
        callView.setOnClickPendingIntent(R.id.call_answer, fullPi);

        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(context, "prayer_call_alerts_v2")
            : new Notification.Builder(context);
        Notification notification = builder
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("المُصلّي · الهاتف")
            .setContentText(isTest ? "اختبار واجهة الاتصال والرنين" : "حان وقت صلاة " + name)
            .setCategory(Notification.CATEGORY_CALL)
            .setPriority(Notification.PRIORITY_MAX)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true).setAutoCancel(false).setShowWhen(false)
            .setFullScreenIntent(fullPi, true).setContentIntent(fullPi)
            .setCustomContentView(callView).setCustomBigContentView(callView)
            .setCustomHeadsUpContentView(callView).build();
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) manager.notify(isTest ? 987654 : name.hashCode(), notification);
        playThreeNotificationPulses();
    }

    private void playThreeNotificationPulses() {
        final ToneGenerator tone = new ToneGenerator(AudioManager.STREAM_NOTIFICATION, 78);
        Handler handler = new Handler(Looper.getMainLooper());
        for (int i = 0; i < 3; i++) {
            final int delay = i * 720;
            handler.postDelayed(() -> tone.startTone(ToneGenerator.TONE_PROP_BEEP, 180), delay);
        }
        handler.postDelayed(() -> tone.release(), 2300);
    }
}