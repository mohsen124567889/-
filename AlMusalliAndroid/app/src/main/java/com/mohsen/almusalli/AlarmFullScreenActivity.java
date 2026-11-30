package com.mohsen.almusalli;

import android.app.Activity;
import android.app.NotificationManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AlarmFullScreenActivity extends Activity {
    private TextToSpeech tts;
    private String prayer = "الصلاة";
    private boolean ttsReady = false;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        String value = getIntent().getStringExtra("prayer");
        if (value != null && !value.trim().isEmpty()) prayer = value;

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON |
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED |
            WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD |
            WindowManager.LayoutParams.FLAG_FULLSCREEN);
        if (android.os.Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }
        getWindow().setStatusBarColor(Color.rgb(3, 29, 22));
        getWindow().setNavigationBarColor(Color.rgb(3, 29, 22));
        getWindow().getDecorView().setSystemUiVisibility(
            android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
            android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY |
            android.view.View.SYSTEM_UI_FLAG_FULLSCREEN);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(25), dp(24), dp(25), dp(24));
        GradientDrawable background = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.rgb(10, 58, 42), Color.rgb(3, 24, 19), Color.rgb(2, 17, 14)});
        root.setBackground(background);

        root.addView(text("تنبيه صلاة وارد", 14, Color.rgb(218, 190, 126), false), params(-2, dp(30)));
        root.addView(text("۞", 74, Color.rgb(225, 190, 112), true), params(-2, dp(104)));
        root.addView(text("المُصلّي", 34, Color.WHITE, true), params(-2, dp(50)));
        root.addView(text("حان وقت الصلاة الآن", 17, Color.rgb(195, 216, 204), false), params(-2, dp(36)));
        root.addView(text(prayer, 31, Color.rgb(245, 222, 169), true), params(-2, dp(54)));
        root.addView(text(new SimpleDateFormat("hh:mm", Locale.forLanguageTag("ar")).format(new Date()),
            21, Color.WHITE, true), params(-2, dp(42)));
        root.addView(text("حيّ على الصلاة • تقبّل الله طاعتكم", 14, Color.rgb(174, 197, 182), false),
            params(-2, dp(42)));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER);
        actions.setPadding(0, dp(25), 0, dp(14));
        TextView done = action("✓", "تمت الصلاة", Color.rgb(31, 151, 91));
        TextView ignore = action("×", "تجاهل", Color.rgb(185, 55, 57));
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(0, dp(112), 1f);
        buttonParams.setMargins(dp(7), 0, dp(7), 0);
        actions.addView(done, buttonParams);
        actions.addView(ignore, buttonParams);
        root.addView(actions, params(-1, dp(142)));
        root.addView(text("المُصلّي  |  رفيقك إلى الصلاة", 12, Color.rgb(132, 163, 145), false),
            params(-2, dp(30)));

        setContentView(root);
        done.setOnClickListener(v -> markPrayerDone());
        ignore.setOnClickListener(v -> closeAlert());
        initSpeech();
    }

    private void initSpeech() {
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int result = tts.setLanguage(new Locale("ar"));
                ttsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED;
            }
        });
        if (tts != null) {
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override public void onStart(String id) {}
                @Override public void onDone(String id) { runOnUiThread(() -> finish()); }
                @Override public void onError(String id) { runOnUiThread(() -> finish()); }
            });
        }
    }

    private void markPrayerDone() {
        cancelNotification();
        if (tts != null && ttsReady) {
            int result = tts.speak("حان وقت الصلاة المحددة، تقبل الله منا ومنكم صالح الأعمال",
                TextToSpeech.QUEUE_FLUSH, null, "prayer_done");
            if (result == TextToSpeech.ERROR) finish();
        } else finish();
    }

    private void closeAlert() {
        cancelNotification();
        finish();
    }

    private void cancelNotification() {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) manager.cancel(prayer.hashCode());
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private TextView action(String symbol, String label, int color) {
        TextView view = new TextView(this);
        view.setText(symbol + "\\n" + label);
        view.setTextSize(17);
        view.setTextColor(Color.WHITE);
        view.setGravity(Gravity.CENTER);
        view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setContentDescription(label);
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(30));
        view.setBackground(shape);
        view.setElevation(dp(6));
        return view;
    }

    private LinearLayout.LayoutParams params(int width, int height) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(width, height);
        p.gravity = Gravity.CENTER_HORIZONTAL;
        return p;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override protected void onDestroy() {
        if (tts != null) { tts.stop(); tts.shutdown(); }
        super.onDestroy();
    }
}
