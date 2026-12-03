package com.mohsen.almusalli;
import android.app.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.speech.tts.*;
import android.view.*;
import android.widget.*;
import java.util.Locale;
public class AlarmFullScreenActivity extends Activity {
 private TextToSpeech tts; private boolean ready=false, answered=false; private final Handler handler=new Handler(Looper.getMainLooper()); private int notificationId; private String prayer="الصلاة";
 @Override public void onCreate(Bundle state){super.onCreate(state); readIntent(getIntent()); Window w=getWindow(); w.addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON|WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON|WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED); if(Build.VERSION.SDK_INT>=27){setShowWhenLocked(true);setTurnScreenOn(true);} w.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN); w.setStatusBarColor(Color.rgb(4,20,16)); w.setNavigationBarColor(Color.rgb(3,23,17)); if(Build.VERSION.SDK_INT>=29){w.setNavigationBarContrastEnforced(false);w.setStatusBarContrastEnforced(false);} renderIncoming(); initSpeech();}
 private void readIntent(android.content.Intent i){if(i==null)return;prayer=i.getStringExtra("prayer")==null?"الصلاة":i.getStringExtra("prayer");notificationId=i.getBooleanExtra("isTest",false)?987654:prayer.hashCode();}
 private void renderIncoming(){
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setGravity(Gravity.CENTER_HORIZONTAL);root.setPadding(dp(22),dp(16),dp(22),dp(12));root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{Color.rgb(7,42,31),Color.rgb(3,27,20),Color.rgb(2,19,15)}));
  root.addView(appMark(),lp(dp(168),dp(168)));
  TextView title=text("المُصلّي",32,Color.WHITE,true);LinearLayout.LayoutParams tp=lp(-1,dp(55));tp.topMargin=dp(22);root.addView(title,tp);
  TextView headline=text("حان وقت الصلاة الآن",24,Color.rgb(225,207,163),false);LinearLayout.LayoutParams hp=lp(-1,dp(48));hp.topMargin=dp(8);root.addView(headline,hp);
  TextView name=text(prayer,21,Color.rgb(235,219,179),true);name.setBackground(shape(Color.rgb(17,58,43),Color.rgb(27,82,61),40));LinearLayout.LayoutParams np=lp(-1,dp(58));np.leftMargin=dp(52);np.rightMargin=dp(52);np.topMargin=dp(12);root.addView(name,np);
  TextView dua=text("تقبّل الله طاعتكم",19,Color.rgb(190,210,198),false);LinearLayout.LayoutParams dp=lp(-1,dp(42));dp.topMargin=dp(12);root.addView(dua,dp);
  LinearLayout actions=new LinearLayout(this);actions.setGravity(Gravity.CENTER);actions.setOrientation(0);actions.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);LinearLayout.LayoutParams ap=lp(-1,dp(218));ap.topMargin=dp(25);
  LinearLayout answer=actionColumn(R.drawable.ic_call_answer,"رد","تمت الصلاة",Color.rgb(25,164,87));LinearLayout reject=actionColumn(R.drawable.ic_call_end,"إغلاق","تجاهل التنبيه",Color.rgb(216,57,62));LinearLayout.LayoutParams item=new LinearLayout.LayoutParams(0,-1,1);actions.addView(answer,new LinearLayout.LayoutParams(item));actions.addView(reject,new LinearLayout.LayoutParams(item));root.addView(actions,ap);
  TextView footer=text("المُصلّي AlMusalli  •  تذكير الصلاة",14,Color.rgb(120,151,137),false);LinearLayout.LayoutParams fp=lp(-1,dp(36));fp.topMargin=dp(18);root.addView(footer,fp);
  answer.setOnClickListener(v->answerCall());reject.setOnClickListener(v->closeAlert());setContentView(root);
 }
 private LinearLayout actionColumn(int res,String label,String sub,int color){LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setGravity(Gravity.CENTER);ImageView icon=new ImageView(this);icon.setImageResource(res);icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);icon.setPadding(dp(31),dp(31),dp(31),dp(31));icon.setBackground(shape(color,Color.TRANSPARENT,100));icon.setElevation(dp(4));c.addView(icon,lp(dp(124),dp(124)));TextView t=text(label,21,Color.WHITE,true);LinearLayout.LayoutParams p=lp(-1,dp(38));p.topMargin=dp(8);c.addView(t,p);c.addView(text(sub,16,Color.rgb(170,196,182),false),lp(-1,dp(30)));return c;}
 private void answerCall(){if(answered)return;answered=true;AlarmSoundPlayer.stop();if(tts!=null&&ready)tts.speak("تقبل الله منا ومنكم صالح الأعمال",TextToSpeech.QUEUE_FLUSH,null,"prayer_answered");else handler.postDelayed(()->finish(),1800);}
 private void initSpeech(){tts=new TextToSpeech(this,s->{if(s==TextToSpeech.SUCCESS){int r=tts.setLanguage(new Locale("ar"));ready=r!=TextToSpeech.LANG_MISSING_DATA&&r!=TextToSpeech.LANG_NOT_SUPPORTED;}});if(tts!=null)tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){public void onStart(String id){}public void onDone(String id){runOnUiThread(()->finish());}public void onError(String id){runOnUiThread(()->finish());}});}
 private View appMark(){LinearLayout h=new LinearLayout(this);h.setGravity(Gravity.CENTER);GradientDrawable bg=new GradientDrawable();bg.setColor(Color.rgb(19,63,47));bg.setCornerRadius(dp(34));bg.setStroke(dp(2),Color.rgb(48,105,79));h.setBackground(bg);ImageView i=new ImageView(this);i.setImageResource(R.mipmap.ic_launcher);i.setScaleType(ImageView.ScaleType.CENTER_INSIDE);i.setPadding(dp(34),dp(34),dp(34),dp(34));h.addView(i,lp(dp(168),dp(168)));return h;}
 private TextView text(String s,int size,int color,boolean bold){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setGravity(Gravity.CENTER);if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return v;}
 private GradientDrawable shape(int color,int stroke,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=Color.TRANSPARENT)d.setStroke(dp(1),stroke);return d;}
 private LinearLayout.LayoutParams lp(int w,int h){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(w,h);p.gravity=Gravity.CENTER_HORIZONTAL;return p;}
 private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 private void closeAlert(){AlarmSoundPlayer.stop();NotificationManager m=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);if(m!=null)m.cancel(notificationId);finish();}
 @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);if(tts!=null){tts.stop();tts.shutdown();}AlarmSoundPlayer.stop();super.onDestroy();}
}