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
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;

public class AlarmFullScreenActivity extends Activity {
    private TextToSpeech tts;
    private String prayer = "الصلاة";
    private boolean ready = false, answered = false, isTest = false;
    private long startedAt;
    private float touchY;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView timer;

    private final int bg = Color.rgb(3, 27, 21);
    private final int panel = Color.rgb(15, 58, 44);
    private final int gold = Color.rgb(218, 193, 132);
    private final int soft = Color.rgb(177, 199, 187);
    private final int green = Color.rgb(24, 157, 83);
    private final int red = Color.rgb(211, 57, 61);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        readIntent(getIntent());
        if (isTest) AlarmScheduler.setTestStatus(this, "screen_opened");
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
        isTest = i.getBooleanExtra("isTest", false);
        String value = i.getStringExtra("prayer");
        prayer = value == null || value.trim().isEmpty() ? "الصلاة" : value;
    }

    private void renderIncoming() {
        LinearLayout root = screen();

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams logoParams = lp(dp(76), dp(76));
        logoParams.bottomMargin = dp(10);
        root.addView(logo, logoParams);

        root.addView(text("المُصلّي", 28, Color.WHITE, true), lp(-1, dp(42)));
        root.addView(text("الفرض المعين", 21, gold, true), lp(-1, dp(38)));

        View divider = new View(this);
        divider.setBackgroundColor(gold);
        LinearLayout.LayoutParams dividerParams = lp(dp(210), dp(1));
        dividerParams.topMargin = dp(12);
        dividerParams.bottomMargin = dp(12);
        root.addView(divider, dividerParams);

        root.addView(text("مكالمة واردة من تطبيق المُصلّي", 16, soft, false),
            lp(-1, dp(38)));

        TextView prayerChip = text("صلاة " + prayer, 16, gold, true);
        prayerChip.setBackground(shape(panel, Color.rgb(48, 111, 84), 32));
        LinearLayout.LayoutParams chipParams = lp(dp(168), dp(42));
        chipParams.topMargin = dp(8);
        root.addView(prayerChip, chipParams);

        View spacer = new View(this);
        root.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1));

        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.CENTER);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        LinearLayout.LayoutParams actionParams = lp(-1, dp(128));
        actionParams.bottomMargin = dp(8);
        root.addView(actions, actionParams);

        LinearLayout reject = actionColumn(false);
        LinearLayout answer = actionColumn(true);
        LinearLayout.LayoutParams col = new LinearLayout.LayoutParams(0, -1, 1);
        col.setMargins(dp(8), 0, dp(8), 0);
        actions.addView(reject, col);
        actions.addView(answer, new LinearLayout.LayoutParams(col));
        reject.setOnClickListener(v -> closeAlert());
        answer.setOnClickListener(v -> answerCall());

        root.addView(text("رفض", 15, Color.WHITE, true), lp(1, dp(1)));
        TextView hint = text("اسحب للأعلى للإغلاق", 12,
            Color.rgb(112, 145, 130), false);
        root.addView(hint, lp(-1, dp(28)));
        root.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                touchY = event.getY();
                return true;
            }
            if (event.getAction() == MotionEvent.ACTION_UP) {
                float delta = touchY - event.getY();
                if (delta > dp(90)) closeAlert();
                return true;
            }
            return true;
        });
        setContentView(root);
    }

    private LinearLayout actionColumn(boolean accept) {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER);

        ImageView icon = new ImageView(this);
        icon.setImageResource(accept ? R.drawable.ic_call_answer : R.drawable.ic_call_reject);
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        icon.setPadding(dp(18), dp(18), dp(18), dp(18));
        icon.setBackground(shape(accept ? green : red,
            accept ? Color.rgb(83, 202, 126) : Color.rgb(242, 100, 100), 100));
        icon.setElevation(dp(2));
        column.addView(icon, lp(dp(68), dp(68)));

        TextView title = text(accept ? "رد" : "رفض", 17, Color.WHITE, true);
        LinearLayout.LayoutParams titleParams = lp(-1, dp(30));
        titleParams.topMargin = dp(5);
        column.addView(title, titleParams);
        return column;
    }

    private void answerCall() {
        if (answered) return;
        answered = true;
        if (isTest) AlarmScheduler.setTestStatus(this, "answered");
        dismissCurrentNotification();
        startedAt = System.currentTimeMillis();
        renderActive();
        if (tts != null && ready) {
            int result = tts.speak("حان وقت الصلاة المحددة، تقبل الله منا ومنكم صالح الأعمال",
                TextToSpeech.QUEUE_FLUSH, null, "prayer_answered");
            if (result == TextToSpeech.ERROR) finish();
        } else {
            handler.postDelayed(() -> finish(), 3500);
        }
    }

    private void renderActive() {
        LinearLayout root = screen();
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        root.addView(logo, lp(dp(76), dp(76)));
        root.addView(text("المُصلّي", 28, Color.WHITE, true), lp(-1, dp(44)));
        root.addView(text("تقبّل الله منا ومنكم صالح الأعمال", 16, gold, false), lp(-1, dp(38)));

        TextView chip = text("صلاة " + prayer, 16, gold, true);
        chip.setBackground(shape(panel, Color.rgb(48, 111, 84), 32));
        LinearLayout.LayoutParams chipParams = lp(dp(168), dp(42));
        chipParams.topMargin = dp(7);
        root.addView(chip, chipParams);
        timer = text("00:00", 18, soft, true);
        root.addView(timer, lp(-1, dp(36)));

        View spacer = new View(this);
        root.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1));

        ImageView close = new ImageView(this);
        close.setImageResource(R.drawable.ic_call_reject);
        close.setPadding(dp(19), dp(19), dp(19), dp(19));
        close.setBackground(shape(red, Color.rgb(242, 100, 100), 100));
        root.addView(close, lp(dp(68), dp(68)));
        close.setOnClickListener(v -> closeAlert());
        root.addView(text("إغلاق المكالمة", 16, Color.WHITE, true), lp(-1, dp(34)));
        root.addView(text("المُصلّي AlMusalli · تذكير الصلاة", 11,
            Color.rgb(112, 145, 130), false), lp(-1, dp(26)));
        setContentView(root);

        Runnable ticker = new Runnable() {
            @Override public void run() {
                if (isFinishing() || timer == null) return;
                long seconds = (System.currentTimeMillis() - startedAt) / 1000;
                timer.setText(String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60));
                handler.postDelayed(this, 500);
            }
        };
        handler.post(ticker);
    }

    private void initSpeech() {
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int result = tts.setLanguage(new Locale("ar"));
                ready = result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED;
            }
        });
        if (tts != null) {
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override public void onStart(String id) {}
                @Override public void onDone(String id) { runOnUiThread(() -> { dismissCurrentNotification(); finish(); }); }
                @Override public void onError(String id) { runOnUiThread(() -> { dismissCurrentNotification(); finish(); }); }
            });
        }
    }

    private LinearLayout screen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(20), dp(16), dp(20), dp(8));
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

    private void dismissCurrentNotification() {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) manager.cancel(isTest ? 987654 : prayer.hashCode());
    }

    private void closeAlert() {
        if (isTest) AlarmScheduler.setTestStatus(this, "dismissed");
        dismissCurrentNotification();
        finish();
    }

    @Override protected void onNewIntent(android.content.Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        readIntent(intent);
        if (isTest) AlarmScheduler.setTestStatus(this, "screen_opened");
        answered = false;
        renderIncoming();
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