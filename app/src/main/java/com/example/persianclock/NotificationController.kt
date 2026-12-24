package com.example.persianclock

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import java.time.ZonedDateTime

object NotificationController {
    const val CHANNEL_ID = "persian_date"
    const val NOTIF_ID = 1001
    const val ACTION_RESTART = "com.example.persianclock.RESTART_SERVICE"
    const val ACTION_REPOST = "com.example.persianclock.REPOST"

    fun openAppIntent(ctx: Context): PendingIntent = PendingIntent.getActivity(
        ctx, 1, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    fun hasPermission(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val ch = NotificationChannel(CHANNEL_ID, "تاریخ شمسی", NotificationManager.IMPORTANCE_LOW).apply {
            description = "اعلان دائمی نمایش تاریخ شمسی"
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }
        nm.createNotificationChannel(ch)
    }

    fun dateKey(): String {
        val jd = JalaliCalendar.fromLocalDate(ZonedDateTime.now().toLocalDate())
        return "${jd.year}-${jd.month}-${jd.day}"
    }

    fun build(ctx: Context): Notification {
        val s = SettingsStore(ctx).load()
        val now = ZonedDateTime.now()
        val ld = now.toLocalDate()
        val jd = JalaliCalendar.fromLocalDate(ld)
        val icon = if (s.statusIcon) {
            IconCompat.createWithBitmap(WidgetRenderer.renderDayIcon(PersianFormat.digits(jd.day.toString())))
        } else {
            IconCompat.createWithResource(ctx, R.drawable.ic_stat_calendar)
        }
        return NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(icon)
            .setContentTitle(PersianFormat.date(jd, JalaliCalendar.weekdayName(ld), PersianFormat.FMT_FULL))
            .setContentText(PersianFormat.gregorian(now))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppIntent(ctx))
            .setDeleteIntent(
                PendingIntent.getBroadcast(
                    ctx, 2, Intent(ctx, ClockReceiver::class.java).setAction(ACTION_REPOST),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    /** سرویس را مطابق تنظیمات روشن/خاموش می‌کند. فقط از Activity یا رویداد بوت صدا زده شود. */
    fun sync(ctx: Context) {
        val app = ctx.applicationContext
        val s = SettingsStore(app).load()
        val intent = Intent(app, DateService::class.java)
        if (s.notification && hasPermission(app)) {
            try {
                ContextCompat.startForegroundService(app, intent)
            } catch (e: Exception) {
                Log.w("PersianClock", "شروع سرویس ممکن نشد", e)
            }
        } else {
            app.stopService(intent)
        }
        WidgetUpdater.scheduleNext(app)
    }

    /** اگر کاربر اعلان را کشید و پاک کرد (اندروید ۱۴+)، دوباره نمایش داده می‌شود. */
    fun repost(ctx: Context) {
        if (!SettingsStore(ctx).load().notification || !hasPermission(ctx)) return
        ensureChannel(ctx)
        ctx.getSystemService(NotificationManager::class.java).notify(NOTIF_ID, build(ctx))
    }

    /** وقتی اپ از لیست اخیر بسته شد، چند ثانیه بعد سرویس دوباره بالا می‌آید. */
    fun scheduleRestart(ctx: Context) {
        val app = ctx.applicationContext
        if (!SettingsStore(app).load().notification) return
        val am = app.getSystemService(android.app.AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(
            app, 3, Intent(app, ClockReceiver::class.java).setAction(ACTION_RESTART),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val at = System.currentTimeMillis() + 2000
        try {
            if (WidgetUpdater.canScheduleExact(app)) am.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, at, pi)
            else am.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, at, pi)
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, at, pi)
        }
    }
}
