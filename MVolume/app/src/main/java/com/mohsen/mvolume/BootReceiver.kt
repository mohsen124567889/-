package com.mohsen.mvolume

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val enabled = context.getSharedPreferences("mvolume", Context.MODE_PRIVATE)
            .getBoolean("floating_enabled", false)
        if (enabled && Settings.canDrawOverlays(context)) {
            val service = Intent(context, FloatingControlService::class.java)
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(service) else context.startService(service)
        }
    }
}
