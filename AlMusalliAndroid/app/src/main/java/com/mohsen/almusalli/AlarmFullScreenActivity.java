package com.mohsen.almusalli;

import android.app.Activity;
import android.app.NotificationManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;

public class AlarmFullScreenActivity extends Activity {
    private TextToSpeech tts;
    private String prayer = "الصلاة";
    private boolean ready = false, answered = false, muted = false;
    private long startedAt;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView timer;
    private Runnable ticker;

    private final int deepGreen = Color.rgb(3, 29, 23);
    private final int panelGreen = Color.rgb(18, 66, 51);
    private final int gold = Color.rgb(218, 199, 151);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        readIntent(getIntent());
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON |
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED |
            WindowManager.LayoutParams.FLAG_FULLSCREEN);
        if (android.os.Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }
        getWindow().setStatusBarColor(deepGreen);
        getWindow().setNavigationBarColor(deepGreen);
        renderIncoming();
        initSpeech();
    }

    private void readIntent(android.content.Intent i) {
        if (i == null) return;
        String value = i.getStringExtra("prayer");
        prayer = value == null || value.trim().isEmpty() ? "الصلاة" : value;
    }

    private void renderIncoming() {
        LinearLayout root = base();

        LinearLayout emblem = new LinearLayout(this);
        emblem.setGravity(Gravity.CENTER);
        emblem.setBackground(shape(panelGreen, Color.rgb(45, 111, 83), 34));
        TextView moon = text("☾", 54, gold, false);
        emblem.addView(moon, new LinearLayout.LayoutParams(-1, -1));
        LinearLayout.LayoutParams emblemParams = lp(dp(154), dp(154));
        emblemParams.bottomMargin = dp(25);
        root.addView(emblem, emblemParams);

        root.addView(text("المُصلّي", 34, Color.WHITE, true), lp(-1, dp(54)));
        TextView headline = text("حان وقت الصلاة الآن", 27, gold, false);
        LinearLayout.LayoutParams headlineParams = lp(-1, dp(68));
        headlineParams.topMargin = dp(10);
        root.addView(headline, headlineParams);

        TextView prayerName = text("صلاة " + prayer, 21, gold, true);
        prayerName.setBackground(shape(panelGreen, Color.TRANSPARENT, 40));
        LinearLayout.LayoutParams pillParams = lp(dp(220), dp(58));
        pillParams.topMargin = dp(8);
        root.addView(prayerName, pillParams);

        TextView subtitle = text("تقبّل الله طاعتكم", 18, Color.rgb(185, 205, 193), false);
        LinearLayout.LayoutParams subParams = lp(-1, dp(52));
        subParams.topMargin = dp(8);
        root.addView(subtitle, subParams);

        View spacer = new View(this);
        root.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1));

        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.CENTER);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);

        LinearLayout rejectColumn = actionColumn("✕", "رفض", "تجاهل التنبيه", Color.rgb(211, 57, 61));
        LinearLayout answerColumn = actionColumn("☎", "رد", "تمت الصلاة", Color.rgb(25, 160, 88));
        LinearLayout.LayoutParams col = new LinearLayout.LayoutParams(0, -2, 1);
        col.setMargins(dp(5), 0, dp(5), 0);
        actions.addView(rejectColumn, col);
        actions.addView(answerColumn, new LinearLayout.LayoutParams(col));
        root.addView(actions, lp(-1, dp(230)));

        rejectColumn.setOnClickListener(v -> closeAlert());
        answerColumn.setOnClickListener(v -> answerCall());

        TextView footer = text("المُصلّي AlMusalli · تذكير الصلاة", 13,
            Color.rgb(112, 145, 130), false);
        LinearLayout.LayoutParams footerParams = lp(-1, dp(42));
        footerParams.topMargin = dp(12);
        root.addView(footer, footerParams);

        setContentView(root);
    }

    private LinearLayout actionColumn(String symbol, String label, String hint, int color) {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER);

        TextView circle = text(symbol, 42, Color.WHITE, false);
        circle.setBackground(shape(color, Color.TRANSPARENT, 100));
        circle.setElevation(dp(4));
        circle.setGravity(Gravity.CENTER);
        column.addView(circle, lp(dp(132), dp(132)));

        TextView title = text(label, 21, Color.WHITE, true);
        LinearLayout.LayoutParams titleParams = lp(-1, dp(43));
        titleParams.topMargin = dp(5);
        column.addView(title, titleParams);

        TextView description = text(hint, 15, Color.rgb(166, 193, 179), false);
        column.addView(description, lp(-1, dp(34)));
        return column;
    }

    private void answerCall() {
        if (answered) return;
        answered = true;
        startedAt = System.currentTimeMillis();
        renderActive();
        if (tts != null && ready && !muted) {
            int result = tts.speak("حان وقت الصلاة المحددة، تقبل الله منا ومنكم صالح الأعمال",
                TextToSpeech.QUEUE_FLUSH, null, "prayer_answered");
            if (result == TextToSpeech.ERROR) finish();
        } else {
            finishAfterSpeechFallback();
        }
    }

    private void renderActive() {
        LinearLayout root = base();
        LinearLayout emblem = new LinearLayout(this);
        emblem.setGravity(Gravity.CENTER);
        emblem.setBackground(shape(panelGreen, Color.rgb(45, 111, 83), 34));
        emblem.addView(text("☾", 54, gold, false), new LinearLayout.LayoutParams(-1, -1));
        root.addView(emblem, lp(dp(154), dp(154)));
        root.addView(text("المُصلّي", 34, Color.WHITE, true), lp(-1, dp(58)));
        root.addView(text("تقبّل الله منا ومنكم صالح الأعمال", 19, gold, false), lp(-1, dp(58)));
        root.addView(text("صلاة " + prayer, 21, Color.WHITE, true), lp(-1, dp(48)));
        timer = text("00:00", 25, gold, true);
        root.addView(timer, lp(-1, dp(55)));

        View spacer = new View(this);
        root.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1));
        TextView close = text("✕\nإغلاق المكالمة", 22, Color.WHITE, true);
        close.setBackground(shape(Color.rgb(211, 57, 61), Color.TRANSPARENT, 100));
        root.addView(close, lp(dp(150), dp(105)));
        close.setOnClickListener(v -> closeAlert());
        root.addView(text("المُصلّي AlMusalli · تذكير الصلاة", 13,
            Color.rgb(112, 145, 130), false), lp(-1, dp(48)));

        setContentView(root);
        ticker = () -> {
            if (isFinishing() || timer == null) return;
            long seconds = (System.currentTimeMillis() - startedAt) / 1000;
            timer.setText(String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60));
            handler.postDelayed(ticker, 500);
        };
        handler.post(ticker);
    }

    private void initSpeech() {
        tts = new TextToSpeech(this, s -> {
            if (s == TextToSpeech.SUCCESS) {
                int r = tts.setLanguage(new Locale("ar"));
                ready = r != TextToSpeech.LANG_MISSING_DATA &&
                    r != TextToSpeech.LANG_NOT_SUPPORTED;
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

    private void finishAfterSpeechFallback() {
        handler.postDelayed(() -> finish(), 3500);
    }

    private LinearLayout base() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(24), dp(24), dp(24), dp(12));
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.rgb(8, 49, 39), Color.rgb(3, 27, 22), Color.rgb(2, 17, 14)}));
        return root;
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

    private GradientDrawable shape(int color, int stroke, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        if (stroke != Color.TRANSPARENT) drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private LinearLayout.LayoutParams lp(int width, int height) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, height);
        params.gravity = Gravity.CENTER_HORIZONTAL;
        return params;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void closeAlert() {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) manager.cancel(prayer.hashCode());
        finish();
    }

    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }
}