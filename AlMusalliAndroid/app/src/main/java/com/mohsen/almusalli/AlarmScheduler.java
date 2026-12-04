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
    private static final String TEST_AT = "__ALMUSALLI_TEST_AT__";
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

    // Exact alarms are preferred. If Android has not granted exact-alarm access,
    // keep a best-effort idle-allowed alarm instead of silently dropping the reminder.
    private static boolean set(Context context, String name, long when, boolean test) {
        if (name == null || name.trim().isEmpty() || when <= System.currentTimeMillis()) return false;
        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (manager == null) return false;
        PendingIntent operation = pending(context, name, when, test);
        try {
            if (Build.VERSION.SDK_INT >= 31 && !manager.canScheduleExactAlarms()) {
                if (Build.VERSION.SDK_INT >= 23) manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, operation);
                else manager.set(AlarmManager.RTC_WAKEUP, when, operation);
            } else if (Build.VERSION.SDK_INT >= 23) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, operation);
            } else {
                manager.setExact(AlarmManager.RTC_WAKEUP, when, operation);
            }
            if (!test) context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putLong(name, when).apply();
            return true;
        } catch (SecurityException exactDenied) {
            try {
                if (Build.VERSION.SDK_INT >= 23) manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, operation);
                else manager.set(AlarmManager.RTC_WAKEUP, when, operation);
                if (!test) context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().putLong(name, when).apply();
                return true;
            } catch (Exception ignored) {
                return false;
            }
        } catch (Exception ignored) {
            return false;
        }
    }

    public static boolean schedule(Context context, String name, long when) {
        return set(context, name, when, false);
    }

    public static boolean scheduleTest(Context context, long when) {
        if (when <= System.currentTimeMillis()) return false;
        boolean ok = set(context, TEST_KEY, when, true);
        if (ok) context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putLong(TEST_AT, when).apply();
        return ok;
    }

    public static void consumeTest(Context context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(TEST_AT).apply();
    }

    public static void cancelTest(Context context) {
        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (manager != null) manager.cancel(pending(context, TEST_KEY, 0, true));
        consumeTest(context);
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
        long when = OfflinePrayerCalculator.nextPrayerTimeMillis(context, name, next.getTimeInMillis());
        while (when <= System.currentTimeMillis() + 60000L) {
            next.add(Calendar.DAY_OF_YEAR, 1);
            when = OfflinePrayerCalculator.nextPrayerTimeMillis(context, name, next.getTimeInMillis());
        }
        schedule(context, name, when);
    }

    public static void restore(Context context) {
        Map<String, ?> saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getAll();
        for (Map.Entry<String, ?> entry : saved.entrySet()) {
            if (!(entry.getValue() instanceof Long)) continue;
            String key = entry.getKey();
            long when = (Long) entry.getValue();
            if (TEST_AT.equals(key)) {
                if (when > System.currentTimeMillis()) set(context, TEST_KEY, when, true);
                else consumeTest(context); // a test is one-shot; never repeat it after reboot
                continue;
            }
            // These are location/calculation settings, not alarms.
            if ("__LAT__".equals(key) || "__LON__".equals(key)) continue;
            if (when <= System.currentTimeMillis() + 60000L) {
                Calendar next = Calendar.getInstance();
                next.setTimeInMillis(when);
                do { next.add(Calendar.DAY_OF_YEAR, 1); }
                while (next.getTimeInMillis() <= System.currentTimeMillis() + 60000L);
                when = OfflinePrayerCalculator.nextPrayerTimeMillis(context, key, next.getTimeInMillis());
            }
            schedule(context, key, when);
        }
    }

    private AlarmScheduler() {}
}