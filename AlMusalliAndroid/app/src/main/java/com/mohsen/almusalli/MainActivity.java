package com.mohsen.almusalli;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.provider.OpenableColumns;
import android.speech.RecognizerIntent;
import android.webkit.*;
import android.view.*;
import android.widget.*;

public class MainActivity extends Activity {
    private WebView web;
    private static final int PICK_ALARM_TONE = 7421;
    private static final int VOICE_INPUT = 7422;

    public static String channelId(Context context) {
        String tone = context.getSharedPreferences("prayer_alarms", MODE_PRIVATE)
            .getString("alarm_tone_uri", "");
        return tone == null || tone.isEmpty() ? "prayer_call_alerts_default" :
            "prayer_call_alerts_" + Integer.toHexString(tone.hashCode());
    }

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
        createChannel(this);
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

    public static void createChannel(Context context) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            String id = channelId(context);
            if (manager.getNotificationChannel(id) == null) {
                NotificationChannel channel = new NotificationChannel(
                    id, "مكالمات تنبيه الصلاة", NotificationManager.IMPORTANCE_HIGH);
                channel.setDescription("إشعار منبثق عالي الأهمية لمكالمة تنبيه الصلاة");
                channel.setImportance(NotificationManager.IMPORTANCE_HIGH);
                channel.enableVibration(false);
                channel.setVibrationPattern(new long[]{0});
                channel.setShowBadge(false);
                channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
                String savedTone = context.getSharedPreferences("prayer_alarms", MODE_PRIVATE)
                    .getString("alarm_tone_uri", "");
                Uri ringtone = savedTone == null || savedTone.isEmpty()
                    ? RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    : Uri.parse(savedTone);
                AudioAttributes audio = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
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
            checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.RECORD_AUDIO);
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
        if (requestCode == 42 && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) launchVoiceRecognition();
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
        @JavascriptInterface public void startVoiceInput() {
            runOnUiThread(() -> {
                if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 42);
                    return;
                }
                launchVoiceRecognition();
            });
        }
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
                NotificationChannel channel = nm.getNotificationChannel(channelId(MainActivity.this));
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
        @JavascriptInterface public String getAlarmToneName() {
            return getSharedPreferences("prayer_alarms", MODE_PRIVATE).getString("alarm_tone_name", "");
        }
        @JavascriptInterface public void chooseAlarmTone() {
            runOnUiThread(() -> {
                try {
                    Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    pick.addCategory(Intent.CATEGORY_OPENABLE);
                    pick.setType("*/*");
                    pick.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"audio/mpeg", "audio/mp3"});
                    pick.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                    startActivityForResult(pick, PICK_ALARM_TONE);
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "تعذر فتح مدير الملفات", Toast.LENGTH_SHORT).show();
                }
            });
        }
        @JavascriptInterface public void openNotificationSettings() {
            runOnUiThread(() -> {
                try {
                    Intent i = new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())
                        .putExtra(Settings.EXTRA_CHANNEL_ID, channelId(MainActivity.this));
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

    private void launchVoiceRecognition() {
        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA");
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "تحدث إلى رفيق المُصلّي");
            startActivityForResult(intent, VOICE_INPUT);
        } catch (Exception e) {
            if (web != null) web.evaluateJavascript("onNativeVoiceResult('')", null);
            Toast.makeText(this, "خدمة التعرف الصوتي غير متاحة على الجهاز", Toast.LENGTH_SHORT).show();
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == VOICE_INPUT) {
            String spoken = "";
            if (resultCode == RESULT_OK && data != null) {
                java.util.ArrayList<String> matches = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                if (matches != null && !matches.isEmpty()) spoken = matches.get(0);
            }
            if (web != null) web.evaluateJavascript("onNativeVoiceResult(" + org.json.JSONObject.quote(spoken) + ")", null);
            return;
        }
        if (requestCode != PICK_ALARM_TONE || resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        String displayName = "ملف MP3";
        Cursor cursor = null;
        try {
            int flags = data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            getContentResolver().takePersistableUriPermission(uri, flags);
        } catch (Exception ignored) {}
        try {
            cursor = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) displayName = cursor.getString(index);
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) cursor.close();
        }
        String mime = getContentResolver().getType(uri);
        if ((displayName == null || !displayName.toLowerCase(java.util.Locale.ROOT).endsWith(".mp3")) &&
            (mime == null || !(mime.equalsIgnoreCase("audio/mpeg") || mime.equalsIgnoreCase("audio/mp3")))) {
            Toast.makeText(this, "اختر ملف MP3 فقط", Toast.LENGTH_LONG).show();
            return;
        }
        getSharedPreferences("prayer_alarms", MODE_PRIVATE).edit()
            .putString("alarm_tone_uri", uri.toString())
            .putString("alarm_tone_name", displayName == null ? "ملف MP3" : displayName).apply();
        createChannel(this);
        if (web != null) web.evaluateJavascript("if(window.onAlarmToneSelected) onAlarmToneSelected(" +
            org.json.JSONObject.quote(displayName == null ? "ملف MP3" : displayName) + ");", null);
        Toast.makeText(this, "تم حفظ نغمة التنبيه", Toast.LENGTH_SHORT).show();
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