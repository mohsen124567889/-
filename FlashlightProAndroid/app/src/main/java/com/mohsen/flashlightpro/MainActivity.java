package com.mohsen.flashlightpro;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.hardware.camera2.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
  private static final int BG=Color.rgb(5,7,14), CARD=Color.rgb(20,22,31), GOLD=Color.rgb(255,211,42), PALE=Color.rgb(255,229,91), MUTED=Color.rgb(164,166,178);
  private CameraManager camera; private String cameraId; private boolean torch=false, pattern=false, vibration=true, sounds=true;
  private int strength=1; private boolean english=false; private String languageCode="ar"; private Handler handler=new Handler(Looper.getMainLooper()); private Runnable patternTask,timerTask;
  private android.content.SharedPreferences prefs; private TextView status,battery; private HeroView hero; private LinearLayout root,body;
  private CameraManager.TorchCallback torchCallback;

  @Override public void onCreate(Bundle b){super.onCreate(b); getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);getWindow().getDecorView().setSystemUiVisibility(0);
    prefs=getSharedPreferences("flashlight_pro",MODE_PRIVATE);vibration=prefs.getBoolean("vibration",true);sounds=prefs.getBoolean("sounds",true);english=prefs.getBoolean("english",false);languageCode=prefs.getString("languageCode",english?"en":"ar");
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
    LinearLayout brand=col();SpannableString logo=new SpannableString("FLASHLIGHT PRO");logo.setSpan(new ForegroundColorSpan(GOLD),11,14,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);TextView title=txt(logo.toString(),22,Color.WHITE,true);title.setText(logo);title.setTypeface(android.graphics.Typeface.create("sans-serif-black",3));TextView sub=txt("—  YOUR POCKET LIGHT  —",10,MUTED,true);brand.addView(title);brand.addView(sub);top.addView(brand,new LinearLayout.LayoutParams(0,dp(56),1));
    IconView language=new IconView(this,7,Color.WHITE);language.setBackground(bg(CARD,0xff303442,18));top.addView(language,new LinearLayout.LayoutParams(dp(52),dp(52)));language.setOnClickListener(v->showLanguages());body.addView(top);
    int screenH=getResources().getDisplayMetrics().heightPixels;int heroH=Math.max(270,Math.min(330,(int)(screenH/getResources().getDisplayMetrics().density*.36f)));
    hero=new HeroView(this);LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,dp(heroH));hp.topMargin=dp(2);body.addView(hero,hp);hero.setOnClickListener(v->toggleTorch());
    status=txt(torch?(english?"Flashlight ON":"المصباح يعمل"):(english?"Flashlight OFF":"المصباح مطفأ"),24,GOLD,true);body.addView(status);TextView hint=txt(english?"Tap to turn the flashlight on or off":"اضغط لتشغيل أو إطفاء المصباح",16,MUTED,false);body.addView(hint);
    View gap=new View(this);body.addView(gap,new LinearLayout.LayoutParams(1,dp(12)));
    String[] labels=english?new String[]{"SOS","Fast Flash","Slow Flash","Auto Off Timer","Brightness","Emergency"}:new String[]{"SOS","وميض سريع","وميض بطيء","مؤقت الإطفاء","السطوع","وضع الطوارئ"};
    LinearLayout grid=col();for(int r=0;r<2;r++){LinearLayout line=row();for(int c=0;c<3;c++){final int ix=r*3+c;LinearLayout tile=col();tile.setGravity(Gravity.CENTER);tile.setBackground(bg(CARD,0xff2b2e3b,23));IconView icon=new IconView(this,ix+1,ix==0?0xffff574e:GOLD);tile.addView(icon,new LinearLayout.LayoutParams(dp(54),dp(48)));TextView label=txt(labels[ix],15,Color.WHITE,true);tile.addView(label);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(88),1);p.setMargins(dp(3),dp(3),dp(3),dp(3));line.addView(tile,p);tile.setOnClickListener(v->action(ix));}grid.addView(line);}body.addView(grid);
    LinearLayout info=row();info.setBackground(bg(CARD,0xff303442,30));IconView batteryIcon=new IconView(this,8,0xff62d6a4);info.addView(batteryIcon,new LinearLayout.LayoutParams(dp(30),dp(42)));battery=txt(english?"Battery: --%":"البطارية: --%",15,Color.WHITE,false);info.addView(battery,new LinearLayout.LayoutParams(0,dp(48),1));View divider=new View(this);divider.setBackgroundColor(0xff515563);info.addView(divider,new LinearLayout.LayoutParams(dp(1),dp(27)));IconView check=new IconView(this,9,0xff35d34b);info.addView(check,new LinearLayout.LayoutParams(dp(30),dp(42)));TextView ready=txt(english?"Ready to use":"جاهز للاستخدام",15,Color.WHITE,false);info.addView(ready,new LinearLayout.LayoutParams(0,dp(48),1));LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,dp(50));ip.topMargin=dp(7);body.addView(info,ip);updateBattery();
    LinearLayout nav=row();nav.setBackground(bg(CARD,0xff303442,28));String[] tabs=english?new String[]{"Home","More","About","Support"}:new String[]{"الرئيسية","المزيد","حول التطبيق","الدعم"};for(int i=0;i<4;i++){final int ix=i;LinearLayout item=col();item.setGravity(Gravity.CENTER);IconView ic=new IconView(this,10+i,i==0?GOLD:MUTED);item.addView(ic,new LinearLayout.LayoutParams(dp(30),dp(30)));item.addView(txt(tabs[i],13,i==0?GOLD:MUTED,true));LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(0,dp(66),1);nav.addView(item,np);item.setOnClickListener(v->openPage(ix));}LinearLayout.LayoutParams navp=new LinearLayout.LayoutParams(-1,dp(70));navp.setMargins(dp(1),dp(5),dp(1),dp(5));root.addView(nav,navp);
    setContentView(root);
  }
  private void refreshTorchUi(){if(status!=null)status.setText(pattern?(torch?(english?"Flashing":"الوميض يعمل"):(english?"Flash stopped":"الوميض متوقف")):(torch?(english?"Flashlight ON":"المصباح يعمل"):(english?"Flashlight OFF":"المصباح مطفأ")));if(hero!=null)hero.invalidate();}
  private void updateBattery(){try{Intent i=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));if(i!=null&&battery!=null){int level=i.getIntExtra("level",0),scale=i.getIntExtra("scale",100);battery.setText((english?"Battery: ":"البطارية: ")+(level*100/Math.max(1,scale))+"%");}}catch(Exception ignored){}}
  private void toggleTorch(){if(pattern){stopPattern();setTorch(false);return;}if(cameraId==null){new AlertDialog.Builder(this).setMessage("لم يتم العثور على فلاش في هذا الجهاز.").setPositiveButton("حسناً",null).show();return;}if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.CAMERA},41);return;}setTorch(!torch);}
  private void setTorch(boolean on){stopPattern();if(cameraId==null)return;try{if(on){if(Build.VERSION.SDK_INT>=33){try{camera.turnOnTorchWithStrengthLevel(cameraId,strength);}catch(Exception e){camera.setTorchMode(cameraId,true);}}else camera.setTorchMode(cameraId,true);}else camera.setTorchMode(cameraId,false);torch=on;refreshTorchUi();}catch(Exception e){torch=false;refreshTorchUi();Toast.makeText(this,"تعذر تشغيل الفلاش. أغلق تطبيق الكاميرا وحاول مجدداً.",Toast.LENGTH_LONG).show();}}
  @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==41&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)setTorch(true);else if(r==41)Toast.makeText(this,"يلزم السماح بإذن الكاميرا لتشغيل الفلاش.",Toast.LENGTH_LONG).show();}
  private void action(int ix){if(ix==0){startPattern(new long[]{180,180,180,500,500,180,180,180,500,500,180,180,180,1100},true);return;}if(ix==1){startPattern(new long[]{130,130},false);return;}if(ix==2){startPattern(new long[]{650,650},false);return;}if(ix==3){String[] a={"30 ثانية","1 دقيقة","5 دقائق","10 دقائق","30 دقيقة","إلغاء المؤقت"};long[] ms={30000,60000,300000,600000,1800000};new AlertDialog.Builder(this).setTitle("مؤقت الإطفاء").setItems(a,(d,w)->{if(timerTask!=null)handler.removeCallbacks(timerTask);if(w==5){timerTask=null;Toast.makeText(this,"تم إلغاء المؤقت",Toast.LENGTH_SHORT).show();}else{timerTask=()->{setTorch(false);timerTask=null;};handler.postDelayed(timerTask,ms[w]);Toast.makeText(this,"تم ضبط مؤقت الإطفاء",Toast.LENGTH_SHORT).show();}}).show();return;}if(ix==4){showBrightness();return;}if(ix==5){if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.CAMERA},41);return;}setTorch(true);Toast.makeText(this,"وضع الطوارئ مفعل",Toast.LENGTH_SHORT).show();}}
  private void startPattern(long[] intervals,boolean sos){if(pattern){stopPattern();setTorch(false);return;}if(cameraId==null){toggleTorch();return;}if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.CAMERA},41);return;}stopPattern();pattern=true;final int[] index={0};patternTask=new Runnable(){public void run(){if(!pattern)return;boolean on=(index[0]%2)==0;try{camera.setTorchMode(cameraId,on);torch=on;refreshTorchUi();}catch(Exception e){stopPattern();setTorch(false);Toast.makeText(MainActivity.this,"تعذر تشغيل نمط الوميض",Toast.LENGTH_SHORT).show();return;}long delay=intervals[index[0]%intervals.length];index[0]++;handler.postDelayed(this,delay);}};handler.post(patternTask);}
  private void stopPattern(){pattern=false;if(patternTask!=null)handler.removeCallbacks(patternTask);patternTask=null;}
  private void showBrightness(){if(Build.VERSION.SDK_INT<33){new AlertDialog.Builder(this).setTitle("السطوع").setMessage("التحكم بقوة الفلاش يتطلب Android 13 أو أحدث ودعماً من الجهاز.").setPositiveButton("حسناً",null).show();return;}try{Integer max=camera.getCameraCharacteristics(cameraId).get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL);if(max==null||max<=1){new AlertDialog.Builder(this).setMessage("هذا الجهاز لا يدعم تغيير شدة الفلاش.").setPositiveButton("حسناً",null).show();return;}SeekBar bar=new SeekBar(this);bar.setMax(max-1);bar.setProgress(Math.min(max-1,strength-1));new AlertDialog.Builder(this).setTitle("مستوى السطوع").setView(bar).setPositiveButton("تطبيق",(d,w)->{strength=bar.getProgress()+1;if(torch)try{camera.turnOnTorchWithStrengthLevel(cameraId,strength);}catch(Exception ignored){}}).setNegativeButton("إلغاء",null).show();}catch(Exception e){Toast.makeText(this,"تعذر قراءة مستويات السطوع",Toast.LENGTH_SHORT).show();}}
  private LinearLayout pageBase(){LinearLayout page=col();page.setBackgroundColor(BG);page.setPadding(dp(16),dp(12),dp(16),dp(18));return page;}
  private void pageHeader(LinearLayout page,String title,int icon,Runnable back){
    LinearLayout head=row();head.setGravity(Gravity.CENTER_VERTICAL);IconView backIcon=new IconView(this,13,GOLD);backIcon.setRotation(180);backIcon.setBackground(bg(CARD,0xff343847,16));head.addView(backIcon,new LinearLayout.LayoutParams(dp(48),dp(48)));backIcon.setOnClickListener(v->back.run());
    TextView name=txt(title,21,Color.WHITE,true);name.setGravity(Gravity.CENTER);head.addView(name,new LinearLayout.LayoutParams(0,dp(52),1));
    IconView mark=new IconView(this,icon,GOLD);head.addView(mark,new LinearLayout.LayoutParams(dp(42),dp(48)));page.addView(head);
    View line=new View(this);line.setBackgroundColor(0xff292d39);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(1));lp.topMargin=dp(12);lp.bottomMargin=dp(14);page.addView(line,lp);
  }
  private void showSettings(){showSettingsPage();}
  private void showSettingsPage(){
    LinearLayout page=pageBase();pageHeader(page,english?"Settings":"الإعدادات",0,()->buildHome());
    TextView intro=txt(english?"Customize your flashlight experience":"تحكم في تجربة استخدام المصباح",14,MUTED,false);intro.setGravity(Gravity.RIGHT);page.addView(intro);
    addSettingCard(page,english?"General":"عام",english?"Customize app preferences":"تخصيص تفضيلات التطبيق",0,()->showPreferencePage(0));
    addSettingCard(page,english?"Language":"اللغة",english?"Choose the app language":"اختر لغة التطبيق",7,()->showLanguages());
    addSettingCard(page,english?"Vibration":"الاهتزاز",english?(vibration?"Enabled":"Disabled"):(vibration?"مفعل":"متوقف"),14,()->showPreferencePage(1));
    addSettingCard(page,english?"Sounds":"الأصوات",english?(sounds?"Enabled":"Disabled"):(sounds?"مفعلة":"متوقفة"),15,()->showPreferencePage(2));
    addSettingCard(page,english?"Display":"المظهر",english?"Dark premium theme":"المظهر الداكن الفاخر",5,()->showPreferencePage(3));
    addSettingCard(page,english?"About app":"حول التطبيق",english?"Version and app information":"الإصدار ومعلومات التطبيق",12,()->openPage(2));
    setContentView(page);
  }
  private void addSettingCard(LinearLayout parent,String title,String desc,int icon,Runnable action){
    LinearLayout card=row();card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(dp(12),dp(8),dp(12),dp(8));card.setBackground(bg(CARD,0xff303442,19));card.setElevation(dp(5));
    IconView iv=new IconView(this,icon,GOLD);card.addView(iv,new LinearLayout.LayoutParams(dp(42),dp(46)));
    LinearLayout texts=col();TextView t=txt(title,16,Color.WHITE,true);t.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);TextView d=txt(desc,12,MUTED,false);d.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);texts.addView(t);texts.addView(d);LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,-2,1);tp.setMargins(dp(10),0,dp(8),0);card.addView(texts,tp);
    TextView arrow=txt("‹",28,GOLD,true);card.addView(arrow,new LinearLayout.LayoutParams(dp(24),dp(42)));
    LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,dp(76));cp.topMargin=dp(10);parent.addView(card,cp);card.setOnClickListener(v->action.run());
  }
  private void showLanguages(){
    LinearLayout page=pageBase();pageHeader(page,english?"Choose language":"اختر اللغة",7,()->showSettingsPage());
    ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setVerticalScrollBarEnabled(false);page.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
    LinearLayout content=col();scroll.addView(content);
    addLanguageSection(content,english?"IMPORTANT LANGUAGES":"أهم اللغات",true);
    addLanguageRow(content,"العربية","Arabic","ar");
    addLanguageRow(content,"English","English","en");
    addLanguageSection(content,english?"WORLD LANGUAGES":"اللغات العالمية",false);
    String[][] langs={
      {"中文","Chinese","zh"},{"हिन्दी","Hindi","hi"},{"Español","Spanish","es"},{"Français","French","fr"},{"বাংলা","Bengali","bn"},{"Português","Portuguese","pt"},{"Русский","Russian","ru"},{"اردو","Urdu","ur"},{"日本語","Japanese","ja"},{"Deutsch","German","de"},{"한국어","Korean","ko"},{"Türkçe","Turkish","tr"},{"فارسی","Persian","fa"},{"Italiano","Italian","it"},{"Bahasa Indonesia","Indonesian","id"},{"ไทย","Thai","th"},{"Tiếng Việt","Vietnamese","vi"},{"Polski","Polish","pl"},{"Українська","Ukrainian","uk"},{"Nederlands","Dutch","nl"},{"Ελληνικά","Greek","el"},{"עברית","Hebrew","he"},{"Svenska","Swedish","sv"},{"Norsk","Norwegian","no"},{"Dansk","Danish","da"},{"Suomi","Finnish","fi"},{"Kiswahili","Swahili","sw"},{"മലയാളം","Malayalam","ml"},{"தமிழ்","Tamil","ta"},{"తెలుగు","Telugu","te"},{"ગુજરાતી","Gujarati","gu"},{"मराठी","Marathi","mr"},{"नेपाली","Nepali","ne"},{"ភាសាខ្មែរ","Khmer","km"},{"မြန်မာ","Burmese","my"},{"Filipino","Filipino","fil"},{"Română","Romanian","ro"},{"Magyar","Hungarian","hu"},{"Čeština","Czech","cs"},{"Български","Bulgarian","bg"},{"Српски","Serbian","sr"},{"Hrvatski","Croatian","hr"},{"Slovenčina","Slovak","sk"},{"বাংলা","Bengali","bn"},{"Azərbaycan","Azerbaijani","az"},{"ქართული","Georgian","ka"},{"қазақша","Kazakh","kk"},{"ئۇيغۇرچە","Uyghur","ug"},{"O‘zbek","Uzbek","uz"},{"پښتو","Pashto","ps"},{"አማርኛ","Amharic","am"},{"မြန်မာ","Burmese","my"},{"Català","Catalan","ca"},{"Euskara","Basque","eu"},{"Galego","Galician","gl"},{"Íslenska","Icelandic","is"},{"Latviešu","Latvian","lv"},{"Lietuvių","Lithuanian","lt"},{"Shqip","Albanian","sq"},{"Македонски","Macedonian","mk"},{"Bosanski","Bosnian","bs"},{"Հայերեն","Armenian","hy"},{"မြန်မာ","Burmese","my"},{"Afrikaans","Afrikaans","af"},{"Zulu","Zulu","zu"},{"Yorùbá","Yoruba","yo"},{"Hausa","Hausa","ha"},{"فارسی","Dari","prs"}
    };
    java.util.HashSet<String> seen=new java.util.HashSet<>();
    for(String[] l:langs)if(seen.add(l[2]))addLanguageRow(content,l[0],l[1],l[2]);
    setContentView(page);
  }
  private void addLanguageSection(LinearLayout parent,String title,boolean important){
    LinearLayout section=row();section.setPadding(dp(14),dp(11),dp(14),dp(11));section.setBackground(bg(0xff222631,0xff3a3e4b,15));
    TextView label=txt(title,14,GOLD,true);label.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);section.addView(label,new LinearLayout.LayoutParams(0,dp(26),1));
    if(important){TextView tag=txt(english?"PRIORITY":"مهمة",10,Color.WHITE,true);tag.setPadding(dp(9),dp(4),dp(9),dp(4));tag.setBackground(bg(0xff35313a,0xff62502a,12));section.addView(tag);}
    LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(48));p.topMargin=dp(10);parent.addView(section,p);
  }
  private void addLanguageRow(LinearLayout parent,String nativeName,String englishName,String code){
    boolean selected=languageCode.equals(code);
    LinearLayout item=row();item.setGravity(Gravity.CENTER_VERTICAL);item.setPadding(dp(14),dp(5),dp(14),dp(5));item.setBackground(bg(CARD,selected?0xff80651d:0xff303442,16));item.setElevation(dp(3));
    TextView name=txt(nativeName,17,Color.WHITE,true);name.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);item.addView(name,new LinearLayout.LayoutParams(0,dp(48),1));
    TextView sub=txt(englishName,12,MUTED,false);sub.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);item.addView(sub,new LinearLayout.LayoutParams(dp(94),dp(48)));
    TextView check=txt(selected?"✓":"",19,Color.WHITE,true);check.setBackground(bg(selected?0xff19b94a:0xff303440,selected?0xff35e66a:0xff555967,50));item.addView(check,new LinearLayout.LayoutParams(dp(27),dp(27)));
    LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(60));p.topMargin=dp(7);parent.addView(item,p);
    item.setOnClickListener(v->{languageCode=code;english="en".equals(code);prefs.edit().putString("languageCode",code).putBoolean("english",english).apply();showLanguages();});
  }
  private void showPreferencePage(int which){
    String title=which==0?(english?"General settings":"الإعدادات العامة"):which==1?(english?"Vibration":"الاهتزاز"):which==2?(english?"Sounds":"الأصوات"):(english?"Appearance":"المظهر");
    int icon=which==0?0:which==1?14:which==2?15:5;LinearLayout page=pageBase();pageHeader(page,title,icon,()->showSettingsPage());
    if(which==0){addSettingCard(page,english?"Language":"اللغة",english?"Select Arabic or English":"تحديد العربية أو الإنجليزية",7,()->showLanguages());addSettingCard(page,english?"About app":"حول التطبيق",english?"App version and details":"إصدار التطبيق وتفاصيله",12,()->openPage(2));}
    else if(which==1||which==2){boolean value=which==1?vibration:sounds;String label=which==1?(english?"Vibration":"الاهتزاز"):(english?"Sound effects":"المؤثرات الصوتية");Switch sw=new Switch(this);sw.setText(english?"Enable":"تفعيل");sw.setTextColor(Color.WHITE);sw.setTextSize(17);sw.setChecked(value);sw.setButtonTintList(android.content.res.ColorStateList.valueOf(GOLD));sw.setOnCheckedChangeListener((b,on)->{if(which==1){vibration=on;prefs.edit().putBoolean("vibration",on).apply();}else{sounds=on;prefs.edit().putBoolean("sounds",on).apply();}});LinearLayout card=col();card.setPadding(dp(16),dp(14),dp(16),dp(14));card.setBackground(bg(CARD,0xff303442,18));TextView desc=txt(label,17,Color.WHITE,true);desc.setGravity(Gravity.RIGHT);card.addView(desc);card.addView(sw);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(100));p.topMargin=dp(10);page.addView(card,p);}
    else {addSettingCard(page,english?"Dark theme":"المظهر الداكن",english?"Premium black and gold interface":"واجهة سوداء وذهبية فاخرة",5,()->Toast.makeText(this,english?"Dark theme is active":"المظهر الداكن مفعل",Toast.LENGTH_SHORT).show());}
    setContentView(page);
  }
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
      else if(type>=10){p.setStyle(Paint.Style.STROKE);if(type==10){Path q=new Path();q.moveTo(cx-s*.8f,cy);q.lineTo(cx,cy-s*.8f);q.lineTo(cx+s*.8f,cy);q.lineTo(cx+s*.8f,cy+s*.7f);q.lineTo(cx-s*.8f,cy+s*.7f);q.close();c.drawPath(q,p);}else if(type==11){for(int i=0;i<4;i++)for(int j=0;j<4;j++)c.drawRect(cx-s*.7f+j*s*.42f,cy-s*.7f+i*s*.42f,cx-s*.42f+j*s*.42f,cy-s*.42f+i*s*.42f,p);}else if(type==12){c.drawCircle(cx,cy,s*.85f,p);p.setStyle(Paint.Style.FILL);p.setTextSize(dp(19));c.drawText("i",cx,cy+s*.45f,p);}else if(type==13){line(c,cx+s*.65f,cy,cx-s*.55f,cy);line(c,cx-s*.55f,cy,cx-s*.05f,cy-s*.5f);line(c,cx-s*.55f,cy,cx-s*.05f,cy+s*.5f);}else{c.drawArc(cx-s*.8f,cy-s*.8f,cx+s*.8f,cy+s*.8f,190,160,false,p);c.drawRoundRect(cx-s,cy-s*.1f,cx-s*.65f,cy+s*.55f,dp(5),dp(5),p);c.drawRoundRect(cx+s*.65f,cy-s*.1f,cx+s,cy+s*.55f,dp(5),dp(5),p);}}
      p.setStyle(Paint.Style.FILL);
    }
  }
  private class HeroView extends View{
    Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    HeroView(Context c){super(c);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
    private void fill(Canvas c,int color){p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(color);p.clearShadowLayer();}
    protected void onDraw(Canvas canvas){
      super.onDraw(canvas);
      float w=getWidth(),h=getHeight(),cx=w/2f,unit=Math.min(w/dp(360),h/dp(320));
      canvas.save();canvas.translate(cx,h*.02f);canvas.scale(unit,unit);
      float H=dp(320),x=0;
      // Deep atmospheric halo behind the premium metal flashlight.
      p.setShader(new RadialGradient(0,dp(95),dp(torch?205:170),new int[]{torch?0x88fff4d0:0x443c465f,0x222a3145,0x0005070e},null,Shader.TileMode.CLAMP));
      canvas.drawCircle(0,dp(105),dp(205),p);p.setShader(null);
      if(torch){
        p.setShader(new RadialGradient(0,dp(34),dp(175),new int[]{0xbfffffff,0x66e8f3ff,0x22c7d8ff,0x00ffffff},null,Shader.TileMode.CLAMP));
        canvas.drawCircle(0,dp(32),dp(175),p);p.setShader(null);
        // Soft continuous beam bloom: avoid hard-edged rays/striping over the lens.
        p.setShader(new RadialGradient(0,dp(36),dp(158),new int[]{0x99ffffff,0x44e9f4ff,0x18cbdcff,0x00ffffff},null,Shader.TileMode.CLAMP));
        canvas.drawOval(-dp(125),dp(-8),dp(125),dp(150),p);p.setShader(null);
      }
      // Main flashlight barrel: layered black titanium with polished bevels.
      RectF barrel=new RectF(-dp(76),dp(76),dp(76),dp(294));
      p.setShader(new LinearGradient(-dp(76),0,dp(76),0,new int[]{0xff080a10,0xff343946,0xff11141d,0xff05070c},new float[]{0f,.24f,.7f,1f},Shader.TileMode.CLAMP));
      canvas.drawRoundRect(barrel,dp(34),dp(34),p);p.setShader(null);
      fill(canvas,0xff080a10);canvas.drawRoundRect(-dp(82),dp(66),dp(82),dp(145),dp(22),dp(22),p);
      p.setShader(new LinearGradient(-dp(82),dp(65),dp(82),dp(65),new int[]{0xff070910,0xff697080,0xff171b25,0xff05070b},null,Shader.TileMode.CLAMP));
      canvas.drawRoundRect(-dp(80),dp(62),dp(80),dp(139),dp(22),dp(22),p);p.setShader(null);
      // Head ridges and gold accent ring.
      fill(canvas,0xff05070c);canvas.drawRoundRect(-dp(83),dp(103),dp(83),dp(116),dp(6),dp(6),p);
      fill(canvas,GOLD);canvas.drawRoundRect(-dp(81),dp(116),dp(81),dp(120),dp(2),dp(2),p);
      fill(canvas,0xff05070c);canvas.drawRoundRect(-dp(79),dp(126),dp(79),dp(137),dp(5),dp(5),p);
      fill(canvas,0xff333946);canvas.drawRoundRect(-dp(79),dp(139),dp(79),dp(143),dp(2),dp(2),p);
      // Reflective lens bezel and emitter.
      p.setShader(new LinearGradient(-dp(76),0,dp(76),0,new int[]{0xff4c5360,0xffe6eaf1,0xff646b78,0xff171b24},null,Shader.TileMode.CLAMP));
      canvas.drawRoundRect(-dp(73),dp(56),dp(73),dp(83),dp(15),dp(15),p);p.setShader(null);
      p.setShader(new RadialGradient(0,dp(70),dp(65),new int[]{torch?Color.WHITE:0xff9ca5b4,torch?0xffd8edff:0xff4b5362,0xff111722},null,Shader.TileMode.CLAMP));
      canvas.drawOval(-dp(59),dp(61),dp(59),dp(82),p);p.setShader(null);
      if(torch){p.setShader(new RadialGradient(0,dp(67),dp(73),new int[]{0xccffffff,0x55d9edff,0x00ffffff},null,Shader.TileMode.CLAMP));canvas.drawCircle(0,dp(67),dp(73),p);p.setShader(null);}
      // Tactical grip below the switch, with metallic end rings.
      p.setShader(new LinearGradient(-dp(65),0,dp(65),0,new int[]{0xff080a10,0xff353a46,0xff11141c,0xff05070b},null,Shader.TileMode.CLAMP));
      canvas.drawRoundRect(-dp(62),dp(238),dp(62),dp(300),dp(17),dp(17),p);p.setShader(null);
      fill(canvas,0xff8e6510);canvas.drawRoundRect(-dp(63),dp(240),dp(63),dp(245),dp(2),dp(2),p);
      fill(canvas,0xffd7a91c);canvas.drawRoundRect(-dp(63),dp(294),dp(63),dp(299),dp(2),dp(2),p);
      p.setColor(0xff646a76);p.setStrokeWidth(dp(1));p.setStyle(Paint.Style.STROKE);
      for(int i=-5;i<=5;i++){canvas.drawLine(dp(i*10-20),dp(251),dp(i*10+4),dp(286),p);canvas.drawLine(dp(i*10+4),dp(251),dp(i*10+28),dp(286),p);}
      p.setStyle(Paint.Style.FILL);
      // Oversized circular power switch, concentric gold lens rings.
      float cy=dp(190);
      p.setShader(new RadialGradient(0,cy,dp(111),new int[]{0xff525968,0xff242832,0xff090b12},null,Shader.TileMode.CLAMP));canvas.drawCircle(0,cy,dp(105),p);p.setShader(null);
      fill(canvas,0xff080a10);canvas.drawCircle(0,cy,dp(94),p);
      p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(8));p.setColor(GOLD);p.setShadowLayer(dp(torch?24:13),0,0,GOLD);canvas.drawCircle(0,cy,dp(85),p);p.clearShadowLayer();
      p.setStrokeWidth(dp(2));p.setColor(0xfffff0a0);canvas.drawCircle(0,cy,dp(76),p);p.setStyle(Paint.Style.FILL);
      p.setShader(new RadialGradient(0,cy,dp(77),new int[]{0xff252a34,0xff080a10},null,Shader.TileMode.CLAMP));canvas.drawCircle(0,cy,dp(74),p);p.setShader(null);
      // Power symbol.
      p.setColor(GOLD);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(10));p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
      canvas.drawArc(new RectF(-dp(28),cy-dp(30),dp(28),cy+dp(30)),135,270,false,p);canvas.drawLine(0,cy-dp(50),0,cy-dp(10),p);
      p.setStyle(Paint.Style.FILL);p.setStrokeCap(Paint.Cap.BUTT);
      p.setColor(Color.WHITE);p.setTextSize(dp(16));p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));p.setTextAlign(Paint.Align.CENTER);
      canvas.drawText(torch?"ON":"OFF",0,cy+dp(69),p);
      canvas.restore();
    }
  }}