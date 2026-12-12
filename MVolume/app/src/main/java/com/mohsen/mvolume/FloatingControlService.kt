package com.mohsen.mvolume

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.*
import android.widget.*

class FloatingControlService : Service() {
    private var windowManager: WindowManager? = null
    private var bubble: View? = null
    private var panel: View? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private val audio by lazy { getSystemService(AUDIO_SERVICE) as AudioManager }
    private val purple = Color.rgb(174, 132, 255)
    private val bg = Color.rgb(18, 18, 29)
    private val cardBg = Color.rgb(31, 29, 45)
    private val muted = Color.rgb(185, 181, 199)

    override fun onCreate() {
        super.onCreate()
        createChannel()
        val notification = if (Build.VERSION.SDK_INT >= 26)
            Notification.Builder(this, "mvolume_service")
                .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
                .setContentTitle("M Volume")
                .setContentText("أدوات التحكم العائمة مفعّلة")
                .setOngoing(true)
                .build()
        else Notification.Builder(this)
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .setContentTitle("M Volume")
            .setContentText("أدوات التحكم العائمة مفعّلة")
            .build()
        startForeground(31, notification)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        showBubble()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel("mvolume_service", "M Volume", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Int, stroke: Int = Color.TRANSPARENT): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (stroke != Color.TRANSPARENT) setStroke(dp(1), stroke)
        }

    private fun baseParams(width: Int, height: Int): WindowManager.LayoutParams =
        WindowManager.LayoutParams(
            width, height,
            if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER_VERTICAL or Gravity.END
            x = dp(18)
            y = 0
        }

