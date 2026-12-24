package com.example.persianclock

import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat

/**
 * Foreground Service فقط برای نگه‌داشتن اعلان دائمی تاریخ (و آیکون Status Bar).
 * تا وقتی روشن است، رویداد TIME_TICK هم ویجت‌ها را دقیقاً سر هر دقیقه به‌روز می‌کند.
 */
class DateService : Service() {
    companion object {
        @Volatile
        var running = false
    }

    private var lastKey = ""

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            // با صفحه خاموش لازم نیست هر دقیقه ویجت رندر شود؛ با SCREEN_ON به‌روز می‌شود
            if (intent.action == Intent.ACTION_TIME_TICK &&
                !context.getSystemService(PowerManager::class.java).isInteractive
            ) return
            WidgetUpdater.updateAll(context)
            val key = NotificationController.dateKey()
            if (intent.action != Intent.ACTION_TIME_TICK || key != lastKey) {
                lastKey = key
                refreshNotification()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        running = true
        NotificationController.ensureChannel(this)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastKey = NotificationController.dateKey()
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, NotificationController.NOTIF_ID, NotificationController.build(this), type)
        return START_STICKY
    }

    private fun refreshNotification() {
        getSystemService(NotificationManager::class.java)
            .notify(NotificationController.NOTIF_ID, NotificationController.build(this))
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        NotificationController.scheduleRestart(this)
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        running = false
        try {
            unregisterReceiver(receiver)
        } catch (e: Exception) {
        }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
