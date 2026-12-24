package com.mohsen.flashlightpro

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.*
import android.graphics.Color
import android.graphics.Typeface

class MainActivity : Activity() {
    private lateinit var cm: CameraManager
    private var flashId: String? = null
    private var on = false
    private var pattern = false
    private val handler = Handler(Looper.getMainLooper())
    private var patternTask: Runnable? = null
    private var timerTask: Runnable? = null
    private lateinit var status: TextView
    private lateinit var power: Button
    private lateinit var brightnessText: TextView
    private val gold = Color.rgb(245,196,81)
    private val bg = Color.rgb(15,18,28)
    private val panel = Color.rgb(31,37,51)
    private val muted = Color.rgb(170,177,193)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cm = getSystemService(CAMERA_SERVICE) as CameraManager
        flashId = cm.cameraIdList.firstOrNull { id ->
            cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
        buildUi()
        if (flashId == null) {
            status.text = "الفلاش غير متاح على هذا الجهاز"
            power.isEnabled = false
        }
    }

    private fun buildUi() {
        val scroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(22,34,22,26)
            setBackgroundColor(bg)
        }
        scroll.addView(root)
        setContentView(scroll)

        root.addView(TextView(this).apply {
            text = "FLASHLIGHT PRO"
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }, full())
        root.addView(TextView(this).apply {
            text = "مصباحك الذكي في أي وقت"
            textSize = 14f
            setTextColor(muted)
            gravity = Gravity.CENTER
            setPadding(0,8,0,24)
        }, full())
        status = TextView(this).apply {
            text = "المصباح مطفأ"
            textSize = 18f
            setTextColor(gold)
            gravity = Gravity.CENTER
            setPadding(0,12,0,18)
        }
        root.addView(status, full())
        power = Button(this).apply {
            text = "⏻\nتشغيل المصباح"
            textSize = 21f
            isAllCaps = false
            setTextColor(Color.BLACK)
            setBackgroundColor(gold)
            setOnClickListener { toggle() }
        }
        root.addView(power, LinearLayout.LayoutParams(230,145).apply {
            gravity = Gravity.CENTER
            bottomMargin = 18
        })

        section(root,"السطوع")
        brightnessText = TextView(this).apply {
            text = "السطوع الافتراضي للجهاز"
            setTextColor(muted)
            gravity = Gravity.CENTER
        }
        root.addView(brightnessText, full())
        root.addView(SeekBar(this).apply {
            max = 5
            progress = 5
            isEnabled = Build.VERSION.SDK_INT >= 33
            setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, value: Int, fromUser: Boolean) {
                    brightnessText.text = if (Build.VERSION.SDK_INT >= 33)
                        "مستوى السطوع: ${value.coerceAtLeast(1)} من 5"
                    else "السطوع غير مدعوم في إصدار أندرويد هذا"
                    if (fromUser && on && Build.VERSION.SDK_INT >= 33) setStrength(value.coerceAtLeast(1))
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }, full())

        section(root,"أوضاع الإضاءة")
        action(root,"وميض سريع","تشغيل / إيقاف") { togglePattern(300L) }
        action(root,"وميض بطيء","تشغيل / إيقاف") { togglePattern(850L) }
        action(root,"إشارة SOS","نمط الطوارئ الضوئي") { startSos() }

