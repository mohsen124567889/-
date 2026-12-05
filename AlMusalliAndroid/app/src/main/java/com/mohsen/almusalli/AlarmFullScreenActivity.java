package com.mohsen.almusalli;

import android.app.Activity;
import android.app.NotificationManager;
import android.media.AudioManager;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.media.AudioAttributes;
import android.net.Uri;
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
    private Ringtone alarmRingtone;
    private String prayer = "الصلاة";
    private boolean ready = false, answered = false, isTest = false;
    private long startedAt;
    private float touchY;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView timer;

    private final int bg = Color.rgb(3, 27, 21);
    private final int panel = Color.rgb(10, 49, 36);
    private final int gold = Color.rgb(225, 194, 112);
    private final int soft = Color.rgb(235, 239, 230);
    private final int green = Color.rgb(13, 166, 76);
    private final int red = Color.rgb(205, 24, 31);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setVolumeControlStream(AudioManager.STREAM_ALARM);
        readIntent(getIntent());
        startAlarmTone();
        prepareWindow();
        renderIncoming();
        initSpeech();
    }

    private void prepareWindow() {
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON |
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED);
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().setStatusBarColor(Color.rgb(2, 34, 25));
        getWindow().setNavigationBarColor(Color.rgb(2, 22, 16));
        if (Build.VERSION.SDK_INT >= 29) {
            getWindow().setNavigationBarContrastEnforced(false);
            getWindow().setStatusBarContrastEnforced(false);
        }
        getWindow().getDecorView().setSystemUiVisibility(0);
    }

    private void readIntent(android.content.Intent i) {
        if (i == null) return;
        isTest = i.getBooleanExtra("isTest", false);
        String value = i.getStringExtra("prayer");
        prayer = value == null || value.trim().isEmpty() ? "الصلاة" : value;
    }

    @Override protected void onNewIntent(android.content.Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        readIntent(intent);
        stopAlarmTone();
        startAlarmTone();
        answered = false;
        renderIncoming();
    }

    private void renderIncoming() {
        LinearLayout root = screen();
        root.setPadding(dp(20), dp(18), dp(20), dp(12));

        LinearLayout emblem = new LinearLayout(this);
        emblem.setGravity(Gravity.CENTER);
        emblem.setBackground(shape(panel, gold, 28));
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        emblem.addView(logo, lp(dp(100), dp(100)));
        LinearLayout.LayoutParams emblemParams = lp(dp(116), dp(116));
        emblemParams.bottomMargin = dp(18);
        root.addView(emblem, emblemParams);

        root.addView(text("المُصلّي", 34, Color.WHITE, true), lp(-1, dp(52)));
        TextView label = text("الفرض المعين", 25, gold, true);
        LinearLayout.LayoutParams labelParams = lp(-1, dp(42));
        labelParams.topMargin = dp(3);
        root.addView(label, labelParams);

        LinearLayout divider = new LinearLayout(this);
        divider.setGravity(Gravity.CENTER);
        TextView ornament = text("۞", 25, gold, true);
        divider.addView(ornament, lp(dp(46), dp(36)));
        LinearLayout.LayoutParams dividerParams = lp(dp(250), dp(40));
        dividerParams.topMargin = dp(10);
        dividerParams.bottomMargin = dp(12);
        root.addView(divider, dividerParams);
        View line = new View(this);
        line.setBackgroundColor(Color.rgb(142, 117, 58));
        LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(dp(220), dp(1));
        lineParams.gravity = Gravity.CENTER_HORIZONTAL;
        divider.addView(line, 0, lineParams);

        root.addView(text("مكالمة واردة من تطبيق المُصلّي", 18, soft, false),
            lp(-1, dp(42)));

        TextView prayerChip = text("صلاة " + prayer, 15, gold, true);
        prayerChip.setBackground(shape(panel, Color.rgb(105, 132, 82), 30));
        LinearLayout.LayoutParams chipParams = lp(dp(170), dp(38));
        chipParams.topMargin = dp(6);
        root.addView(prayerChip, chipParams);

        View spacer = new View(this);
        root.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1));

        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.CENTER);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        root.addView(actions, lp(-1, dp(150)));

        LinearLayout reject = actionColumn(false);
        LinearLayout answer = actionColumn(true);
        LinearLayout.LayoutParams col = new LinearLayout.LayoutParams(0, -1, 1);
        col.setMargins(dp(8), 0, dp(8), 0);
        actions.addView(reject, col);
        actions.addView(answer, new LinearLayout.LayoutParams(col));
        reject.setOnClickListener(v -> closeAlert());
        answer.setOnClickListener(v -> answerCall());

        TextView hint = text("⌃\nاسحب للأعلى للإغلاق", 13,
            Color.rgb(198, 207, 192), false);
        hint.setLineSpacing(dp(2), 1f);
        root.addView(hint, lp(-1, dp(52)));

        root.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                touchY = event.getY();
                return true;
            }
            if (event.getAction() == MotionEvent.ACTION_UP) {
                if (touchY - event.getY() > dp(75)) closeAlert();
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
        icon.setPadding(dp(22), dp(22), dp(22), dp(22));
        icon.setBackground(shape(accept ? green : red,
            accept ? Color.rgb(73, 214, 125) : Color.rgb(244, 91, 91), 100));
        icon.setElevation(dp(4));
        column.addView(icon, lp(dp(88), dp(88)));

        TextView title = text(accept ? "رد" : "رفض", 18, Color.WHITE, true);
        LinearLayout.LayoutParams titleParams = lp(-1, dp(34));
        titleParams.topMargin = dp(8);
        column.addView(title, titleParams);
        return column;
    }

    private void answerCall() {
        if (answered) return;
        stopAlarmTone();
        answered = true;
        startedAt = System.currentTimeMillis();
        renderActive();
        if (tts != null && ready) {
            int result = tts.speak("حان وقت الصلاة المحددة، تقبل الله منا ومنكم صالح الأعمال",
                TextToSpeech.QUEUE_FLUSH, null, "prayer_answered");
            if (result == TextToSpeech.ERROR) closeAlert();
        } else {
            handler.postDelayed(this::closeAlert, 3500);
        }
    }

    private void renderActive() {
        LinearLayout root = screen();
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        root.addView(logo, lp(dp(82), dp(82)));
        root.addView(text("المُصلّي", 28, Color.WHITE, true), lp(-1, dp(44)));
        root.addView(text("تقبّل الله منا ومنكم صالح الأعمال", 16, gold, false), lp(-1, dp(38)));

        TextView chip = text("صلاة " + prayer, 16, gold, true);
        chip.setBackground(shape(panel, Color.rgb(105, 132, 82), 30));
        LinearLayout.LayoutParams chipParams = lp(dp(168), dp(40));
        chipParams.topMargin = dp(8);
        root.addView(chip, chipParams);
        timer = text("00:00", 18, soft, true);
        root.addView(timer, lp(-1, dp(36)));

        View spacer = new View(this);
        root.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1));

        ImageView close = new ImageView(this);
        close.setImageResource(R.drawable.ic_call_reject);
        close.setPadding(dp(22), dp(22), dp(22), dp(22));
        close.setBackground(shape(red, Color.rgb(244, 91, 91), 100));
        root.addView(close, lp(dp(82), dp(82)));
        close.setOnClickListener(v -> closeAlert());
        root.addView(text("إغلاق المكالمة", 16, Color.WHITE, true), lp(-1, dp(34)));
        root.addView(text("المُصلّي AlMusalli · تذكير الصلاة", 11,
            Color.rgb(151, 177, 157), false), lp(-1, dp(26)));
        setContentView(root);

        Runnable ticker = new Runnable() {
            @Override public void run() {
                if (isFinishing() || timer == null || !answered) return;
                long seconds = (System.currentTimeMillis() - startedAt) / 1000;
                timer.setText(String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60));
                handler.postDelayed(this, 500);
            }
        };
        handler.post(ticker);
    }

    // Play the selected alert tone as an alarm stream. Alarm audio is separate from
    // the ring/notification stream, so ordinary silent mode does not mute it.
    private void startAlarmTone() {
        try {
            String saved = getSharedPreferences("prayer_alarms", MODE_PRIVATE)
                .getString("alarm_tone_uri", "");
            Uri tone = saved == null || saved.isEmpty()
                ? RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                : Uri.parse(saved);
            if (tone == null) tone = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            alarmRingtone = RingtoneManager.getRingtone(this, tone);
            if (alarmRingtone != null) {
                AudioAttributes attributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
                alarmRingtone.setAudioAttributes(attributes);
                if (Build.VERSION.SDK_INT >= 28) alarmRingtone.setLooping(true);
                alarmRingtone.play();
            }
        } catch (Exception ignored) { }
    }

    private void stopAlarmTone() {
        try {
            if (alarmRingtone != null && alarmRingtone.isPlaying()) alarmRingtone.stop();
        } catch (Exception ignored) { }
        alarmRingtone = null;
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
                @Override public void onDone(String id) { runOnUiThread(() -> closeAlert()); }
                @Override public void onError(String id) { runOnUiThread(() -> closeAlert()); }
            });
        }
    }

    private LinearLayout screen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(20), dp(16), dp(20), dp(8));
        root.setBackgroundResource(R.drawable.prayer_lock_screen);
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
        if (stroke != Color.TRANSPARENT) drawable.setStroke(dp(2), stroke);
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
        stopAlarmTone();
        handler.removeCallbacksAndMessages(null);
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) manager.cancel(isTest ? 987654 : prayer.hashCode());
        finish();
    }

    @Override protected void onDestroy() {
        stopAlarmTone();
        handler.removeCallbacksAndMessages(null);
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }
}