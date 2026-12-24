package com.mohsen.flashlightpro
import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
 private lateinit var cm: CameraManager
 private var camId:String?=null
 private var on=false
 private var flashing=false
 private val handler=Handler(Looper.getMainLooper())
 private var flashTask:Runnable?=null
 private var timerTask:Runnable?=null
 private lateinit var status:TextView
 private lateinit var lamp:LampView
 private lateinit var brightText:TextView
 private val gold=Color.rgb(255,197,35)
 private val muted=Color.rgb(174,179,197)
 private val bg=Color.rgb(4,7,16)
 private val panel=Color.rgb(20,23,36)
 private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()

 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  window.statusBarColor=bg; window.navigationBarColor=bg
  cm=getSystemService(CAMERA_SERVICE) as CameraManager
  camId=cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE)==true }
  buildUI()
  if(camId==null){status.text="الفلاش غير متاح على هذا الجهاز";lamp.isEnabled=false}
 }
 private fun panelBg(radius:Int=22)=GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,intArrayOf(Color.rgb(31,34,49),panel)).apply{
  cornerRadius=dp(radius).toFloat();setStroke(dp(1),Color.rgb(43,47,64))
 }
 private fun buildUI(){
  val outer=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(bg)}
  val scroll=ScrollView(this)
  val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER_HORIZONTAL;setPadding(dp(18),dp(12),dp(18),dp(18))}
  scroll.addView(root);outer.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
  outer.addView(navBar(),LinearLayout.LayoutParams(-1,dp(78)));setContentView(outer)

  val header=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
  header.addView(iconButton("⚙",gold){Toast.makeText(this,"الإعدادات",Toast.LENGTH_SHORT).show()},LinearLayout.LayoutParams(dp(48),dp(48)))
  val brand=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER}
  brand.addView(TextView(this).apply{text="FLASHLIGHT PRO";textSize=23f;typeface=Typeface.create("sans-serif",Typeface.BOLD_ITALIC);gravity=Gravity.CENTER;setTextColor(Color.WHITE)})
  brand.addView(TextView(this).apply{text="—  Y O U R   P O C K E T   L I G H T  —";textSize=9f;gravity=Gravity.CENTER;setTextColor(muted);letterSpacing=.08f})
  header.addView(brand,LinearLayout.LayoutParams(0,-2,1f))
  header.addView(iconButton("文",Color.WHITE){Toast.makeText(this,"العربية",Toast.LENGTH_SHORT).show()},LinearLayout.LayoutParams(dp(48),dp(48)))
  root.addView(header,LinearLayout.LayoutParams(-1,dp(58)))

  lamp=LampView();lamp.setOnClickListener{toggle()}
  root.addView(lamp,LinearLayout.LayoutParams(-1,dp(345)))
  status=TextView(this).apply{text="المصباح مطفأ";textSize=24f;typeface=Typeface.DEFAULT_BOLD;gravity=Gravity.CENTER;setTextColor(gold)}
  root.addView(status,LinearLayout.LayoutParams(-1,dp(36)))
  root.addView(TextView(this).apply{text="اضغط لتشغيل أو إطفاء المصباح";textSize=16f;gravity=Gravity.CENTER;setTextColor(muted)},LinearLayout.LayoutParams(-1,dp(30)))

  val r1=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
  r1.addView(tile("🚨","SOS",Color.rgb(255,83,65)){sos()},tileParams())
  r1.addView(tile("ϟ","وميض سريع",gold){blink(220L)},tileParams())
  r1.addView(tile("〽","وميض بطيء",gold){blink(800L)},tileParams())
  root.addView(r1,LinearLayout.LayoutParams(-1,dp(92)).apply{topMargin=dp(12)})

  val r2=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
  r2.addView(tile("◴","مؤقت الإطفاء",gold){chooseTimer()},tileParams())
  val b=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER;background=panelBg();setPadding(dp(7),dp(5),dp(7),dp(4))}
  b.addView(TextView(this).apply{text="☼";textSize=28f;gravity=Gravity.CENTER;setTextColor(gold)})
  val seek=SeekBar(this).apply{max=4;progress=4;isEnabled=Build.VERSION.SDK_INT>=33
   if(Build.VERSION.SDK_INT>=21){progressTintList=android.content.res.ColorStateList.valueOf(gold);thumbTintList=android.content.res.ColorStateList.valueOf(Color.WHITE)}
   setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
    override fun onProgressChanged(s:SeekBar?,v:Int,user:Boolean){if(user&&on&&Build.VERSION.SDK_INT>=33)strength(v+1)}
    override fun onStartTrackingTouch(s:SeekBar?){}
    override fun onStopTrackingTouch(s:SeekBar?){}
   })
  }
  b.addView(seek,LinearLayout.LayoutParams(-1,dp(22)))
  brightText=TextView(this).apply{text="السطوع";textSize=13f;gravity=Gravity.CENTER;setTextColor(Color.WHITE)}
  b.addView(brightText)
  r2.addView(b,tileParams())
  r2.addView(tile("▤","وضع الطوارئ",gold){sos()},tileParams())
  root.addView(r2,LinearLayout.LayoutParams(-1,dp(92)).apply{topMargin=dp(10)})

  val info=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER;background=panelBg(28);setPadding(dp(8),0,dp(8),0)}
  val battery=(getSystemService(BATTERY_SERVICE) as android.os.BatteryManager).getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0,100)
  info.addView(TextView(this).apply{text="▣  البطارية: "+battery+"%";textSize=14f;gravity=Gravity.CENTER;setTextColor(Color.WHITE)},LinearLayout.LayoutParams(0,dp(52),1f))
  info.addView(View(this).apply{setBackgroundColor(Color.rgb(86,89,108))},LinearLayout.LayoutParams(dp(1),dp(28)))
  info.addView(TextView(this).apply{text="●  جاهز للاستخدام";textSize=14f;gravity=Gravity.CENTER;setTextColor(Color.WHITE)},LinearLayout.LayoutParams(0,dp(52),1f))
  root.addView(info,LinearLayout.LayoutParams(-1,dp(54)).apply{topMargin=dp(16)})
 }
 private fun tileParams()=LinearLayout.LayoutParams(0,-1,1f).apply{setMargins(dp(3),0,dp(3),0)}
 private fun tile(symbol:String,label:String,color:Int,action:()->Unit)=LinearLayout(this).apply{
  orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER;background=panelBg();isClickable=true;isFocusable=true;setOnClickListener{action()}
  addView(TextView(this@MainActivity).apply{text=symbol;textSize=30f;gravity=Gravity.CENTER;setTextColor(color);typeface=Typeface.DEFAULT_BOLD})
  addView(TextView(this@MainActivity).apply{text=label;textSize=13f;gravity=Gravity.CENTER;setTextColor(Color.WHITE);typeface=Typeface.DEFAULT_BOLD})
 }
 private fun iconButton(symbol:String,color:Int,action:()->Unit)=TextView(this).apply{text=symbol;textSize=25f;gravity=Gravity.CENTER;setTextColor(color);background=panelBg(18);setOnClickListener{action()}}
 private fun navBar()=LinearLayout(this).apply{
  orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER;background=panelBg(32);setPadding(dp(4),dp(4),dp(4),dp(4))
  listOf("⌂" to "الرئيسية","▦" to "المزيد","ⓘ" to "حول التطبيق","♧" to "الدعم").forEachIndexed{i,item->
   addView(LinearLayout(this@MainActivity).apply{orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER
    addView(TextView(this@MainActivity).apply{text=item.first;textSize=26f;gravity=Gravity.CENTER;setTextColor(if(i==0)gold else muted)})
    addView(TextView(this@MainActivity).apply{text=item.second;textSize=11f;gravity=Gravity.CENTER;setTextColor(if(i==0)gold else muted)})
    setOnClickListener{if(i!=0)Toast.makeText(this@MainActivity,item.second,Toast.LENGTH_SHORT).show()}
   },LinearLayout.LayoutParams(0,-1,1f))
  }
 }
 private fun toggle(){
  if(on||flashing){stopBlink();torch(false)}else requestTorch{torch(true)}
 }
 private fun requestTorch(action:()->Unit){
  if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)requestPermissions(arrayOf(Manifest.permission.CAMERA),71) else action()
 }
 override fun onRequestPermissionsResult(code:Int,permissions:Array<out String>,results:IntArray){
  super.onRequestPermissionsResult(code,permissions,results)
  if(code==71&&results.isNotEmpty()&&results[0]==PackageManager.PERMISSION_GRANTED)torch(true)
  else if(code==71)Toast.makeText(this,"يلزم السماح بإذن الكاميرا لتشغيل الفلاش",Toast.LENGTH_LONG).show()
 }
 private fun torch(enabled:Boolean){
  val id=camId?:return
  if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)return
  try{cm.setTorchMode(id,enabled);on=enabled;status.text=if(enabled)"المصباح يعمل" else "المصباح مطفأ";lamp.invalidate()}
  catch(e:Exception){on=false;status.text="تعذّر تشغيل الفلاش";Toast.makeText(this,"قد تكون الكاميرا مستخدمة من تطبيق آخر",Toast.LENGTH_LONG).show()}
 }
 private fun strength(v:Int){if(Build.VERSION.SDK_INT>=33)try{camId?.let{cm.turnOnTorchWithStrengthLevel(it,v.coerceIn(1,5))}}catch(e:Exception){brightText.text="السطوع غير مدعوم"}}
 private fun stopBlink(){flashing=false;flashTask?.let{handler.removeCallbacks(it)};flashTask=null}
 private fun blink(interval:Long){
  if(flashing){stopBlink();torch(false);return}
  requestTorch{flashing=true;var lit=false
   val job=object:Runnable{override fun run(){if(!flashing)return;lit=!lit;torch(lit);handler.postDelayed(this,interval)}}
   flashTask=job;handler.post(job)
  }
 }
 private fun sos(){
  requestTorch{stopBlink();flashing=true
   val seq=listOf(160L,160L,160L,160L,160L,160L,500L,160L,500L,160L,500L,160L,160L,160L,160L,160L,160L,160L,500L)
   var i=0;var lit=false
   val job=object:Runnable{override fun run(){if(!flashing)return;lit=!lit;torch(lit);handler.postDelayed(this,seq[i++%seq.size])}}
   flashTask=job;handler.post(job)
  }
 }
 private fun chooseTimer(){
  android.app.AlertDialog.Builder(this).setTitle("مؤقت الإطفاء").setItems(arrayOf("1 دقيقة","5 دقائق","10 دقائق","30 دقيقة")){_,i->setTimer(listOf(1,5,10,30)[i])}.setNegativeButton("إلغاء",null).show()
 }
 private fun setTimer(minutes:Int){
  timerTask?.let{handler.removeCallbacks(it)}
  val job=Runnable{stopBlink();torch(false);Toast.makeText(this,"تم إطفاء المصباح تلقائياً",Toast.LENGTH_SHORT).show();timerTask=null}
  timerTask=job;handler.postDelayed(job,minutes*60000L);Toast.makeText(this,"سيتم الإطفاء بعد $minutes دقائق",Toast.LENGTH_SHORT).show()
 }
 override fun onDestroy(){stopBlink();timerTask?.let{handler.removeCallbacks(it)};if(on)torch(false);super.onDestroy()}

 private inner class LampView:View(this@MainActivity){
  private val p=Paint(Paint.ANTI_ALIAS_FLAG)
  override fun onDraw(c:Canvas){
   super.onDraw(c);val w=width.toFloat();val h=height.toFloat();val x=w/2f;val top=h*.34f;val y=h*.70f
   p.shader=RadialGradient(x,h*.38f,w*.55f,intArrayOf(Color.argb(100,175,190,255),Color.argb(18,100,120,200),Color.TRANSPARENT),null,Shader.TileMode.CLAMP);c.drawRect(0f,0f,w,h,p);p.shader=null
   val beam=Path().apply{moveTo(x-w*.17f,top+dp(45));lineTo(w*.01f,h);lineTo(w*.99f,h);lineTo(x+w*.17f,top+dp(45));close()}
   p.shader=LinearGradient(x,top,x,h,intArrayOf(Color.argb(55,255,194,52),Color.argb(2,255,194,52)),null,Shader.TileMode.CLAMP);c.drawPath(beam,p);p.shader=null
   val body=RectF(x-w*.20f,top,x+w*.20f,y)
   p.shader=LinearGradient(body.left,top,body.right,y,intArrayOf(Color.rgb(7,9,16),Color.rgb(50,52,62),Color.rgb(5,7,13)),null,Shader.TileMode.CLAMP);c.drawRoundRect(body,dp(25).toFloat(),dp(25).toFloat(),p);p.shader=null
   p.color=gold;p.style=Paint.Style.STROKE;p.strokeWidth=dp(4).toFloat();c.drawLine(body.left+dp(4),top+dp(52),body.right-dp(4),top+dp(52),p)
   p.style=Paint.Style.FILL
   val lens=RectF(x-w*.19f,top-dp(8),x+w*.19f,top+dp(25));p.shader=LinearGradient(x,lens.top,x,lens.bottom,Color.WHITE,Color.rgb(60,75,110),Shader.TileMode.CLAMP);c.drawRoundRect(lens,dp(16).toFloat(),dp(16).toFloat(),p);p.shader=null
   p.color=Color.rgb(24,26,38);c.drawCircle(x,y,w*.245f,p)
   p.style=Paint.Style.STROKE;p.strokeWidth=dp(7).toFloat();p.color=gold;p.setShadowLayer(dp(18).toFloat(),0f,0f,gold);c.drawCircle(x,y,w*.205f,p);p.clearShadowLayer()
   p.color=Color.rgb(255,220,100);p.strokeWidth=dp(4).toFloat();c.drawCircle(x,y,w*.185f,p)
   p.color=Color.rgb(255,225,130);p.strokeWidth=dp(10).toFloat();p.strokeCap=Paint.Cap.ROUND
   val r=w*.065f;c.drawArc(RectF(x-r,y-r,x+r,y+r),135f,270f,false,p);c.drawLine(x,y-r-dp(10),x,y+dp(1),p)
   p.style=Paint.Style.FILL;p.strokeCap=Paint.Cap.BUTT
  }
 }
}