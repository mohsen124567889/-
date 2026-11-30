package com.mohsen.almusalli;

import android.app.Activity;
import android.app.NotificationManager;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import java.util.Locale;

public class AlarmFullScreenActivity extends Activity {
    private TextToSpeech tts;
    private String prayer = "الصلاة";
    private boolean speaking = false;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prayer = getIntent().getStringExtra("prayer");
        if (prayer == null || prayer.trim().isEmpty()) prayer = "الصلاة";

        getWindow().addFlags(
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON |
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED |
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        );
        if (android.os.Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }
        getWindow().setStatusBarColor(Color.rgb(4, 35, 27));
        getWindow().setNavigationBarColor(Color.rgb(4, 35, 27));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(30), dp(34), dp(30), dp(34));
        root.setBackgroundColor(Color.rgb(4, 35, 27));

        TextView top = text("مكالمة تنبيه واردة", 14, Color.rgb(196, 190, 164), false);
        TextView icon = text("۞", 76, Color.rgb(224, 190, 105), true);
        TextView caller = text("المُصلّي", 34, Color.WHITE, true);
        TextView kind = text("تنبيه دخول وقت الصلاة", 16, Color.rgb(205, 215, 207), false);
        TextView prayerName = text("حان وقت صلاة " + prayer, 25, Color.WHITE, true);
        TextView hint = text("تقبّل الله طاعتكم", 16, Color.rgb(224, 190, 105), false);

        root.addView(top, params(LinearLayout.LayoutParams.WRAP_CONTENT, dp(28)));
        root.addView(icon, params(LinearLayout.LayoutParams.WRAP_CONTENT, dp(110)));
        root.addView(caller, params(LinearLayout.LayoutParams.WRAP_CONTENT, dp(52)));
        root.addView(kind, params(LinearLayout.LayoutParams.WRAP_CONTENT, dp(42)));
        root.addView(prayerName, params(LinearLayout.LayoutParams.WRAP_CONTENT, dp(62)));
        root.addView(hint, params(LinearLayout.LayoutParams.WRAP_CONTENT, dp(48)));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER);
        actions.setPadding(0, dp(34), 0, 0);

        TextView accept = action("✓", "تمت الصلاة", Color.rgb(34, 158, 91));
        TextView decline = action("×", "تجاهل", Color.rgb(196, 55, 55));
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(0, dp(112), 1f);
        ap.setMargins(dp(8), 0, dp(8), 0);
        actions.addView(accept, ap);
        actions.addView(decline, ap);
        root.addView(actions, params(LinearLayout.LayoutParams.MATCH_PARENT, dp(150)));

        TextView footer = text("المُصلّي • رفيقك إلى الصلاة", 13, Color.rgb(142, 166, 153), false);
        root.addView(footer, params(LinearLayout.LayoutParams.WRAP_CONTENT, dp(38)));
        setContentView(root);

        accept.setOnClickListener(v -> markPrayerDone());
        decline.setOnClickListener(v -> closeAlert());
        initSpeech();
    }

    private void initSpeech() {
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) tts.setLanguage(new Locale("ar"));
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
        if (tts != null && tts.getLanguage() != null) {
            speaking = true;
            int result = tts.speak("حان وقت الصلاة المحددة، تقبل الله منا ومنكم صالح الأعمال",
                TextToSpeech.QUEUE_FLUSH, null, "prayer_done");
            if (result == TextToSpeech.ERROR) finish();
        } else {
            finish();
        }
    }

    private void closeAlert() {
        cancelNotification();
        finish();
    }

    private void cancelNotification() {
        ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).cancel(prayer.hashCode());
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private TextView action(String symbol, String label, int color) {
        TextView t = new TextView(this);
        t.setText(symbol + "\n" + label);
        t.setTextSize(17);
        t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.CENTER);
        t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(28));
        t.setBackground(bg);
        t.setElevation(dp(5));
        return t;
    }

    private LinearLayout.LayoutParams params(int width, int height) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(width, height);
        p.gravity = Gravity.CENTER_HORIZONTAL;
        return p;
    }

    private int dp(int value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override protected void onDestroy() {
        if (tts != null) { tts.stop(); tts.shutdown(); }
        super.onDestroy();
    }
}