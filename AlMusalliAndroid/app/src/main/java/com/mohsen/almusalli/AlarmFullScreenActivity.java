package com.mohsen.almusalli;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.content.res.AssetFileDescriptor;
import java.io.IOException;
import java.util.Calendar;

public class AlarmFullScreenActivity extends Activity {
    private MediaPlayer adhanPlayer;
    private Vibrator vibrator;
    private boolean finishedByAction = false;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON |
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED |
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }
        getWindow().setStatusBarColor(Color.rgb(4, 28, 21));
        getWindow().setNavigationBarColor(Color.rgb(4, 28, 21));

        String prayer = getIntent().getStringExtra("prayer");
        if (prayer == null || prayer.trim().isEmpty()) prayer = "الصلاة";

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(28), dp(18), dp(28), dp(22));
        root.setBackgroundColor(Color.rgb(4, 31, 23));

        TextView clock = text(currentTime(), 17, 0xFFD9E5DE, false);
        clock.setPadding(0, dp(4), 0, dp(5));
        root.addView(clock, new LinearLayout.LayoutParams(-1, dp(34)));

        TextView status = text("▣     ◉     ▥", 14, 0xFFB9CFC4, false);
        root.addView(status, new LinearLayout.LayoutParams(-1, dp(28)));

        TextView logo = text("☾", 48, 0xFFE0C47D, true);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(round(0xFF123F31, 0xFF28644E, dp(34)));
        LinearLayout.LayoutParams logoP = new LinearLayout.LayoutParams(dp(148), dp(148));
        logoP.gravity = Gravity.CENTER;
        logoP.topMargin = dp(42);
        logoP.bottomMargin = dp(22);
        root.addView(logo, logoP);

        TextView brand = text("المُصلّي", 35, Color.WHITE, true);
        root.addView(brand, new LinearLayout.LayoutParams(-1, dp(62)));

        TextView title = text("حان وقت الصلاة الآن", 27, 0xFFE3D6B2, false);
        LinearLayout.LayoutParams titleP = new LinearLayout.LayoutParams(-1, dp(60));
        titleP.topMargin = dp(18);
        root.addView(title, titleP);

        TextView prayerName = text("صلاة " + prayer, 23, 0xFFE7D5A1, true);
        prayerName.setBackground(round(0xFF123F31, 0x00123F31, dp(40)));
        LinearLayout.LayoutParams prayerP = new LinearLayout.LayoutParams(-2, dp(62));
        prayerP.gravity = Gravity.CENTER;
        prayerP.topMargin = dp(8);
        root.addView(prayerName, prayerP);

        TextView dua = text("تقبّل الله طاعتكم", 19, 0xFFB6C9BF, false);
        LinearLayout.LayoutParams duaP = new LinearLayout.LayoutParams(-1, dp(50));
        duaP.topMargin = dp(8);
        root.addView(dua, duaP);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.CENTER);
        buttons.setWeightSum(2);
        LinearLayout.LayoutParams buttonsP = new LinearLayout.LayoutParams(-1, dp(174));
        buttonsP.topMargin = dp(24);
        root.addView(buttons, buttonsP);
        buttons.addView(actionColumn("✆", "رد", "تمت الصلاة", 0xFF159D55, true, prayer),
                new LinearLayout.LayoutParams(0, -1, 1));
        buttons.addView(actionColumn("✕", "إغلاق", "تجاهل التنبيه", 0xFFD83B42, false, prayer),
                new LinearLayout.LayoutParams(0, -1, 1));

        TextView footer = text("المُصلّي AlMusalli • تذكير الصلاة", 14, 0xFF78978A, false);
        LinearLayout.LayoutParams footerP = new LinearLayout.LayoutParams(-1, dp(48));
        footerP.topMargin = dp(12);
        root.addView(footer, footerP);

        setContentView(root);
        startPrayerAlert();
    }

    private LinearLayout actionColumn(String symbol, String label, String hint, int color, boolean answered, String prayer) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        TextView circle = text(symbol, 42, Color.WHITE, true);
        circle.setBackground(round(color, color, dp(60)));
        col.addView(circle, new LinearLayout.LayoutParams(dp(104), dp(104)));
        TextView title = text(label, 22, Color.WHITE, true);
        LinearLayout.LayoutParams titleP = new LinearLayout.LayoutParams(-1, dp(38));
        titleP.topMargin = dp(8);
        col.addView(title, titleP);
        col.addView(text(hint, 15, 0xFFB3C8BD, false), new LinearLayout.LayoutParams(-1, dp(30)));
        col.setOnClickListener(v -> {
            finishedByAction = true;
            stopAlert();
            if (answered) getSharedPreferences("prayer_completion", MODE_PRIVATE)
                    .edit().putLong(prayer, System.currentTimeMillis()).apply();
            finish();
        });
        return col;
    }

    private void startPrayerAlert() {
        AudioManager audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        int mode = audio == null ? AudioManager.RINGER_MODE_NORMAL : audio.getRingerMode();
        if (mode == AudioManager.RINGER_MODE_SILENT || mode == AudioManager.RINGER_MODE_VIBRATE) {
            vibrateOnly();
            return;
        }
        // Place the user's licensed adhan recording at app/src/main/assets/adhan.mp3.
        try {
            AssetFileDescriptor afd = getAssets().openFd("adhan.mp3");
            adhanPlayer = new MediaPlayer();
            adhanPlayer.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            adhanPlayer.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            afd.close();
            adhanPlayer.setOnCompletionListener(mp -> stopAlert());
            adhanPlayer.prepare();
            adhanPlayer.start();
        } catch (IOException | IllegalStateException ignored) {
            // No recording is bundled yet; the screen still appears without substituting a random ringtone.
        }
    }

    private void vibrateOnly() {
        vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        if (vibrator != null && vibrator.hasVibrator()) {
            long[] pattern = {0, 500, 250, 500, 250, 800};
            if (Build.VERSION.SDK_INT >= 26)
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
            else vibrator.vibrate(pattern, 0);
        }
    }

    private void stopAlert() {
        if (adhanPlayer != null) {
            try { if (adhanPlayer.isPlaying()) adhanPlayer.stop(); } catch (Exception ignored) {}
            adhanPlayer.release();
            adhanPlayer = null;
        }
        if (vibrator != null) vibrator.cancel();
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setGravity(Gravity.CENTER);
        if (bold) v.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        v.setIncludeFontPadding(true);
        return v;
    }

    private GradientDrawable round(int fill, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(radius);
        if ((stroke >>> 24) != 0) d.setStroke(dp(2), stroke);
        return d;
    }

    private String currentTime() {
        Calendar c = Calendar.getInstance();
        return String.format(java.util.Locale.getDefault(), "%02d:%02d",
                c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE));
    }

    private int dp(int value) { return (int) (value * getResources().getDisplayMetrics().density + 0.5f); }

    @Override protected void onDestroy() {
        stopAlert();
        super.onDestroy();
    }
}
