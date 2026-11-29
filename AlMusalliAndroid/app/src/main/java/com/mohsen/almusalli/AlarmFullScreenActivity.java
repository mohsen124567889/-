package com.mohsen.almusalli;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.speech.tts.TextToSpeech;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AlarmFullScreenActivity extends Activity {
    private static final long CALL_TIMEOUT_MS = 60_000L;
    private final Handler handler = new Handler();
    private Ringtone ringtone;
    private TextView clock;
    private boolean finished = false;
    private String prayer = "الصلاة";

    private final Runnable clockTick = new Runnable() {
        @Override public void run() {
            if (clock != null && !finished) {
                clock.setText(new SimpleDateFormat("hh:mm:ss a", new Locale("ar")).format(new Date()));
                handler.postDelayed(this, 1000L);
            }
        }
    };
    private final Runnable timeout = () -> closeCall();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);

        prayer = getIntent().getStringExtra("prayer");
        if (prayer == null || prayer.trim().isEmpty()) prayer = "الصلاة";

        buildCallScreen();
        startAlarmTone();
        clockTick.run();
        handler.postDelayed(timeout, CALL_TIMEOUT_MS);
    }

    private void buildCallScreen() {
        final int bg = Color.rgb(5, 25, 19);
        final int panel = Color.rgb(16, 57, 42);
        final int gold = Color.rgb(218, 181, 96);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(28, 30, 28, 30);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(17, 65, 46), bg}));

        TextView brand = new TextView(this);
        brand.setText("المُصلّي");
        brand.setTextColor(gold);
        brand.setTextSize(24);
        brand.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        brand.setGravity(Gravity.CENTER);

        ImageView avatar = new ImageView(this);
        avatar.setImageResource(R.mipmap.ic_launcher);
        avatar.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        GradientDrawable avatarBg = new GradientDrawable();
        avatarBg.setShape(GradientDrawable.OVAL);
        avatarBg.setColor(panel);
        avatarBg.setStroke(2, gold);
        avatar.setBackground(avatarBg);
        avatar.setPadding(17, 17, 17, 17);
        LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(124, 124);
        avatarParams.setMargins(0, 34, 0, 20);
        root.addView(brand);
        root.addView(avatar, avatarParams);

        TextView caller = new TextView(this);
        caller.setText("المُصلّي");
        caller.setTextColor(Color.WHITE);
        caller.setTextSize(31);
        caller.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        caller.setGravity(Gravity.CENTER);
        root.addView(caller);

        TextView title = new TextView(this);
        title.setText("حان وقت الصلاة الآن");
        title.setTextColor(Color.WHITE);
        title.setTextSize(25);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 26, 0, 8);
        root.addView(title);

        TextView prayerName = new TextView(this);
        prayerName.setText("صلاة " + prayer);
        prayerName.setTextColor(gold);
        prayerName.setTextSize(19);
        prayerName.setGravity(Gravity.CENTER);
        root.addView(prayerName);

        clock = new TextView(this);
        clock.setTextColor(Color.rgb(207, 220, 210));
        clock.setTextSize(17);
        clock.setGravity(Gravity.CENTER);
        clock.setPadding(0, 12, 0, 8);
        root.addView(clock);

        TextView hint = new TextView(this);
        hint.setText("نسأل الله أن يتقبّل صلاتكم");
        hint.setTextColor(Color.rgb(177, 197, 184));
        hint.setTextSize(14);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, 8, 0, 0);
        root.addView(hint);

        TextView spacer = new TextView(this);
        root.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER);
        actions.setPadding(0, 8, 0, 8);

        LinearLayout answerAction = createAction("↩", "ردّ", Color.rgb(55, 190, 119), Color.rgb(5, 35, 24));
        LinearLayout closeAction = createAction("✕", "إغلاق", Color.rgb(218, 70, 70), Color.WHITE);
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(0, -2, 1f);
        actions.addView(answerAction, actionParams);
        actions.addView(closeAction, actionParams);
        root.addView(actions);
        setContentView(root);

        answerAction.setOnClickListener(v -> answerCall());
        closeAction.setOnClickListener(v -> closeCall());
    }

    private LinearLayout createAction(String symbol, String label, int background, int foreground) {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER);
        column.setPadding(8, 8, 8, 8);

        TextView icon = new TextView(this);
        icon.setText(symbol);
        icon.setTextColor(foreground);
        icon.setTextSize(34);
        icon.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        icon.setGravity(Gravity.CENTER);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(background);
        icon.setBackground(circle);
        column.addView(icon, new LinearLayout.LayoutParams(76, 76));

        TextView text = new TextView(this);
        text.setText(label);
        text.setTextColor(Color.WHITE);
        text.setTextSize(16);
        text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        text.setGravity(Gravity.CENTER);
        text.setPadding(0, 10, 0, 0);
        column.addView(text);
        column.setContentDescription(label);
        return column;
    }

    private void answerCall() {
        if (finished) return;
        finished = true;
        markPrayerCompleted();
        stopAlarmTone();
        handler.removeCallbacks(timeout);
        handler.removeCallbacks(clockTick);
        ((NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE)).cancel(prayer.hashCode());

        Intent openApp = new Intent(this, MainActivity.class);
        openApp.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        openApp.putExtra("speak_acceptance", true);
        openApp.putExtra("answered_prayer", prayer);
        startActivity(openApp);
        finish();
    }

    private void markPrayerCompleted() {
        String day = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        getSharedPreferences("prayer_completed", MODE_PRIVATE).edit()
                .putBoolean(day + "_" + prayer, true)
                .putLong(day + "_" + prayer + "_at", System.currentTimeMillis())
                .apply();
    }

    private void startAlarmTone() {
        try {
            String chosen = getSharedPreferences("prayer_audio", MODE_PRIVATE).getString("adhan_uri", null);
            Uri sound = chosen == null ? null : Uri.parse(chosen);
            if (sound == null) sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (sound == null) sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
            ringtone = RingtoneManager.getRingtone(this, sound);
            if (ringtone != null) {
                if (Build.VERSION.SDK_INT >= 21) {
                    ringtone.setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
                }
                if (Build.VERSION.SDK_INT >= 28) ringtone.setLooping(true);
                ringtone.play();
            }
        } catch (Exception ignored) { }
    }

    private void stopAlarmTone() {
        try { if (ringtone != null && ringtone.isPlaying()) ringtone.stop(); } catch (Exception ignored) { }
    }

    private void closeCall() {
        if (finished) return;
        finished = true;
        stopAlarmTone();
        handler.removeCallbacks(timeout);
        handler.removeCallbacks(clockTick);
        ((NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE)).cancel(prayer.hashCode());
        finishAndRemoveTask();
    }

    @Override protected void onDestroy() {
        stopAlarmTone();
        handler.removeCallbacks(timeout);
        handler.removeCallbacks(clockTick);
        super.onDestroy();
    }
}