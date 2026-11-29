package com.mohsen.almusalli;

import android.app.Activity;
import android.app.NotificationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Vibrator;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import java.util.Locale;

public class AlarmFullScreenActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private float uiScale = 1f;
    private int gold = Color.rgb(218, 202, 160);
    private int bg = Color.rgb(3, 31, 24);
    private String prayer = "الصلاة";
    private int notificationId = -1;
    private PowerManager.WakeLock screenWakeLock;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (Build.VERSION.SDK_INT >= 27) setShowWhenLocked(true);
        if (Build.VERSION.SDK_INT >= 27) setTurnScreenOn(true);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON |
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED |
                WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON);
        wakeDisplayBriefly();
        applyImmersiveFullscreen();
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        applyImmersiveFullscreen();
        float screenHeightDp = getResources().getDisplayMetrics().heightPixels / getResources().getDisplayMetrics().density;
        uiScale = Math.max(0.78f, Math.min(1f, screenHeightDp / 850f));

        notificationId = getIntent().getIntExtra("notification_id", -1);
        prayer = getIntent().getStringExtra("prayer");
        if (prayer == null || prayer.trim().isEmpty()) prayer = "الصلاة";
        buildCallScreen();
        startPrayerAlert();
    }

    private void wakeDisplayBriefly() {
        try {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (pm != null) {
                screenWakeLock = pm.newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP, getPackageName() + ":PrayerScreen");
                screenWakeLock.acquire(90_000L);
            }
        } catch (Exception ignored) {}
    }

    private void applyImmersiveFullscreen() {
        final View decor = getWindow().getDecorView();
        decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) applyImmersiveFullscreen();
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    private TextView text(String value, float size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size * uiScale);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private void buildCallScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(24), dp(12), dp(24), dp(12));
        root.setBackgroundColor(bg);

        TextView time = text(new java.text.SimpleDateFormat("HH:mm", Locale.getDefault()).format(new java.util.Date()), 18, 0xffb7c9c1, false);
        root.addView(time, new LinearLayout.LayoutParams(-1, dp(34)));
        View spacerTop = new View(this);
        root.addView(spacerTop, new LinearLayout.LayoutParams(1, 0, 0.7f));

        TextView logo = text("☾", 58, gold, false);
        logo.setBackground(shape(0xff123f31, dp(38)));
        LinearLayout.LayoutParams lpLogo = new LinearLayout.LayoutParams(dp(142), dp(142));
        lpLogo.gravity = Gravity.CENTER;
        root.addView(logo, lpLogo);

        TextView app = text("المُصلّي", 38, Color.WHITE, true);
        LinearLayout.LayoutParams appLp = new LinearLayout.LayoutParams(-1, dp(76));
        appLp.topMargin = dp(20);
        root.addView(app, appLp);

        TextView headline = text("حان وقت الصلاة الآن", 27, gold, false);
        LinearLayout.LayoutParams headLp = new LinearLayout.LayoutParams(-1, dp(62));
        headLp.topMargin = dp(10);
        root.addView(headline, headLp);

        TextView prayerName = text("صلاة " + prayer, 24, gold, true);
        prayerName.setBackground(shape(0xff123f31, dp(48)));
        LinearLayout.LayoutParams prayerLp = new LinearLayout.LayoutParams(-2, dp(58));
        prayerLp.gravity = Gravity.CENTER;
        prayerLp.topMargin = dp(12);
        prayerName.setPadding(dp(28), 0, dp(28), 0);
        root.addView(prayerName, prayerLp);

        TextView dua = text("تقبّل الله طاعتكم", 19, 0xffc1d0c9, false);
        LinearLayout.LayoutParams duaLp = new LinearLayout.LayoutParams(-1, dp(54));
        duaLp.topMargin = dp(8);
        root.addView(dua, duaLp);

        View spacerMiddle = new View(this);
        root.addView(spacerMiddle, new LinearLayout.LayoutParams(1, 0, 0.7f));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER);
        actions.setWeightSum(2);
        actions.addView(actionColumn("✆", "رد", "تمت الصلاة", 0xff18a65a, true), new LinearLayout.LayoutParams(0, -2, 1));
        actions.addView(actionColumn("⌁", "إغلاق", "تجاهل التنبيه", 0xffd83d45, false), new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(actions, new LinearLayout.LayoutParams(-1, dp(196)));

        View spacerBottom = new View(this);
        root.addView(spacerBottom, new LinearLayout.LayoutParams(1, 0, 0.5f));
        root.addView(text("المُصلّي AlMusalli  •  تذكير الصلاة", 15, 0xff718d82, false), new LinearLayout.LayoutParams(-1, dp(38)));
        setContentView(root);
    }

    private LinearLayout actionColumn(String symbol, String title, String hint, int color, boolean answered) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        TextView circle = text(symbol, 48, Color.WHITE, true);
        circle.setBackground(shape(color, dp(100)));
        col.addView(circle, new LinearLayout.LayoutParams(dp(86), dp(86)));
        TextView label = text(title, 23, Color.WHITE, true);
        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(-1, dp(48));
        labelLp.topMargin = dp(8);
        col.addView(label, labelLp);
        col.addView(text(hint, 17, 0xffb7c9c1, false), new LinearLayout.LayoutParams(-1, dp(38)));
        col.setOnClickListener(v -> {
            if (answered) markPrayerDone();
            else closeAlarm();
        });
        return col;
    }

    private void startPrayerAlert() {
        // Vibration only. No ringtone, media playback, or text-to-speech.
        vibrate();
    }

    private void vibrate() {
        try {
            Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (v != null && v.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createWaveform(new long[]{0, 700, 350, 700}, 0));
                else v.vibrate(new long[]{0, 700, 350, 700}, 0);
            }
        } catch (Exception ignored) {}
    }

    private void stopAlert() {
        try {
            Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (v != null) v.cancel();
        } catch (Exception ignored) {}
    }

    private void markPrayerDone() {
        getSharedPreferences("prayer_history", MODE_PRIVATE).edit()
                .putLong(prayer, System.currentTimeMillis()).apply();
        stopAlert();
        finish();
    }

    private void closeAlarm() {
        stopAlert();
        finish();
    }

    private int dp(int value) { return (int) (value * uiScale * getResources().getDisplayMetrics().density + 0.5f); }

    @Override protected void onDestroy() {
        stopAlert();
        try { if (screenWakeLock != null && screenWakeLock.isHeld()) screenWakeLock.release(); } catch (Exception ignored) {}
        if (notificationId != -1) {
            NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (manager != null) manager.cancel(notificationId);
        }
        super.onDestroy();
    }
}