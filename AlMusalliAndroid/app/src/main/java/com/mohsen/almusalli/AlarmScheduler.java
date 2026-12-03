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
    public static final String TEST_KEY = "__ALMUSALLI_TEST_CALL__";

    private static PendingIntent pending(Context context, String name, long when, boolean test) {
        Intent intent = new Intent(context, PrayerAlarmReceiver.class)
            .putExtra("prayer", name)
            .putExtra("scheduledAt", when)
            .putExtra("isTest", test);
        int requestCode = test ? 987654 : name.hashCode();
        int flags = PendingIntent.FLAG_UPDATE_CURRENT |
            (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        return PendingIntent.getBroadcast(context, requestCode, intent, flags);
    }

    private static boolean set(Context context, String name, long when, boolean test) {
        if (name == null || name.trim().isEmpty() || when <= System.currentTimeMillis()) return false;
        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (manager == null) return false;
        if (Build.VERSION.SDK_INT >= 31 && !manager.canScheduleExactAlarms()) return false;
        PendingIntent operation = pending(context, name, when, test);
        try {
            if (Build.VERSION.SDK_INT >= 23) manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, operation);
            else manager.setExact(AlarmManager.RTC_WAKEUP, when, operation);
            if (!test) context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(name, when).apply();
            return true;
        } catch (SecurityException ignored) {
            return false;
        }
    }

    public static boolean schedule(Context context, String name, long when) {
        return set(context, name, when, false);
    }

    public static boolean scheduleTest(Context context, long when) {
        return set(context, TEST_KEY, when, true);
    }

    public static void cancelTest(Context context) {
        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (manager != null) manager.cancel(pending(context, TEST_KEY, 0, true));
    }

    public static void cancel(Context context, String name) {
        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (manager != null) manager.cancel(pending(context, name, 0, false));
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(name).apply();
    }

    public static void scheduleNextDay(Context context, String name, long scheduledAt) {
        Calendar next = Calendar.getInstance();
        if (scheduledAt > 0) next.setTimeInMillis(scheduledAt);
        else next.setTimeInMillis(System.currentTimeMillis());
        next.add(Calendar.DAY_OF_YEAR, 1);
        while (next.getTimeInMillis() <= System.currentTimeMillis() + 60000L) next.add(Calendar.DAY_OF_YEAR, 1);
        schedule(context, name, next.getTimeInMillis());
    }

    // Called only after boot/time changes: preserve a still-future alarm instead of pushing it to tomorrow.
    public static void restore(Context context) {
        Map<String, ?> saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getAll();
        for (Map.Entry<String, ?> entry : saved.entrySet()) {
            if (!(entry.getValue() instanceof Long)) continue;
            long when = (Long) entry.getValue();
            if (when <= System.currentTimeMillis() + 60000L) {
                Calendar next = Calendar.getInstance();
                next.setTimeInMillis(when);
                do { next.add(Calendar.DAY_OF_YEAR, 1); }
                while (next.getTimeInMillis() <= System.currentTimeMillis() + 60000L);
                when = next.getTimeInMillis();
            }
            schedule(context, entry.getKey(), when);
        }
    }
    private AlarmScheduler() {}
}