package com.mohsen.almusalli;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;

public final class AlarmSoundPlayer {
    private static Ringtone active;

    public static synchronized void start(Context context) {
        stop();
        try {
            String saved = context.getSharedPreferences("prayer_alarm_sound", Context.MODE_PRIVATE).getString("uri", "");
            Uri uri = saved == null || saved.isEmpty() ? RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE) : Uri.parse(saved);
            if (uri == null) uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            active = RingtoneManager.getRingtone(context.getApplicationContext(), uri);
            if (active == null) return;
            AudioAttributes attrs = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
            active.setAudioAttributes(attrs);
            if (Build.VERSION.SDK_INT >= 28) active.setLooping(true);
            active.play();
        } catch (Exception ignored) { active = null; }
    }

    public static synchronized void stop() {
        try { if (active != null && active.isPlaying()) active.stop(); } catch (Exception ignored) {}
        active = null;
    }
    private AlarmSoundPlayer() {}
}