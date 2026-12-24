package com.mohsen.flashlightpro;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
  private static final int BG=Color.rgb(5,7,14), CARD=Color.rgb(20,22,31), GOLD=Color.rgb(255,211,42), PALE=Color.rgb(255,229,91), MUTED=Color.rgb(164,166,178);
  private CameraManager camera; private String cameraId; private boolean torch=false, pattern=false, vibration=true, sounds=true;
  private int strength=1; private Handler handler=new Handler(Looper.getMainLooper()); private Runnable patternTask,timerTask;
  private android.content.SharedPreferences prefs; private TextView status,battery; private HeroView hero; private LinearLayout root,body;
  private CameraManager.TorchCallback torchCallback;

  @Override public void onCreate(Bundle b){super.onCreate(b); getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);getWindow().getDecorView().setSystemUiVisibility(0);
    prefs=getSharedPreferences("flashlight_pro",MODE_PRIVATE);vibration=prefs.getBoolean("vibration",true);sounds=prefs.getBoolean("sounds",true);
    camera=(CameraManager)getSystemService(CAMERA_SERVICE); discoverFlash(); torchCallback=new CameraManager.TorchCallback(){@Override public void onTorchModeChanged(String id,boolean enabled){if(id.equals(cameraId)){torch=enabled;refreshTorchUi();}}@Override public void onTorchModeUnavailable(String id){if(id.equals(cameraId)){torch=false;refreshTorchUi();}}};camera.registerTorchCallback(torchCallback,handler);
    buildHome();
  }
  private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
  private void discoverFlash(){try{for(String id:camera.getCameraIdList()){Boolean ok=camera.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE);if(Boolean.TRUE.equals(ok)){cameraId=id;break;}}}catch(Exception ignored){}}
  private GradientDrawable bg(int color,int stroke,int radius){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{color,Color.rgb(Math.max(0,Color.red(color)-8),Math.max(0,Color.green(color)-8),Math.max(0,Color.blue(color)-8))});d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
  private TextView txt(String s,float size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER);t.setIncludeFontPadding(true);t.setTypeface(android.graphics.Typeface.create("sans-serif",bold?1:0));return t;}
  private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
  private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER);return l;}
  private void buildHome(){
    root=col();root.setBackgroundColor(BG);
    ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setClipToPadding(false);scroll.setVerticalScrollBarEnabled(false);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
    body=col();body.setPadding(dp(14),dp(10),dp(14),dp(8));scroll.addView(body);
    LinearLayout top=row();IconView settings=new IconView(this,0,GOLD);settings.setBackground(bg(CARD,0xff303442,18));top.addView(settings,new LinearLayout.LayoutParams(dp(52),dp(52)));settings.setOnClickListener(v->showSettings());
    LinearLayout brand=col();TextView title=txt("FLASHLIGHT PRO",22,Color.WHITE,true);title.setTypeface(android.graphics.Typeface.create("sans-serif-black",3));TextView sub=txt("—  YOUR POCKET LIGHT  —",10,MUTED,true);brand.addView(title);brand.addView(sub);top.addView(brand,new LinearLayout.LayoutParams(0,dp(56),1));
    IconView language=new IconView(this,7,Color.WHITE);language.setBackground(bg(CARD,0xff303442,18));top.addView(language,new LinearLayout.LayoutParams(dp(52),dp(52)));language.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("اللغة").setItems(new String[]{"العربية","English"},(d,w)->Toast.makeText(this,w==0?"العربية":"English",Toast.LENGTH_SHORT).show()).show());body.addView(top);
    int screenH=getResources().getDisplayMetrics().heightPixels;int heroH=Math.max(250,Math.min(300,(int)(screenH/getResources().getDisplayMetrics().density*.30f)));
    hero=new HeroView(this);LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,dp(heroH));hp.topMargin=dp(2);body.addView(hero,hp);hero.setOnClickListener(v->toggleTorch());
    status=txt(torch?"المصباح يعمل":"المصباح مطفأ",24,GOLD,true);body.addView(status);TextView hint=txt("اضغط لتشغيل أو إطفاء المصباح",16,MUTED,false);body.addView(hint);
    View gap=new View(this);body.addView(gap,new LinearLayout.LayoutParams(1,dp(12)));
    String[] labels={"SOS","وميض سريع","وميض بطيء","مؤقت الإطفاء","السطوع","وضع الطوارئ"};
    LinearLayout grid=col();for(int r=0;r<2;r++){LinearLayout line=row();for(int c=0;c<3;c++){final int ix=r*3+c;LinearLayout tile=col();tile.setGravity(Gravity.CENTER);tile.setBackground(bg(CARD,0xff2b2e3b,23));IconView icon=new IconView(this,ix+1,ix==0?0xffff574e:GOLD);tile.addView(icon,new LinearLayout.LayoutParams(dp(54),dp(48)));TextView label=txt(labels[ix],15,Color.WHITE,true);tile.addView(label);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(88),1);p.setMargins(dp(3),dp(3),dp(3),dp(3));line.addView(tile,p);tile.setOnClickListener(v->action(ix));}grid.addView(line);}body.addView(grid);
    LinearLayout info=row();info.setBackground(bg(CARD,0xff303442,30));IconView batteryIcon=new IconView(this,8,0xff62d6a4);info.addView(batteryIcon,new LinearLayout.LayoutParams(dp(30),dp(42)));battery=txt("البطارية: --%",15,Color.WHITE,false);info.addView(battery,new LinearLayout.LayoutParams(0,dp(48),1));View divider=new View(this);divider.setBackgroundColor(0xff515563);info.addView(divider,new LinearLayout.LayoutParams(dp(1),dp(27)));IconView check=new IconView(this,9,0xff35d34b);info.addView(check,new LinearLayout.LayoutParams(dp(30),dp(42)));TextView ready=txt("جاهز للاستخدام",15,Color.WHITE,false);info.addView(ready,new LinearLayout.LayoutParams(0,dp(48),1));LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,dp(50));ip.topMargin=dp(7);body.addView(info,ip);updateBattery();
    LinearLayout nav=row();nav.setBackground(bg(CARD,0xff303442,28));String[] tabs={"الرئيسية","المزيد","حول التطبيق","الدعم"};for(int i=0;i<4;i++){final int ix=i;LinearLayout item=col();item.setGravity(Gravity.CENTER);IconView ic=new IconView(this,10+i,i==0?GOLD:MUTED);item.addView(ic,new LinearLayout.LayoutParams(dp(30),dp(30)));item.addView(txt(tabs[i],13,i==0?GOLD:MUTED,true));LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(0,dp(66),1);nav.addView(item,np);item.setOnClickListener(v->openPage(ix));}LinearLayout.LayoutParams navp=new LinearLayout.LayoutParams(-1,dp(70));navp.setMargins(dp(1),dp(5),dp(1),dp(5));root.addView(nav,navp);
    setContentView(root);
  }
  private void refreshTorchUi(){if(status!=null)status.setText(pattern?(torch?"الوميض يعمل":"الوميض متوقف"):(torch?"المصباح يعمل":"المصباح مطفأ"));if(hero!=null)hero.invalidate();}
  private void updateBattery(){try{Intent i=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));if(i!=null&&battery!=null){int level=i.getIntExtra("level",0),scale=i.getIntExtra("scale",100);battery.setText("البطارية: "+(level*100/Math.max(1,scale))+"%");}}catch(Exception ignored){}}
  private void toggleTorch(){if(pattern){stopPattern();setTorch(false);return;}if(cameraId==null){new AlertDialog.Builder(this).setMessage("لم يتم العثور على فلاش في هذا الجهاز.").setPositiveButton("حسناً",null).show();return;}if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.CAMERA},41);return;}setTorch(!torch);}
  private void setTorch(boolean on){stopPattern();if(cameraId==null)return;try{if(on){if(Build.VERSION.SDK_INT>=33){try{camera.turnOnTorchWithStrengthLevel(cameraId,strength);}catch(Exception e){camera.setTorchMode(cameraId,true);}}else camera.setTorchMode(cameraId,true);}else camera.setTorchMode(cameraId,false);torch=on;refreshTorchUi();}catch(Exception e){torch=false;refreshTorchUi();Toast.makeText(this,"تعذر تشغيل الفلاش. أغلق تطبيق الكاميرا وحاول مجدداً.",Toast.LENGTH_LONG).show();}}
  @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==41&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)setTorch(true);else if(r==41)Toast.makeText(this,"يلزم السماح بإذن الكاميرا لتشغيل الفلاش.",Toast.LENGTH_LONG).show();}
  private void action(int ix){if(ix==0){startPattern(new long[]{180,180,180,500,500,180,180,180,500,500,180,180,180,1100},true);return;}if(ix==1){startPattern(new long[]{130,130},false);return;}if(ix==2){startPattern(new long[]{650,650},false);return;}if(ix==3){String[] a={"30 ثانية","1 دقيقة","5 دقائق","10 دقائق","30 دقيقة","إلغاء المؤقت"};long[] ms={30000,60000,300000,600000,1800000};new AlertDialog.Builder(this).setTitle("مؤقت الإطفاء").setItems(a,(d,w)->{if(timerTask!=null)handler.removeCallbacks(timerTask);if(w==5){timerTask=null;Toast.makeText(this,"تم إلغاء المؤقت",Toast.LENGTH_SHORT).show();}else{timerTask=()->{setTorch(false);timerTask=null;};handler.postDelayed(timerTask,ms[w]);Toast.makeText(this,"تم ضبط مؤقت الإطفاء",Toast.LENGTH_SHORT).show();}}).show();return;}if(ix==4){showBrightness();return;}if(ix==5){if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.CAMERA},41);return;}setTorch(true);Toast.makeText(this,"وضع الطوارئ مفعل",Toast.LENGTH_SHORT).show();}}
  private void startPattern(long[] intervals,boolean sos){if(pattern){stopPattern();setTorch(false);return;}if(cameraId==null){toggleTorch();return;}if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.CAMERA},41);return;}stopPattern();pattern=true;final int[] index={0};patternTask=new Runnable(){public void run(){if(!pattern)return;boolean on=(index[0]%2)==0;try{camera.setTorchMode(cameraId,on);torch=on;refreshTorchUi();}catch(Exception e){stopPattern();setTorch(false);Toast.makeText(MainActivity.this,"تعذر تشغيل نمط الوميض",Toast.LENGTH_SHORT).show();return;}long delay=intervals[index[0]%intervals.length];index[0]++;handler.postDelayed(this,delay);}};handler.post(patternTask);}
  private void stopPattern(){pattern=false;if(patternTask!=null)handler.removeCallbacks(patternTask);patternTask=null;}
  private void showBrightness(){if(Build.VERSION.SDK_INT<33){new AlertDialog.Builder(this).setTitle("السطوع").setMessage("التحكم بقوة الفلاش يتطلب Android 13 أو أحدث ودعماً من الجهاز.").setPositiveButton("حسناً",null).show();return;}try{Integer max=camera.getCameraCharacteristics(cameraId).get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL);if(max==null||max<=1){new AlertDialog.Builder(this).setMessage("هذا الجهاز لا يدعم تغيير شدة الفلاش.").setPositiveButton("حسناً",null).show();return;}SeekBar bar=new SeekBar(this);bar.setMax(max-1);bar.setProgress(Math.min(max-1,strength-1));new AlertDialog.Builder(this).setTitle("مستوى السطوع").setView(bar).setPositiveButton("تطبيق",(d,w)->{strength=bar.getProgress()+1;if(torch)try{camera.turnOnTorchWithStrengthLevel(cameraId,strength);}catch(Exception ignored){}}).setNegativeButton("إلغاء",null).show();}catch(Exception e){Toast.makeText(this,"تعذر قراءة مستويات السطوع",Toast.LENGTH_SHORT).show();}}
  private void showSettings(){String[] opts={"الاهتزاز: "+(vibration?"مفعل":"متوقف"),"الأصوات: "+(sounds?"مفعلة":"متوقفة"),"اللغة","حول التطبيق"};new AlertDialog.Builder(this).setTitle("الإعدادات").setItems(opts,(d,w)->{if(w==0){vibration=!vibration;prefs.edit().putBoolean("vibration",vibration).apply();}else if(w==1){sounds=!sounds;prefs.edit().putBoolean("sounds",sounds).apply();}else if(w==2)new AlertDialog.Builder(this).setItems(new String[]{"العربية","English"},(x,y)->Toast.makeText(this,"يمكن تفعيل اللغة المختارة في إصدار لاحق.",Toast.LENGTH_SHORT).show()).show();else openPage(2);}).show();}
  private void openPage(int ix){if(ix==0){buildHome();return;}LinearLayout page=col();page.setPadding(dp(20),dp(25),dp(20),dp(20));page.setBackgroundColor(BG);TextView back=txt("رجوع  ‹",17,GOLD,true);back.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);page.addView(back,new LinearLayout.LayoutParams(-1,dp(48)));back.setOnClickListener(v->buildHome());page.addView(txt(ix==1?"المزيد":ix==2?"حول التطبيق":"الدعم",27,GOLD,true));if(ix==1){addOption(page,"إضاءة الشاشة البيضاء","تشغيل الشاشة كمصدر إضاءة إضافي",()->whiteScreen());addOption(page,"تشغيل المصباح","تشغيل فلاش الكاميرا",()->toggleTorch());addOption(page,"إيقاف جميع المؤثرات","إيقاف الوميض والمصباح",()->{stopPattern();setTorch(false);});}else if(ix==2){page.addView(txt("FLASHLIGHT PRO",23,Color.WHITE,true));page.addView(txt("YOUR POCKET LIGHT",13,MUTED,true));page.addView(txt("الإصدار 1.0.0",16,Color.WHITE,false));page.addView(txt("مصباح يدوي بتصميم أسود وذهبي.",16,MUTED,false));}else{addOption(page,"الأسئلة الشائعة","معلومات حول تشغيل الفلاش",()->new AlertDialog.Builder(this).setMessage("امنح التطبيق إذن الكاميرا لتشغيل فلاش الجهاز.").setPositiveButton("حسناً",null).show());addOption(page,"الإبلاغ عن مشكلة","ملاحظاتك تساعدنا على تحسين التطبيق",()->new AlertDialog.Builder(this).setMessage("يمكنك إرسال تفاصيل المشكلة من صفحة المشروع على GitHub.").setPositiveButton("حسناً",null).show());}setContentView(page);}
  private void addOption(LinearLayout parent,String title,String desc,Runnable action){LinearLayout box=col();box.setPadding(dp(15),dp(12),dp(15),dp(12));box.setBackground(bg(CARD,0xff303442,18));box.addView(txt(title,17,Color.WHITE,true));box.addView(txt(desc,13,MUTED,false));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(76));p.topMargin=dp(12);parent.addView(box,p);box.setOnClickListener(v->action.run());}
  private void whiteScreen(){final Dialog d=new Dialog(this);TextView close=txt("إغلاق",20,BG,true);close.setBackgroundColor(Color.WHITE);d.getWindow();d.setContentView(close);d.getWindow();d.show();d.getWindow().setBackgroundDrawableResource(android.R.color.white);d.getWindow().setLayout(-1,-1);close.setOnClickListener(v->d.dismiss());}
  @Override protected void onStop(){super.onStop();stopPattern();if(timerTask!=null){handler.removeCallbacks(timerTask);timerTask=null;}if(torch)setTorch(false);}
  @Override protected void onDestroy(){stopPattern();if(torch)setTorch(false);if(camera!=null&&torchCallback!=null)camera.unregisterTorchCallback(torchCallback);super.onDestroy();}

  private class IconView extends View{
    Paint p=new Paint(3);int type,color;IconView(Context c,int t,int col){super(c);type=t;color=col;}
    void line(Canvas c,float x,float y,float x2,float y2){c.drawLine(x,y,x2,y2,p);}
    protected void onDraw(Canvas c){super.onDraw(c);float cx=getWidth()/2f,cy=getHeight()/2f,s=Math.min(getWidth(),getHeight())*.34f;p.setColor(color);p.setStrokeWidth(dp(2.5f));p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);p.setStyle(Paint.Style.STROKE);
      if(type==0){c.drawCircle(cx,cy,s*.65f,p);for(int i=0;i<8;i++){double a=i*Math.PI/4;line(c,cx+(float)Math.cos(a)*s*.82f,cy+(float)Math.sin(a)*s*.82f,cx+(float)Math.cos(a)*s*1.08f,cy+(float)Math.sin(a)*s*1.08f);}}
      else if(type==1){p.setStyle(Paint.Style.FILL);c.drawRoundRect(cx-s*.7f,cy-s*.6f,cx+s*.7f,cy+s*.6f,dp(7),dp(7),p);p.setColor(Color.WHITE);c.drawCircle(cx,cy,dp(3),p);}
      else if(type==2){p.setStyle(Paint.Style.FILL);Path q=new Path();q.moveTo(cx-s*.1f,cy-s);q.lineTo(cx-s*.65f,cy+s*.05f);q.lineTo(cx-s*.05f,cy+s*.05f);q.lineTo(cx-s*.25f,cy+s);q.lineTo(cx+s*.65f,cy-s*.18f);q.lineTo(cx+s*.05f,cy-s*.18f);q.close();c.drawPath(q,p);}
      else if(type==3){Path q=new Path();q.moveTo(cx-s,cy);q.cubicTo(cx-s*.5f,cy-s*.8f,cx-s*.2f,cy+s*.8f,cx,cy);q.cubicTo(cx+s*.3f,cy-s*.8f,cx+s*.5f,cy+s*.8f,cx+s,cy);c.drawPath(q,p);}
      else if(type==4){c.drawCircle(cx,cy,s*.72f,p);line(c,cx,cy-s*.4f,cx,cy);line(c,cx,cy,cx+s*.36f,cy);}
      else if(type==5){c.drawCircle(cx,cy,s*.42f,p);for(int i=0;i<8;i++){double a=i*Math.PI/4;line(c,cx+(float)Math.cos(a)*s*.65f,cy+(float)Math.sin(a)*s*.65f,cx+(float)Math.cos(a)*s,cy+(float)Math.sin(a)*s);}}
      else if(type==6){c.drawRoundRect(cx-s*.55f,cy-s*.8f,cx+s*.55f,cy+s*.8f,dp(5),dp(5),p);c.drawRect(cx-s*.3f,cy-s*.5f,cx+s*.3f,cy-s*.1f,p);c.drawCircle(cx,cy+s*.35f,dp(2),p);}
      else if(type==7){p.setTextSize(dp(26));p.setTypeface(Typeface.DEFAULT_BOLD);p.setStyle(Paint.Style.FILL);c.drawText("文",cx-s*.8f,cy+s*.3f,p);c.drawText("A",cx+s*.15f,cy+s*.45f,p);}
      else if(type==8){p.setStyle(Paint.Style.STROKE);c.drawRoundRect(cx-s*.55f,cy-s*.8f,cx+s*.55f,cy+s*.8f,dp(3),dp(3),p);line(c,cx-s*.2f,cy-s,cx+s*.2f,cy-s);}
      else if(type==9){p.setStyle(Paint.Style.FILL);c.drawCircle(cx,cy,s*.9f,p);p.setColor(BG);p.setStrokeWidth(dp(2.5f));p.setStyle(Paint.Style.STROKE);line(c,cx-s*.42f,cy,cx-s*.12f,cy+s*.3f);line(c,cx-s*.12f,cy+s*.3f,cx+s*.45f,cy-s*.35f);}
      else if(type>=10){p.setStyle(Paint.Style.STROKE);if(type==10){Path q=new Path();q.moveTo(cx-s*.8f,cy);q.lineTo(cx,cy-s*.8f);q.lineTo(cx+s*.8f,cy);q.lineTo(cx+s*.8f,cy+s*.7f);q.lineTo(cx-s*.8f,cy+s*.7f);q.close();c.drawPath(q,p);}else if(type==11){for(int i=0;i<4;i++)for(int j=0;j<4;j++)c.drawRect(cx-s*.7f+j*s*.42f,cy-s*.7f+i*s*.42f,cx-s*.42f+j*s*.42f,cy-s*.42f+i*s*.42f,p);}else if(type==12){c.drawCircle(cx,cy,s*.85f,p);p.setStyle(Paint.Style.FILL);p.setTextSize(dp(19));c.drawText("i",cx,cy+s*.45f,p);}else{c.drawArc(cx-s*.8f,cy-s*.8f,cx+s*.8f,cy+s*.8f,190,160,false,p);c.drawRoundRect(cx-s,cy-s*.1f,cx-s*.65f,cy+s*.55f,dp(5),dp(5),p);c.drawRoundRect(cx+s*.65f,cy-s*.1f,cx+s,cy+s*.55f,dp(5),dp(5),p);}}
      p.setStyle(Paint.Style.FILL);
    }
  }
  private class HeroView extends View{
    Paint p=new Paint(3);HeroView(Context c){super(c);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
    protected void onDraw(Canvas canvas){super.onDraw(canvas);float w=getWidth(),cx=w/2f,h=getHeight(),unit=Math.min(w/390f,1.15f);canvas.save();float verticalScale=Math.min(1f,(h/unit)/370f);canvas.scale(unit,unit*verticalScale,cx,h*.5f);float top=h/unit*.06f;
      // Atmospheric halo and light rays above the flashlight.
      p.setShader(new RadialGradient(cx,top+dp(88),dp(torch?220:180),new int[]{torch?0x99fff4ca:0x445d647c,0x183b4257,0x0005070e},null,Shader.TileMode.CLAMP));canvas.drawRect(0,0,w,h/unit,p);p.setShader(null);
      if(torch){p.setShader(new RadialGradient(cx,top+dp(72),dp(210),new int[]{0xefffffff,0x77e9f2ff,0x22dce8ff,0x0005070e},null,Shader.TileMode.CLAMP));canvas.drawCircle(cx,top+dp(65),dp(205),p);p.setShader(null);Path beam=new Path();beam.moveTo(cx-dp(27),top+dp(70));beam.lineTo(cx-dp(170),top-dp(12));beam.lineTo(cx+dp(170),top-dp(12));beam.lineTo(cx+dp(27),top+dp(70));beam.close();p.setShader(new LinearGradient(0,top,0,top+dp(100),0x66ffffff,0x00ffffff,Shader.TileMode.CLAMP));canvas.drawPath(beam,p);p.setShader(null);}
      float bodyTop=top+dp(75), bodyBottom=top+dp(215);
      // Metal flashlight head.
      p.setShader(new LinearGradient(cx-dp(95),bodyTop,cx+dp(95),bodyBottom,new int[]{0xff080a11,0xff343844,0xff090b12},null,Shader.TileMode.CLAMP));canvas.drawRoundRect(cx-dp(91),bodyTop,cx+dp(91),bodyBottom,dp(28),dp(28),p);p.setShader(null);
      p.setColor(0xff272b35);canvas.drawRoundRect(cx-dp(92),bodyTop-dp(15),cx+dp(92),bodyTop+dp(17),dp(15),dp(15),p);
      p.setColor(0xff080a10);canvas.drawRoundRect(cx-dp(83),bodyTop+dp(25),cx+dp(83),bodyBottom-dp(5),dp(15),dp(15),p);
      p.setColor(GOLD);p.setStrokeWidth(dp(3));canvas.drawLine(cx-dp(84),bodyTop+dp(48),cx+dp(84),bodyTop+dp(48),p);
      // Lens ring and white emitter.
      p.setShader(new LinearGradient(cx-dp(78),0,cx+dp(78),0,new int[]{0xff656b79,0xfff1f3f7,0xff6b7180},null,Shader.TileMode.CLAMP));canvas.drawRoundRect(cx-dp(77),bodyTop-dp(19),cx+dp(77),bodyTop+dp(4),dp(12),dp(12),p);p.setShader(null);
      p.setColor(torch?Color.WHITE:0xffb7bbc5);canvas.drawOval(cx-dp(45),bodyTop-dp(16),cx+dp(45),bodyTop+dp(1),p);
      if(torch){p.setShader(new RadialGradient(cx,bodyTop-dp(9),dp(68),new int[]{0xffffffff,0x99fff4c5,0x00ffffff},null,Shader.TileMode.CLAMP));canvas.drawCircle(cx,bodyTop-dp(9),dp(68),p);p.setShader(null);}
      // Large circular switch housing.
      float cy=top+dp(230);p.setShader(new RadialGradient(cx,cy,dp(130),new int[]{0xff555968,0xff20232e,0xff090b12},null,Shader.TileMode.CLAMP));canvas.drawCircle(cx,cy,dp(119),p);p.setShader(null);
      p.setColor(0xff090b12);canvas.drawCircle(cx,cy,dp(104),p);
      p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(7));p.setColor(GOLD);p.setShadowLayer(dp(torch?22:12),0,0,GOLD);canvas.drawCircle(cx,cy,dp(91),p);p.clearShadowLayer();p.setStyle(Paint.Style.FILL);
      p.setShader(new RadialGradient(cx,cy,dp(86),new int[]{torch?0xff262a30:0xff171a24,0xff080a10},null,Shader.TileMode.CLAMP));canvas.drawCircle(cx,cy,dp(85),p);p.setShader(null);
      // Power glyph.
      p.setColor(GOLD);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(10));p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);RectF arc=new RectF(cx-dp(30),cy-dp(30),cx+dp(30),cy+dp(31));canvas.drawArc(arc,135,270,false,p);canvas.drawLine(cx,cy-dp(50),cx,cy-dp(10),p);p.setStyle(Paint.Style.FILL);p.setStrokeCap(Paint.Cap.BUTT);
      p.setColor(Color.WHITE);p.setTextSize(dp(15));p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));p.setTextAlign(Paint.Align.CENTER);canvas.drawText(torch?"ON":"OFF",cx,cy+dp(85),p);
      canvas.restore();
    }
  }
}