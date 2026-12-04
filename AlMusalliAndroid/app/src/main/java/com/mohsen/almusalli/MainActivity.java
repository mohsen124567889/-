package com.mohsen.almusalli;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.webkit.*;
import android.view.*;
import android.widget.*;

public class MainActivity extends Activity {
    private WebView web;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(android.graphics.Color.rgb(5,42,31));
        getWindow().setNavigationBarColor(android.graphics.Color.rgb(5,25,20));
        getWindow().getDecorView().setSystemUiVisibility(0);
        if (Build.VERSION.SDK_INT >= 29) {
            getWindow().setNavigationBarContrastEnforced(false);
            getWindow().setStatusBarContrastEnforced(false);
        }

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(android.graphics.Color.rgb(5,25,20));
        web = new WebView(this);
        web.setBackgroundColor(android.graphics.Color.rgb(5,25,20));
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.setVerticalScrollBarEnabled(false);
        web.setHorizontalScrollBarEnabled(false);
        web.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setGeolocationEnabled(true);
        settings.setDefaultTextEncodingName("UTF-8");
        settings.setLoadWithOverviewMode(false);
        settings.setUseWideViewPort(true);
        settings.setTextZoom(100);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
                callback.invoke(origin, true, false);
            }
        });
        web.addJavascriptInterface(new NativeBridge(), "AlMusalli");
        root.addView(web, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(root);
        web.loadUrl("file:///android_asset/index.html");
        createChannel();
        requestRuntimePermissions();
        requestExactAlarmPermission();
    }

    @Override protected void onResume() {
        super.onResume();
        // Once exact-alarm access is granted, continue to the full-screen-intent permission if needed.
        if (Build.VERSION.SDK_INT >= 31) {
            AlarmManager am = (AlarmManager)getSystemService(ALARM_SERVICE);
            if (am != null && am.canScheduleExactAlarms()) requestExactAlarmPermission();
        }
        if (web != null) web.evaluateJavascript(
            "if (typeof scheduleAll === 'function') scheduleAll();", null);
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager.getNotificationChannel("prayer_call_alerts_v4") == null) {
                NotificationChannel channel = new NotificationChannel(
                    "prayer_call_alerts_v4", "مكالمات تنبيه الصلاة", NotificationManager.IMPORTANCE_HIGH);
                channel.setDescription("إشعار منبثق عالي الأهمية لمكالمة تنبيه الصلاة");
                channel.setImportance(NotificationManager.IMPORTANCE_HIGH);
                channel.enableVibration(false);
                channel.setVibrationPattern(new long[]{0});
                channel.setShowBadge(false);
                channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
                Uri ringtone = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
                AudioAttributes audio = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
                channel.setSound(ringtone, audio);
                manager.createNotificationChannel(channel);
            }
        }
    }

    private boolean fullScreenSettingsPrompted = false;

    private void requestRuntimePermissions() {
        java.util.ArrayList<String> needed = new java.util.ArrayList<>();
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        if (Build.VERSION.SDK_INT >= 23 &&
            checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.ACCESS_FINE_LOCATION);
            needed.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        }
        if (!needed.isEmpty()) requestPermissions(needed.toArray(new String[0]), 41);
        else requestExactAlarmPermission();
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 41) requestExactAlarmPermission();
    }

    private void requestExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= 31) {
            AlarmManager alarmManager = (AlarmManager)getSystemService(ALARM_SERVICE);
            if (!alarmManager.canScheduleExactAlarms()) {
                try {
                    startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:" + getPackageName())));
                } catch (Exception ignored) {}
                return;
            }
        }
        if (Build.VERSION.SDK_INT >= 34 && !fullScreenSettingsPrompted &&
            !getSystemService(NotificationManager.class).canUseFullScreenIntent()) {
            fullScreenSettingsPrompted = true;
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                    Uri.parse("package:" + getPackageName())));
            } catch (Exception ignored) {}
        }
    }

    public class NativeBridge {
        @JavascriptInterface public void savePrayerLocation(double latitude, double longitude, int method) {
            OfflinePrayerCalculator.saveLocation(MainActivity.this, latitude, longitude, method);
        }
        @JavascriptInterface public void schedulePrayer(String name, long whenMillis) {
            AlarmScheduler.schedule(MainActivity.this, name, whenMillis);
        }
        @JavascriptInterface public void cancelPrayer(String name) {
            AlarmScheduler.cancel(MainActivity.this, name);
        }
        @JavascriptInterface public boolean scheduleTest(long whenMillis) {
            return AlarmScheduler.scheduleTest(MainActivity.this, whenMillis);
        }
        @JavascriptInterface public String scheduleTestStatus(long whenMillis) {
            if (whenMillis <= System.currentTimeMillis()) return "وقت الاختبار غير صالح؛ اختر وقتاً قادماً";
            boolean exact = Build.VERSION.SDK_INT < 31 ||
                ((AlarmManager)getSystemService(ALARM_SERVICE)).canScheduleExactAlarms();
            boolean ok = AlarmScheduler.scheduleTest(MainActivity.this, whenMillis);
            if (!ok) return "تعذرت جدولة الاختبار. افتح صلاحية المنبهات والتذكيرات وحاول مجدداً";
            return exact ? "تم جدولة الاختبار بدقة في " +
                new java.text.SimpleDateFormat("hh:mm a", new java.util.Locale("ar")).format(new java.util.Date(whenMillis)) :
                "تمت الجدولة بوضع التوافق؛ قد يتأخر التنبيه حتى تسمح بصلاحية المنبهات الدقيقة";
        }
        @JavascriptInterface public void cancelTest() {
            AlarmScheduler.cancelTest(MainActivity.this);
        }
        @JavascriptInterface public String alarmDiagnostics() {
            AlarmManager am = (AlarmManager)getSystemService(ALARM_SERVICE);
            boolean exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
            boolean notifications = Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
            boolean full = Build.VERSION.SDK_INT < 34 || getSystemService(NotificationManager.class).canUseFullScreenIntent();
            NotificationManager nm = getSystemService(NotificationManager.class);
            boolean appNotifications = Build.VERSION.SDK_INT < 24 || nm.areNotificationsEnabled();
            String channelState = "غير معروف";
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel channel = nm.getNotificationChannel("prayer_call_alerts_v4");
                channelState = channel == null ? "غير منشأ" :
                    (channel.getImportance() == NotificationManager.IMPORTANCE_NONE ? "محظور" :
                    (channel.getImportance() >= NotificationManager.IMPORTANCE_HIGH ? "مفعّل ومنبثق" : "مفعّل دون نافذة منبثقة"));
            }
            boolean batteryOptimized = Build.VERSION.SDK_INT < 23 ||
                ((android.os.PowerManager)getSystemService(POWER_SERVICE)).isIgnoringBatteryOptimizations(getPackageName());
            return "المنبه الدقيق: " + (exact ? "مسموح" : "غير مسموح") +
                " | إذن الإشعارات: " + (notifications ? "مسموح" : "غير مسموح") +
                " | إشعارات التطبيق: " + (appNotifications ? "مفعّلة" : "محظورة") +
                " | قناة التنبيه: " + channelState +
                " | شاشة الاتصال: " + (full ? "مسموح" : "غير مسموح") +
                " | البطارية: " + (batteryOptimized ? "غير مقيّدة" : "قد تقيّد الخلفية");
        }
        @JavascriptInterface public void openAlarmSettings() {
            runOnUiThread(() -> requestExactAlarmPermission());
        }
        @JavascriptInterface public void openNotificationSettings() {
            runOnUiThread(() -> {
                try {
                    Intent i = new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())
                        .putExtra(Settings.EXTRA_CHANNEL_ID, "prayer_call_alerts_v4");
                    startActivity(i);
                } catch (Exception ignored) {
                    try { startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())); }
                    catch (Exception ignoredAgain) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
                }
            });
        }
        @JavascriptInterface public void openBatterySettings() {
            runOnUiThread(() -> {
                try { startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); }
                catch (Exception ignored) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
            });
        }
        @JavascriptInterface public String platformVersion() {
            return "Android " + Build.VERSION.RELEASE + " / Black Shark 5";
        }
        @JavascriptInterface public void keepScreenOn(boolean enabled) {
            runOnUiThread(() -> {
                if (enabled) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            });
        }
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        if (web != null) {
            web.stopLoading();
            web.loadUrl("about:blank");
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}