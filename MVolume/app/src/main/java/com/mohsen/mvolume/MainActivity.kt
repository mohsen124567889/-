package com.mohsen.mvolume

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.*
import android.graphics.drawable.GradientDrawable

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("mvolume", Context.MODE_PRIVATE) }
    private val purple = Color.rgb(174, 132, 255)
    private val audio by lazy { getSystemService(AUDIO_SERVICE) as AudioManager }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(13, 13, 23)
        window.navigationBarColor = Color.rgb(13, 13, 23)
        window.decorView.systemUiVisibility = 0
        render()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun panel(): GradientDrawable = GradientDrawable().apply {
        setColor(Color.rgb(29, 27, 43)); cornerRadius = dp(20).toFloat()
        setStroke(dp(1), Color.rgb(63, 56, 84))
    }
    private fun text(value: String, size: Float, color: Int = Color.WHITE, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.RIGHT
        }

    private fun render() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(24))
            setBackgroundColor(Color.rgb(13, 13, 23))
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(text("M VOLUME", 13f, purple, true))
        content.addView(text("تحكّم بصوت جهازك بطريقتك", 25f, Color.WHITE, true).apply {
            setPadding(0, dp(8), 0, dp(5))
        })
        content.addView(text("لوحة تحكم ذكية للصوت والسطوع", 14f, Color.LTGRAY).apply {
            setPadding(0, 0, 0, dp(20))
        })

        val permissionCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = panel()
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        permissionCard.addView(text("الصلاحيات المطلوبة", 17f, Color.WHITE, true))
        permissionCard.addView(text("اسمح بالظهور فوق التطبيقات لتفعيل زر التحكم العائم.", 13f, Color.LTGRAY).apply {
            setPadding(0, dp(8), 0, dp(12))
        })
        val overlayBtn = button("منح صلاحية الظهور فوق التطبيقات")
        overlayBtn.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            } else Toast.makeText(this, "الصلاحية مفعّلة", Toast.LENGTH_SHORT).show()
        }
        permissionCard.addView(overlayBtn)
        content.addView(permissionCard, marginBottom(18))

        val volumeCard = card("مستويات الصوت")
        addVolumeSlider(volumeCard, "صوت الوسائط", AudioManager.STREAM_MUSIC)
        addVolumeSlider(volumeCard, "نغمة الرنين", AudioManager.STREAM_RING)
        addVolumeSlider(volumeCard, "صوت المكالمة", AudioManager.STREAM_VOICE_CALL)
        addVolumeSlider(volumeCard, "الإشعارات", AudioManager.STREAM_NOTIFICATION)
        addVolumeSlider(volumeCard, "المنبّه", AudioManager.STREAM_ALARM)
        val ringtoneButton = button("اختيار نغمة الرنين من إعدادات الجهاز")
        ringtoneButton.setOnClickListener { startActivity(Intent(Settings.ACTION_SOUND_SETTINGS)) }
        volumeCard.addView(ringtoneButton)
        content.addView(volumeCard, marginBottom(18))

        val brightCard = card("سطوع الشاشة")
        val brightness = SeekBar(this).apply {
            max = 100
            progress = try { Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS) * 100 / 255 } catch (_: Exception) { 50 }
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, value: Int, user: Boolean) {
                    if (user && Settings.System.canWrite(this@MainActivity)) {
                        Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, value * 255 / 100)
                    }
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        brightCard.addView(brightness)
        val brightPermission = button("السماح بتعديل إعدادات النظام")
        brightPermission.setOnClickListener {
            if (!Settings.System.canWrite(this)) startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:$packageName")))
        }
        brightCard.addView(brightPermission)
        content.addView(brightCard, marginBottom(18))

        val serviceCard = card("الزر العائم")
        serviceCard.addView(text("يظهر زر بنفسجي صغير فوق التطبيقات لفتح أدوات الصوت بسرعة.", 13f, Color.LTGRAY).apply {
            setPadding(0, dp(4), 0, dp(12))
        })
        val enabled = Switch(this).apply {
            text = "تشغيل التحكم العائم"
            setTextColor(Color.WHITE)
            isChecked = prefs.getBoolean("floating_enabled", false)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean("floating_enabled", checked).apply()
                if (checked) {
                    if (!Settings.canDrawOverlays(this@MainActivity)) {
                        isChecked = false
                        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                    } else {\n                        val serviceIntent = Intent(this@MainActivity, FloatingControlService::class.java)\n                        if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(serviceIntent) else startService(serviceIntent)\n                    }
                } else stopService(Intent(this@MainActivity, FloatingControlService::class.java))
            }
        }
        serviceCard.addView(enabled)
        content.addView(serviceCard, marginBottom(18))

        content.addView(text("ملاحظة توافق", 16f, purple, true))
        content.addView(text("يتطلب الزر العائم إذن الظهور فوق التطبيقات. تعديل السطوع يحتاج إذن إعدادات النظام. قد تمنع بعض إصدارات Android التحكم المباشر بصوت تطبيق آخر.", 12f, Color.LTGRAY).apply {
            setPadding(0, dp(8), 0, dp(12))
        })
        scroll.addView(content)
        root.addView(scroll)
        setContentView(root)
    }

    private fun card(title: String): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = panel()
        setPadding(dp(16), dp(14), dp(16), dp(14))
        addView(text(title, 17f, Color.WHITE, true))
    }

    private fun addVolumeSlider(card: LinearLayout, label: String, stream: Int) {
        card.addView(text(label, 13f, Color.LTGRAY).apply { setPadding(0, dp(10), 0, 0) })
        val seek = SeekBar(this).apply {
            max = audio.getStreamMaxVolume(stream).coerceAtLeast(1)
            progress = audio.getStreamVolume(stream)
            progressTintList = android.content.res.ColorStateList.valueOf(purple)
            thumbTintList = android.content.res.ColorStateList.valueOf(purple)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, value: Int, user: Boolean) {
                    if (user) audio.setStreamVolume(stream, value, 0)
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        card.addView(seek)
    }

    private fun button(label: String): Button = Button(this).apply {
        text = label; isAllCaps = false; setTextColor(Color.WHITE)
        background = GradientDrawable().apply { setColor(Color.rgb(104, 71, 166)); cornerRadius = dp(14).toFloat() }
    }
    private fun marginBottom(bottom: Int) = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(bottom) }
}
