package com.mohsen.almusalli;

import android.app.Activity;
import android.app.NotificationManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;

public class AlarmFullScreenActivity extends Activity {
    private TextToSpeech tts;
    private String prayer = "الصلاة";
    private boolean ttsReady = false;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        readPrayer(getIntent());
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON |
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED |
            WindowManager.LayoutParams.FLAG_FULLSCREEN);
        if (android.os.Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }
        getWindow().setStatusBarColor(Color.rgb(3, 25, 20));
        getWindow().setNavigationBarColor(Color.rgb(3, 25, 20));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(26), dp(24), dp(26), dp(24));
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.rgb(8, 54, 40), Color.rgb(3, 24, 20), Color.rgb(2, 14, 12)}));

        ImageView icon = new ImageView(this);
        try { icon.setImageDrawable(getPackageManager().getApplicationIcon(getPackageName())); }
        catch (Exception ignored) {}
        GradientDrawable iconBg = new GradientDrawable();
        iconBg.setColor(Color.WHITE);
        iconBg.setShape(GradientDrawable.OVAL);
        icon.setBackground(iconBg);
        icon.setPadding(dp(13), dp(13), dp(13), dp(13));
        root.addView(icon, params(dp(112), dp(112)));

        root.addView(text("المُصلّي", 31, Color.WHITE, true), params(-1, dp(54)));
        root.addView(text("حان وقت الصلاة", 20, Color.rgb(218, 230, 222), false), params(-1, dp(42)));

        TextView prayerPill = text(prayer, 25, Color.WHITE, true);
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(Color.argb(48, 255, 255, 255));
        pill.setCornerRadius(dp(28));
        pill.setStroke(dp(1), Color.argb(100, 255, 255, 255));
        prayerPill.setBackground(pill);
        root.addView(prayerPill, params(dp(230), dp(58)));

        root.addView(text("المكالمة الواردة من المُصلّي", 14, Color.rgb(167, 194, 178), false),
            params(-1, dp(48)));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        actions.setGravity(Gravity.CENTER);
        actions.setPadding(0, dp(24), 0, dp(8));
        TextView reject = action("×", "رفض", Color.rgb(213, 48, 43));
        TextView answer = action("☎", "رد", Color.rgb(28, 145, 75));
        LinearLayout.LayoutParams button = new LinearLayout.LayoutParams(0, dp(88), 1f);
        button.setMargins(dp(7), 0, dp(7), 0);
        actions.addView(reject, new LinearLayout.LayoutParams(button));
        actions.addView(answer, new LinearLayout.LayoutParams(button));
        root.addView(actions, params(-1, dp(120)));
        setContentView(root);

        reject.setOnClickListener(v -> closeAlert());
        answer.setOnClickListener(v -> markPrayerDone());
        initSpeech();
    }

    @Override protected void onNewIntent(android.content.Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        readPrayer(intent);
    }

    private void readPrayer(android.content.Intent intent) {
        String value = intent == null ? null : intent.getStringExtra("prayer");
        if (value != null && !value.trim().isEmpty()) prayer = value;
    }

    private void initSpeech() {
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int result = tts.setLanguage(new Locale("ar"));
                ttsReady = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED;
            }
        });
        if (tts != null) tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override public void onStart(String id) {}
            @Override public void onDone(String id) { runOnUiThread(() -> finish()); }
            @Override public void onError(String id) { runOnUiThread(() -> finish()); }
        });
    }

    private void markPrayerDone() {
        cancelNotification();
        if (tts != null && ttsReady) {
            int result = tts.speak("حان وقت الصلاة المحددة، تقبل الله منا ومنكم صالح الأعمال",
                TextToSpeech.QUEUE_FLUSH, null, "prayer_answered");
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
        view.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private TextView action(String symbol, String label, int color) {
        TextView view = new TextView(this);
        view.setText(symbol + "   " + label);
        view.setTextSize(20);
        view.setTextColor(Color.WHITE);
        view.setGravity(Gravity.CENTER);
        view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setContentDescription(label);
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(28));
        view.setBackground(shape);
        view.setElevation(dp(5));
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