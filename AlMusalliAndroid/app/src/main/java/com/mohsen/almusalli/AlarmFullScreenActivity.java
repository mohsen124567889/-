package com.mohsen.almusalli;

import android.app.Activity;
import android.app.NotificationManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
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
    private boolean ready = false, answered = false, muted = false;
    private long startedAt;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView timer;
    private Runnable ticker;

    private final int bg = Color.rgb(3, 27, 21);
    private final int panel = Color.rgb(15, 58, 44);
    private final int gold = Color.rgb(218, 193, 132);
    private final int soft = Color.rgb(177, 199, 187);
    private final int green = Color.rgb(24, 157, 83);
    private final int red = Color.rgb(211, 57, 61);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        readIntent(getIntent());
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON |
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED |
            WindowManager.LayoutParams.FLAG_FULLSCREEN);
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        renderIncoming();
        initSpeech();
    }

    private void readIntent(android.content.Intent i) {
        if (i == null) return;
        String value = i.getStringExtra("prayer");
        prayer = value == null || value.trim().isEmpty() ? "الصلاة" : value;
    }

    private void renderIncoming() {
        LinearLayout root = screen();

        LinearLayout brand = new LinearLayout(this);
        brand.setGravity(Gravity.CENTER);
        brand.setOrientation(LinearLayout.VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        brand.addView(logo, lp(dp(88), dp(88)));
        LinearLayout.LayoutParams brandParams = lp(-1, dp(112));
        brandParams.bottomMargin = dp(12);
        root.addView(brand, brandParams);

        root.addView(text("المُصلّي", 31, Color.WHITE, true), lp(-1, dp(48)));
        root.addView(text("حان وقت الصلاة الآن", 23, gold, false), lp(-1, dp(48)));

        TextView prayerChip = text("صلاة " + prayer, 18, gold, true);
        prayerChip.setBackground(shape(panel, Color.rgb(48, 111, 84), 40));
        LinearLayout.LayoutParams chipParams = lp(dp(190), dp(48));
        chipParams.topMargin = dp(8);
        root.addView(prayerChip, chipParams);

        TextView subtitle = text("تقبّل الله طاعتكم", 16, soft, false);
        LinearLayout.LayoutParams subParams = lp(-1, dp(40));
        subParams.topMargin = dp(8);
        root.addView(subtitle, subParams);

        View spacer = new View(this);
        root.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1));

        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.CENTER);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        LinearLayout.LayoutParams actionParams = lp(-1, dp(168));
        actionParams.bottomMargin = dp(10);
        root.addView(actions, actionParams);

        LinearLayout reject = actionColumn("☎", "رفض", "تجاهل التنبيه", red);
        LinearLayout answer = actionColumn("☎", "رد", "تمت الصلاة", green);
        LinearLayout.LayoutParams col = new LinearLayout.LayoutParams(0, -1, 1);
        col.setMargins(dp(8), 0, dp(8), 0);
        actions.addView(reject, col);
        actions.addView(answer, new LinearLayout.LayoutParams(col));
        reject.setOnClickListener(v -> closeAlert());
        answer.setOnClickListener(v -> answerCall());

        root.addView(text("المُصلّي AlMusalli  ·  تذكير الصلاة", 12,
            Color.rgb(112, 145, 130), false), lp(-1, dp(30)));
        setContentView(root);
    }

    private LinearLayout actionColumn(String symbol, String label, String hint, int color) {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER);

        TextView circle = text(symbol, 29, Color.WHITE, true);
        circle.setBackground(shape(color, Color.TRANSPARENT, 100));
        circle.setElevation(dp(3));
        circle.setGravity(Gravity.CENTER);
        circle.setRotation(label.equals("رفض") ? 135 : 0);
        column.addView(circle, lp(dp(82), dp(82)));

        TextView title = text(label, 18, Color.WHITE, true);
        LinearLayout.LayoutParams titleParams = lp(-1, dp(32));
        titleParams.topMargin = dp(5);
        column.addView(title, titleParams);

        TextView description = text(hint, 12, soft, false);
        column.addView(description, lp(-1, dp(25)));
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
        LinearLayout root = screen();
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        root.addView(logo, lp(dp(88), dp(88)));
        root.addView(text("المُصلّي", 31, Color.WHITE, true), lp(-1, dp(50)));
        root.addView(text("تقبّل الله منا ومنكم صالح الأعمال", 17, gold, false), lp(-1, dp(42)));
        TextView chip = text("صلاة " + prayer, 18, gold, true);
        chip.setBackground(shape(panel, Color.rgb(48, 111, 84), 40));
        LinearLayout.LayoutParams chipParams = lp(dp(190), dp(46));
        chipParams.topMargin = dp(5);
        root.addView(chip, chipParams);
        timer = text("00:00", 20, soft, true);
        root.addView(timer, lp(-1, dp(42)));

        View spacer = new View(this);
        root.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1));
        TextView close = text("×", 30, Color.WHITE, true);
        close.setBackground(shape(red, Color.TRANSPARENT, 100));
        root.addView(close, lp(dp(76), dp(76)));
        TextView closeLabel = text("إغلاق المكالمة", 17, Color.WHITE, true);
        LinearLayout.LayoutParams closeLabelParams = lp(-1, dp(38));
        closeLabelParams.topMargin = dp(5);
        root.addView(closeLabel, closeLabelParams);
        close.setOnClickListener(v -> closeAlert());
        closeLabel.setOnClickListener(v -> closeAlert());
        root.addView(text("المُصلّي AlMusalli  ·  تذكير الصلاة", 12,
            Color.rgb(112, 145, 130), false), lp(-1, dp(30)));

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

    private LinearLayout screen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(22), dp(18), dp(22), dp(10));
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.rgb(8, 49, 39), bg, Color.rgb(2, 17, 14)}));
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