    private fun showBubble() {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        val b = TextView(this).apply {
            text = "M"
            textSize = 19f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.rgb(91, 64, 139))
                setStroke(dp(2), purple)
            }
            elevation = dp(8).toFloat()
        }
        val params = baseParams(dp(54), dp(54))
        bubbleParams = params
        b.setOnTouchListener(object : View.OnTouchListener {
            private var downX = 0f
            private var downY = 0f
            private var startX = 0
            private var startY = 0
            private var moved = false
            override fun onTouch(view: View, event: MotionEvent): Boolean {
                val lp = bubbleParams ?: return false
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = event.rawX
                        downY = event.rawY
                        startX = lp.x
                        startY = lp.y
                        moved = false
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - downX).toInt()
                        val dy = (event.rawY - downY).toInt()
                        if (kotlin.math.abs(dx) > dp(5) || kotlin.math.abs(dy) > dp(5)) moved = true
                        if (moved) {
                            lp.x = (startX - dx).coerceAtLeast(0)
                            lp.y = startY + dy
                            try { windowManager?.updateViewLayout(view, lp) } catch (_: Exception) {}
                        }
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!moved) togglePanel()
                        return true
                    }
                }
                return true
            }
        })
        bubble = b
        try { windowManager?.addView(b, params) } catch (_: Exception) { stopSelf() }
    }

    private fun togglePanel() {
        if (panel != null) {
            removePanel()
            return
        }

        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(14))
            background = rounded(bg, 24, Color.rgb(91, 75, 119))
            elevation = dp(16).toFloat()
        }

        outer.addView(TextView(this).apply {
            text = "M VOLUME"
            textSize = 13f
            letterSpacing = 0.18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(purple)
            gravity = Gravity.CENTER
        })
        outer.addView(TextView(this).apply {
            text = "مركز التحكم"
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(3))
        })
        outer.addView(TextView(this).apply {
            text = "تحكّم سريع ومتوافق مع إعدادات جهازك"
            textSize = 11f
            setTextColor(muted)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(12))
        })

        val scroll = ScrollView(this).apply { isFillViewport = false }
        val controls = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        addSection(controls, "مستويات الصوت")
        addSlider(controls, "الوسائط", AudioManager.STREAM_MUSIC)
        addSlider(controls, "نغمة الرنين", AudioManager.STREAM_RING)
        addSlider(controls, "صوت المكالمة", AudioManager.STREAM_VOICE_CALL)
        addSlider(controls, "الإشعارات", AudioManager.STREAM_NOTIFICATION)

        addSection(controls, "الشاشة")
        addBrightnessSlider(controls)

        addSection(controls, "اختصارات النظام")
        addAction(controls, "بدء مكالمة مع شخص", "فتح تطبيق الاتصال") { openDialer() }
        addAction(controls, "نغمة الرنين", "اختيار النغمة من إعدادات الجهاز") { openSoundSettings() }

        scroll.addView(controls)
        outer.addView(scroll, LinearLayout.LayoutParams(-1, dp(390)))

        val close = TextView(this).apply {
            text = "إغلاق اللوحة"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = rounded(Color.rgb(111, 66, 112), 14)
            setPadding(0, dp(12), 0, dp(12))
            setOnClickListener { removePanel() }
        }
        val closeParams = LinearLayout.LayoutParams(-1, -2)
        closeParams.topMargin = dp(12)
        outer.addView(close, closeParams)

        panel = outer
        val p = baseParams(dp(304), WindowManager.LayoutParams.WRAP_CONTENT).apply {
            x = dp(82)
            flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        }
        try {
            windowManager?.addView(outer, p)
        } catch (_: Exception) {
            panel = null
        }
    }

    private fun addSection(parent: LinearLayout, title: String) {
        val label = TextView(this).apply {
            text = title
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(purple)
            gravity = Gravity.RIGHT
            setPadding(0, dp(10), 0, dp(4))
        }
        parent.addView(label)
    }

    private fun addSlider(parent: LinearLayout, label: String, stream: Int) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(cardBg, 13)
            setPadding(dp(12), dp(7), dp(12), dp(5))
        }
        row.addView(TextView(this).apply {
            text = label
            textSize = 12f
            setTextColor(Color.WHITE)
            gravity = Gravity.RIGHT
        })
        val max = audio.getStreamMaxVolume(stream).coerceAtLeast(1)
        row.addView(SeekBar(this).apply {
            this.max = max
            progress = audio.getStreamVolume(stream).coerceIn(0, max)
            progressTintList = android.content.res.ColorStateList.valueOf(purple)
            thumbTintList = android.content.res.ColorStateList.valueOf(purple)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seek: SeekBar?, value: Int, fromUser: Boolean) {
                    if (fromUser) {
                        try { audio.setStreamVolume(stream, value, 0) } catch (_: SecurityException) {}
                    }
                }
                override fun onStartTrackingTouch(seek: SeekBar?) {}
                override fun onStopTrackingTouch(seek: SeekBar?) {}
            })
        })
        parent.addView(row, itemMargins())
    }

    private fun addBrightnessSlider(parent: LinearLayout) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(cardBg, 13)
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        row.addView(TextView(this).apply {
            text = "سطوع الشاشة"
            textSize = 12f
            setTextColor(Color.WHITE)
            gravity = Gravity.RIGHT
        })
        val current = try {
            Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS) * 100 / 255
        } catch (_: Exception) { 50 }
        row.addView(SeekBar(this).apply {
            max = 100
            progress = current.coerceIn(0, 100)
            progressTintList = android.content.res.ColorStateList.valueOf(purple)
            thumbTintList = android.content.res.ColorStateList.valueOf(purple)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seek: SeekBar?, value: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    if (Settings.System.canWrite(this@FloatingControlService)) {
                        try {
                            Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, value * 255 / 100)
                        } catch (_: Exception) {}
                    } else {
                        Toast.makeText(this@FloatingControlService, "اسمح للتطبيق بتعديل إعدادات النظام أولاً", Toast.LENGTH_SHORT).show()
                        openBrightnessPermission()
                    }
                }
                override fun onStartTrackingTouch(seek: SeekBar?) {}
                override fun onStopTrackingTouch(seek: SeekBar?) {}
            })
        })
        parent.addView(row, itemMargins())
    }

    private fun addAction(parent: LinearLayout, title: String, subtitle: String, action: () -> Unit) {
        val item = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(cardBg, 13)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }
        item.addView(TextView(this).apply {
            text = title
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.RIGHT
        })
        item.addView(TextView(this).apply {
            text = subtitle
            textSize = 10f
            setTextColor(muted)
            gravity = Gravity.RIGHT
            setPadding(0, dp(2), 0, 0)
        })
        parent.addView(item, itemMargins())
    }

    private fun itemMargins(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(7) }

    private fun openDialer() {
        try {
            startActivity(Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            Toast.makeText(this, "تعذّر فتح تطبيق الاتصال", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openSoundSettings() {
        try {
            startActivity(Intent(Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private fun openBrightnessPermission() {
        try {
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, android.net.Uri.parse("package:$packageName"))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "افتح إعدادات التطبيق واسمح بتعديل إعدادات النظام", Toast.LENGTH_LONG).show()
        }
    }

    private fun removePanel() {
        try { panel?.let { windowManager?.removeView(it) } } catch (_: Exception) {}
        panel = null
    }

    override fun onDestroy() {
        removePanel()
        try { bubble?.let { windowManager?.removeView(it) } } catch (_: Exception) {}
        bubble = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
