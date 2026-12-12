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
    private val audio by lazy { getSystemService(AUDIO_SERVICE) as AudioManager }
    private val purple = Color.rgb(174, 132, 255)

    override fun onCreate() {
        super.onCreate()
        createChannel()
        val notification = if (Build.VERSION.SDK_INT >= 26)
            Notification.Builder(this, "mvolume_service").setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
                .setContentTitle("M Volume").setContentText("التحكم العائم يعمل").build()
        else Notification.Builder(this).setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .setContentTitle("M Volume").setContentText("التحكم العائم يعمل").build()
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

    private fun params(width: Int, height: Int): WindowManager.LayoutParams =
        WindowManager.LayoutParams(width, height,
            if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.END; x = 18; y = 220 }

    private fun showBubble() {
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return }
        val b = TextView(this).apply {
            text = "M"; textSize = 17f; typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GradientDrawable().apply { setColor(Color.rgb(104,71,166)); shape = GradientDrawable.OVAL; setStroke(2, purple) }
            setOnClickListener { togglePanel() }
        }
        bubble = b
        windowManager?.addView(b, params(58, 58))
    }

    private fun togglePanel() {
        if (panel != null) {
            try { windowManager?.removeView(panel) } catch (_: Exception) {}
            panel = null; return
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(22, 18, 22, 18)
            background = GradientDrawable().apply { setColor(Color.rgb(25,23,38)); cornerRadius = 28f; setStroke(2, purple) }
        }
        box.addView(TextView(this).apply { text = "M VOLUME"; textSize = 15f; setTextColor(purple); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER })
        addSlider(box, "الوسائط", AudioManager.STREAM_MUSIC)
        addSlider(box, "الرنين", AudioManager.STREAM_RING)
        addSlider(box, "الإشعارات", AudioManager.STREAM_NOTIFICATION)
        val close = Button(this).apply { text = "إغلاق"; isAllCaps = false; setOnClickListener { togglePanel() } }
        box.addView(close)
        panel = box
        val p = params(300, WindowManager.LayoutParams.WRAP_CONTENT).apply {
            x = 18; y = 290
            flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        }
        windowManager?.addView(box, p)
    }

    private fun addSlider(box: LinearLayout, label: String, stream: Int) {
        box.addView(TextView(this).apply { text = label; setTextColor(Color.WHITE); textSize = 13f })
        box.addView(SeekBar(this).apply {
            max = audio.getStreamMaxVolume(stream).coerceAtLeast(1)
            progress = audio.getStreamVolume(stream)
            progressTintList = android.content.res.ColorStateList.valueOf(purple)
            thumbTintList = android.content.res.ColorStateList.valueOf(purple)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, value: Int, user: Boolean) { if (user) audio.setStreamVolume(stream, value, 0) }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        })
    }

    override fun onDestroy() {
        try { panel?.let { windowManager?.removeView(it) } } catch (_: Exception) {}
        try { bubble?.let { windowManager?.removeView(it) } } catch (_: Exception) {}
        panel = null; bubble = null
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}
