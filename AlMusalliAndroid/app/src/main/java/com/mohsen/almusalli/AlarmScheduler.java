package com.mohsen.almusalli;

import android.app.*;
import android.content.*;
import android.os.Build;
import java.util.Calendar;
import java.util.Map;

public final class AlarmScheduler {
    private static final String PREFS = "prayer_alarms";
    private static final String CLOCKS = "prayer_alarm_clocks";

    private static PendingIntent pending(Context c, String name) {
        Intent i = new Intent(c, PrayerAlarmReceiver.class).putExtra("prayer", name);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT
                | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        return PendingIntent.getBroadcast(c, name.hashCode(), i, flags);
    }

    public static void schedule(Context c, String name, long when) {
        if (when <= System.currentTimeMillis()) return;

        Calendar target = Calendar.getInstance();
        target.setTimeInMillis(when);
        String clock = String.format(java.util.Locale.US, "%02d:%02d",
                target.get(Calendar.HOUR_OF_DAY), target.get(Calendar.MINUTE));

        c.getSharedPreferences(PREFS, 0).edit().putLong(name, when).apply();
        c.getSharedPreferences(CLOCKS, 0).edit().putString(name, clock).apply();

        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi = pending(c, name);
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, when, pi);
            }
        } catch (SecurityException ignored) {
            // The user may have disabled exact-alarm access in Android settings.
        }
    }

    public static void cancel(Context c, String name) {
        ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).cancel(pending(c, name));
        c.getSharedPreferences(PREFS, 0).edit().remove(name).apply();
        c.getSharedPreferences(CLOCKS, 0).edit().remove(name).apply();
    }

    private static long nextDailyTime(String clock) {
        try {
            String[] parts = clock.split(":");
            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);
            Calendar next = Calendar.getInstance();
            next.set(Calendar.HOUR_OF_DAY, hour);
            next.set(Calendar.MINUTE, minute);
            next.set(Calendar.SECOND, 0);
            next.set(Calendar.MILLISECOND, 0);
            if (next.getTimeInMillis() <= System.currentTimeMillis()) {
                next.add(Calendar.DAY_OF_YEAR, 1);
            }
            return next.getTimeInMillis();
        } catch (Exception ignored) {
            return 0L;
        }
    }

    public static void restore(Context c) {
        SharedPreferences alarms = c.getSharedPreferences(PREFS, 0);
        SharedPreferences clocks = c.getSharedPreferences(CLOCKS, 0);
        Map<String, ?> saved = alarms.getAll();
        for (String name : saved.keySet()) {
            String clock = clocks.getString(name, null);
            long when = clock == null ? alarms.getLong(name, 0L) : nextDailyTime(clock);
            if (when > System.currentTimeMillis()) {
                schedule(c, name, when);
            }
        }
    }
}
