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
    private boolean ready = false, answered = false, muted = false, speaker = true;
    private long startedAt;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView timer, status, answerButton, rejectButton;
    private Runnable ticker;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        readIntent(getIntent());
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON |
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED |
            WindowManager.LayoutParams.FLAG_FULLSCREEN);
        if (android.os.Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true); }
        getWindow().setStatusBarColor(Color.rgb(3,25,20));
        getWindow().setNavigationBarColor(Color.rgb(3,25,20));
        renderIncoming();
        initSpeech();
    }
    private void readIntent(android.content.Intent i) {
        if(i==null)return;
        prayer=i.getStringExtra("prayer")==null?"الصلاة":i.getStringExtra("prayer");
    }
    private void renderIncoming() {
        LinearLayout root=base();
        root.addView(text("◉",54,Color.rgb(222,190,117),true),lp(-1,dp(90)));
        root.addView(text("المُصلّي",28,Color.WHITE,true),lp(-1,dp(48)));
        status=text("مكالمة واردة من تطبيق المُصلّي",17,Color.rgb(218,230,222),false);
        root.addView(status,lp(-1,dp(42)));
        TextView task=text(prayer,22,Color.WHITE,true);
        GradientDrawable pill=shape(Color.argb(40,255,255,255),Color.argb(110,255,255,255),28);
        task.setBackground(pill);root.addView(task,lp(-1,dp(60)));
        root.addView(text("حان وقت الصلاة",15,Color.rgb(170,195,179),false),lp(-1,dp(48)));
        LinearLayout actions=new LinearLayout(this);actions.setGravity(Gravity.CENTER);actions.setOrientation(LinearLayout.HORIZONTAL);
        rejectButton=action("×","رفض",Color.rgb(211,48,43));
        answerButton=action("✓","رد",Color.rgb(28,145,75));
        LinearLayout.LayoutParams b=new LinearLayout.LayoutParams(0,dp(76),1);b.setMargins(dp(7),0,dp(7),0);
        actions.addView(rejectButton,b);actions.addView(answerButton,new LinearLayout.LayoutParams(b));
        root.addView(actions,lp(-1,dp(100)));
        rejectButton.setOnClickListener(v->closeAlert());
        answerButton.setOnClickListener(v->answerCall());
        setContentView(root);
    }
    private void answerCall() {
        if(answered)return; answered=true;startedAt=System.currentTimeMillis();
        renderActive();
        if(tts!=null && ready && !muted) {
            int result=tts.speak("تقبل الله منا ومنكم صالح الأعمال",TextToSpeech.QUEUE_FLUSH,null,"prayer_answered");
            if(result==TextToSpeech.ERROR)finish();
        } else finishAfterSpeechFallback();
    }
    private void renderActive() {
        LinearLayout root=base();
        root.addView(text("◉",54,Color.rgb(222,190,117),true),lp(-1,dp(100)));
        root.addView(text("المُصلّي",28,Color.WHITE,true),lp(-1,dp(46)));
        status=text("تقبل الله منا ومنكم صالح الأعمال",16,Color.rgb(218,230,222),false);
        root.addView(status,lp(-1,dp(42)));
        timer=text("00:00",25,Color.rgb(222,190,117),true);root.addView(timer,lp(-1,dp(48)));
        LinearLayout tools=new LinearLayout(this);tools.setGravity(Gravity.CENTER);tools.setOrientation(LinearLayout.HORIZONTAL);
        TextView sp=action("◖","مكبر الصوت",Color.rgb(37,78,59));
        TextView mute=action("◌","كتم",Color.rgb(37,78,59));
        TextView mic=action("⌁","مايك",Color.rgb(37,78,59));
        LinearLayout.LayoutParams small=new LinearLayout.LayoutParams(0,dp(65),1);small.setMargins(dp(4),0,dp(4),0);
        tools.addView(sp,small);tools.addView(mute,new LinearLayout.LayoutParams(small));tools.addView(mic,new LinearLayout.LayoutParams(small));
        root.addView(tools,lp(-1,dp(85)));
        TextView close=action("×","إغلاق المكالمة",Color.rgb(211,48,43));
        LinearLayout.LayoutParams cp=lp(-1,dp(65));cp.setMargins(dp(8),dp(25),dp(8),0);root.addView(close,cp);
        sp.setOnClickListener(v->{speaker=!speaker;sp.setAlpha(speaker?1f:.55f);});
        mute.setOnClickListener(v->{muted=!muted;mute.setAlpha(muted?.5f:1f);if(muted&&tts!=null)tts.stop();});
        mic.setOnClickListener(v->{mic.setAlpha(.55f);});
        close.setOnClickListener(v->closeAlert());
        setContentView(root);
        ticker=()->{if(isFinishing())return;long s=(System.currentTimeMillis()-startedAt)/1000;timer.setText(String.format(Locale.US,"%02d:%02d",s/60,s%60));handler.postDelayed(ticker,500);};
        handler.post(ticker);
    }
    private void initSpeech() {
        tts=new TextToSpeech(this,s->{if(s==TextToSpeech.SUCCESS){int r=tts.setLanguage(new Locale("ar"));ready=r!=TextToSpeech.LANG_MISSING_DATA&&r!=TextToSpeech.LANG_NOT_SUPPORTED;}});
        if(tts!=null)tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){
            @Override public void onStart(String id){}
            @Override public void onDone(String id){runOnUiThread(()->finish());}
            @Override public void onError(String id){runOnUiThread(()->finish());}
        });
    }
    private void finishAfterSpeechFallback(){handler.postDelayed(()->finish(),3500);}
    private LinearLayout base(){
        LinearLayout r=new LinearLayout(this);r.setOrientation(LinearLayout.VERTICAL);r.setGravity(Gravity.CENTER);
        r.setPadding(dp(24),dp(24),dp(24),dp(24));
        r.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{Color.rgb(8,54,40),Color.rgb(3,24,20),Color.rgb(2,14,12)}));
        return r;
    }
    private TextView text(String s,int size,int color,boolean bold){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setGravity(Gravity.CENTER);if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return v;}
    private TextView action(String icon,String label,int color){TextView v=text(icon+"\n"+label,17,Color.WHITE,true);v.setBackground(shape(color,Color.TRANSPARENT,24));v.setElevation(dp(4));v.setContentDescription(label);return v;}
    private GradientDrawable shape(int color,int stroke,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=Color.TRANSPARENT)d.setStroke(dp(1),stroke);return d;}
    private LinearLayout.LayoutParams lp(int w,int h){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(w,h);p.gravity=Gravity.CENTER_HORIZONTAL;return p;}
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    private void closeAlert(){NotificationManager m=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);if(m!=null)m.cancel(prayer.hashCode());finish();}
    @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);if(tts!=null){tts.stop();tts.shutdown();}super.onDestroy();}
}