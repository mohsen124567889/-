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
    private static final int REQUEST_ALARM_TONE = 7042;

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
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                String js = "(function(){var s=document.querySelector('#settings .card.section');if(!s||document.getElementById('manualAlarmToneBtn'))return;var wrap=document.createElement('div');wrap.id='manualAlarmSoundControls';wrap.style.cssText='margin:12px 0;padding:14px;border-radius:14px;background:rgba(255,255,255,.055)';var b=document.createElement('button');b.id='manualAlarmToneBtn';b.className='btn secondary';b.style.cssText='display:block;width:100%;margin:0 0 8px';b.textContent='اختيار صوت الأذان';b.onclick=function(){window.AlMusalli&&window.AlMusalli.chooseAlarmSound()};var t=document.createElement('p');t.id='manualAlarmToneLabel';t.className='small muted';t.textContent=window.AlMusalli?window.AlMusalli.alarmSoundName():'';var lab=document.createElement('label');lab.textContent='مستوى صوت التنبيه';lab.style.cssText='display:block;margin:12px 0 6px;font-weight:600';var row=document.createElement('div');row.style.cssText='display:flex;align-items:center;gap:10px';var slider=document.createElement('input');slider.type='range';slider.min='0';slider.max='100';slider.step='5';slider.value=window.AlMusalli?window.AlMusalli.alarmVolume():25;slider.style.cssText='flex:1;accent-color:#c9ad72;min-width:0';var value=document.createElement('span');value.id='alarmVolumeValue';value.textContent=slider.value+'%';value.style.cssText='min-width:42px;text-align:center';slider.oninput=function(){value.textContent=this.value+'%';if(window.AlMusalli)window.AlMusalli.setAlarmVolume(Number(this.value))};row.appendChild(slider);row.appendChild(value);wrap.appendChild(b);wrap.appendChild(t);wrap.appendChild(lab);wrap.appendChild(row);var hint=document.createElement('p');hint.className='small muted';hint.textContent='الصوت الافتراضي منخفض ويمكنك رفعه أو خفضه هنا.';hint.style.margin='6px 0 0';wrap.appendChild(hint);var test=s.querySelector('.card.section');if(test)test.insertAdjacentElement('beforebegin',wrap);else s.appendChild(wrap)})();";
                view.evaluateJavascript(js, null);
            }
        });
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
        // Re-apply prayer alarms after the user returns from Android's exact-alarm settings.
        if (web != null) web.evaluateJavascript(
            "if (typeof scheduleAll === 'function') scheduleAll();", null);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_ALARM_TONE && resultCode == RESULT_OK && data != null) {
            Uri picked = data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
            if (picked == null) picked = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            getSharedPreferences("prayer_alarm_sound", MODE_PRIVATE).edit()
                .putString("uri", picked == null ? "" : picked.toString()).apply();
            if (web != null) web.evaluateJavascript(
                "var e=document.getElementById('manualAlarmToneLabel');if(e&&window.AlMusalli)e.textContent=window.AlMusalli.alarmSoundName();", null);
            Toast.makeText(this, "تم حفظ نغمة التنبيه", Toast.LENGTH_SHORT).show();
        }
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager.getNotificationChannel("prayer_call_alerts_v2") == null) {
                NotificationChannel channel = new NotificationChannel(
                    "prayer_call_alerts_v2", "مكالمات تنبيه الصلاة", NotificationManager.IMPORTANCE_HIGH);
                channel.setDescription("واجهة مكالمة كاملة عند دخول وقت الصلاة");
                channel.enableVibration(false);
                channel.setVibrationPattern(new long[]{0});
                channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
                Uri ringtone = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
                AudioAttributes audio = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
                channel.setSound(null, null);
                manager.createNotificationChannel(channel);
            }
        }
    }

    private void requestRuntimePermissions() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 41);
        }
        if (Build.VERSION.SDK_INT >= 23 &&
            checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 42);
        }
    }

    private void requestExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= 31) {
            AlarmManager alarmManager = (AlarmManager)getSystemService(ALARM_SERVICE);
            if (!alarmManager.canScheduleExactAlarms()) {
                try {
                    startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:" + getPackageName())));
                } catch (Exception ignored) {}
            }
        }
        if (Build.VERSION.SDK_INT >= 34 &&
            !getSystemService(NotificationManager.class).canUseFullScreenIntent()) {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                    Uri.parse("package:" + getPackageName())));
            } catch (Exception ignored) {}
        }
    }

    public class NativeBridge {
        @JavascriptInterface public void chooseAlarmSound() {
            runOnUiThread(() -> {
                Intent pick = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER);
                pick.putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM);
                pick.putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "اختر نغمة تنبيه الصلاة");
                pick.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true);
                pick.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false);
                String saved = getSharedPreferences("prayer_alarm_sound", MODE_PRIVATE).getString("uri", "");
                if (saved != null && !saved.isEmpty()) pick.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(saved));
                startActivityForResult(pick, REQUEST_ALARM_TONE);
            });
        }
        @JavascriptInterface public int alarmVolume() {
            return Math.round(AlarmSoundPlayer.getVolume(MainActivity.this) * 100f);
        }
        @JavascriptInterface public void setAlarmVolume(int percent) {
            AlarmSoundPlayer.setVolume(MainActivity.this, Math.max(0, Math.min(100, percent)) / 100f);
        }
        @JavascriptInterface public String alarmSoundName() {
            String saved = getSharedPreferences("prayer_alarm_sound", MODE_PRIVATE).getString("uri", "");
            Uri uri = saved == null || saved.isEmpty() ? RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) : Uri.parse(saved);
            if (uri == null) return "صوت الأذان: الافتراضية";
            android.media.Ringtone tone = RingtoneManager.getRingtone(MainActivity.this, uri);
            return "صوت الأذان: " + (tone == null ? "المحددة" : tone.getTitle(MainActivity.this));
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
        @JavascriptInterface public void cancelTest() {
            AlarmScheduler.cancelTest(MainActivity.this);
        }
        @JavascriptInterface public String alarmDiagnostics() {
            AlarmManager am = (AlarmManager)getSystemService(ALARM_SERVICE);
            boolean exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
            boolean notifications = Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
            boolean full = Build.VERSION.SDK_INT < 34 || getSystemService(NotificationManager.class).canUseFullScreenIntent();
            return "المنبهات الدقيقة: " + (exact ? "مسموح" : "غير مسموح") +
                " | الإشعارات: " + (notifications ? "مسموح" : "غير مسموح") +
                " | شاشة الاتصال الكاملة: " + (full ? "مسموح" : "قد يمنعها النظام");
        }
        @JavascriptInterface public void openAlarmSettings() {
            runOnUiThread(() -> requestExactAlarmPermission());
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