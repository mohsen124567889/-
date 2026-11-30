package com.mohsen.almusalli;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import java.util.Calendar;
import java.util.Map;

public final class AlarmScheduler {
    private static final String PREFS = "prayer_alarms";

    private static PendingIntent pending(Context context, String name, long when) {
        Intent intent = new Intent(context, PrayerAlarmReceiver.class)
            .putExtra("prayer", name)
            .putExtra("scheduledAt", when);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT |
            (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        return PendingIntent.getBroadcast(context, name.hashCode(), intent, flags);
    }

    public static void schedule(Context context, String name, long when) {
        if (name == null || name.trim().isEmpty() || when <= System.currentTimeMillis()) return;
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putLong(name, when).apply();
        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        PendingIntent operation = pending(context, name, when);
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, operation);
            } else {
                manager.setExact(AlarmManager.RTC_WAKEUP, when, operation);
            }
        } catch (SecurityException ignored) {
            // The user must grant exact-alarm access in Android settings.
        }
    }

    public static void cancel(Context context, String name) {
        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        manager.cancel(pending(context, name, 0));
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(name).apply();
    }

    public static void scheduleNextDay(Context context, String name, long scheduledAt) {
        Calendar next = Calendar.getInstance();
        if (scheduledAt > 0) next.setTimeInMillis(scheduledAt);
        else next.setTimeInMillis(System.currentTimeMillis());
        next.add(Calendar.DAY_OF_YEAR, 1);
        while (next.getTimeInMillis() <= System.currentTimeMillis() + 60000L) {
            next.add(Calendar.DAY_OF_YEAR, 1);
        }
        schedule(context, name, next.getTimeInMillis());
    }

    public static void restore(Context context) {
        Map<String, ?> saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getAll();
        for (Map.Entry<String, ?> entry : saved.entrySet()) {
            if (!(entry.getValue() instanceof Long)) continue;
            long when = (Long) entry.getValue();
            Calendar next = Calendar.getInstance();
            next.setTimeInMillis(when);
            while (next.getTimeInMillis() <= System.currentTimeMillis() + 60000L) {
                next.add(Calendar.DAY_OF_YEAR, 1);
            }
            schedule(context, entry.getKey(), next.getTimeInMillis());
        }
    }

    private AlarmScheduler() {}
}
