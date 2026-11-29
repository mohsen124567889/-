package com.mohsen.almusalli;

import android.app.*;
import android.content.*;
import android.media.AudioManager;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;

public class PrayerAlarmReceiver extends BroadcastReceiver {
    private static final String CHANNEL = "prayer_calls_v2";

    @Override public void onReceive(Context context, Intent intent) {
        String name = intent.getStringExtra("prayer");
        if (name == null) name = "الصلاة";

        Intent full = new Intent(context, AlarmFullScreenActivity.class)
                .putExtra("prayer", name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        int requestCode = name.hashCode() + 1000;
        PendingIntent fullPi = PendingIntent.getActivity(context, requestCode, full,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));

        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, CHANNEL) : new Notification.Builder(context);
        builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("المُصلّي")
                .setContentText("حان وقت صلاة " + name + " الآن")
                .setCategory(Notification.CATEGORY_ALARM)
                .setPriority(Notification.PRIORITY_MAX)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setAutoCancel(false)
                .setFullScreenIntent(fullPi, true)
                .setContentIntent(fullPi);

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) manager.notify(requestCode, builder.build());

        AudioManager audio = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        if (audio != null && audio.getRingerMode() != AudioManager.RINGER_MODE_NORMAL) {
            try {
                Vibrator vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
                if (vibrator != null && vibrator.hasVibrator()) {
                    if (Build.VERSION.SDK_INT >= 26)
                        vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0, 650, 300, 650}, 0));
                    else vibrator.vibrate(new long[]{0, 650, 300, 650}, 0);
                }
            } catch (Exception ignored) {}
        }

        // Keep the next daily reminder armed; the app refreshes exact prayer times when opened.
        AlarmScheduler.schedule(context, name, System.currentTimeMillis() + 24L * 60L * 60L * 1000L);
    }
}