        section(root,"مؤقت الإطفاء")
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER }
        listOf(1,5,10,30).forEach { m ->
            row.addView(Button(this).apply {
                text = "${m} د"
                isAllCaps = false
                setTextColor(Color.WHITE)
                setBackgroundColor(panel)
                setOnClickListener { setTimer(m) }
            }, LinearLayout.LayoutParams(0,54,1f).apply { setMargins(3,4,3,4) })
        }
        root.addView(row, full())
        action(root,"إلغاء المؤقت","إيقاف العد التنازلي") {
            timerTask?.let { handler.removeCallbacks(it) }
            timerTask = null
            Toast.makeText(this,"تم إلغاء المؤقت",Toast.LENGTH_SHORT).show()
        }
        root.addView(TextView(this).apply {
            text = "يعمل دون إنترنت • قد تختلف الإضاءة حسب دعم الجهاز"
            textSize = 12f
            setTextColor(muted)
            gravity = Gravity.CENTER
            setPadding(0,22,0,0)
        }, full())
    }

    private fun full() = LinearLayout.LayoutParams(-1,-2)
    private fun section(root: LinearLayout, label: String) {
        root.addView(TextView(this).apply {
            text = label
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(gold)
            setPadding(0,20,0,8)
        }, full())
    }
    private fun action(root: LinearLayout, label: String, sub: String, click: () -> Unit) {
        root.addView(Button(this).apply {
            text = "$label\n$sub"
            textSize = 15f
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundColor(panel)
            setOnClickListener { click() }
        }, LinearLayout.LayoutParams(-1,66).apply { setMargins(0,5,0,5) })
    }

    private fun toggle() {
        if (on || pattern) {
            stopPattern()
            setFlash(false)
        } else if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.CAMERA), 40)
        } else setFlash(true)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, results)
        if (requestCode == 40 && results.isNotEmpty() && results[0] == PackageManager.PERMISSION_GRANTED) setFlash(true)
        else if (requestCode == 40) Toast.makeText(this,"يلزم السماح بإذن الكاميرا لتشغيل الفلاش",Toast.LENGTH_LONG).show()
    }

    private fun setFlash(enabled: Boolean) {
        val id = flashId ?: return
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) return
        try {
            cm.setTorchMode(id,enabled)
            on = enabled
            status.text = if (enabled) "المصباح يعمل" else "المصباح مطفأ"
            power.text = if (enabled) "⏻\nإطفاء المصباح" else "⏻\nتشغيل المصباح"
        } catch (_: Exception) {
            on = false
            status.text = "تعذّر تشغيل الفلاش"
            Toast.makeText(this,"قد تكون الكاميرا مستخدمة من تطبيق آخر",Toast.LENGTH_LONG).show()
        }
    }

    private fun setStrength(level: Int) {
        if (Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) return
        try { flashId?.let { cm.turnOnTorchWithStrengthLevel(it,level) } }
        catch (_: Exception) { brightnessText.text = "السطوع غير مدعوم على هذا الجهاز" }
    }

    private fun stopPattern() {
        pattern = false
        patternTask?.let { handler.removeCallbacks(it) }
        patternTask = null
    }

    private fun togglePattern(interval: Long) {
        if (pattern) {
            stopPattern()
            setFlash(false)
            return
        }
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.CAMERA),40)
            Toast.makeText(this,"اسمح بإذن الكاميرا ثم أعد اختيار الوميض",Toast.LENGTH_SHORT).show()
            return
        }
        stopPattern()
        pattern = true
        var lit = false
        val task = object: Runnable {
            override fun run() {
                if (!pattern) return
                lit = !lit
                setFlash(lit)
                handler.postDelayed(this,interval)
            }
        }
        patternTask = task
        handler.post(task)
    }

    private fun startSos() {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.CAMERA),40)
            Toast.makeText(this,"اسمح بإذن الكاميرا ثم أعد اختيار SOS",Toast.LENGTH_SHORT).show()
            return
        }
        stopPattern()
        pattern = true
        val durations = listOf(180L,180L,180L,180L,180L,180L,550L,180L,550L,180L,550L,180L,
            180L,180L,180L,180L,180L,180L,550L)
        var i = 0
        var lit = false
        val task = object: Runnable {
            override fun run() {
                if (!pattern) return
                lit = !lit
                setFlash(lit)
                val delay = durations[i % durations.size]
                i++
                handler.postDelayed(this,delay)
            }
        }
        patternTask = task
        handler.post(task)
        Toast.makeText(this,"تم تشغيل SOS — اضغط زر الوميض لإيقافه",Toast.LENGTH_LONG).show()
    }

    private fun setTimer(minutes: Int) {
        timerTask?.let { handler.removeCallbacks(it) }
        val task = Runnable {
            stopPattern()
            setFlash(false)
            Toast.makeText(this,"تم إطفاء المصباح تلقائياً",Toast.LENGTH_SHORT).show()
            timerTask = null
        }
        timerTask = task
        handler.postDelayed(task,minutes * 60_000L)
        Toast.makeText(this,"سيتم الإطفاء بعد $minutes دقائق",Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        stopPattern()
        timerTask?.let { handler.removeCallbacks(it) }
        setFlash(false)
        super.onDestroy()
    }
}
