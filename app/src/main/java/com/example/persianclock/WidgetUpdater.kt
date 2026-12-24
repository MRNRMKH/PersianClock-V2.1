package com.example.persianclock

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.widget.RemoteViews
import java.time.ZonedDateTime

object WidgetUpdater {
    const val ACTION_TICK = "com.example.persianclock.TICK"
    private const val MAX_PIXELS = 700_000

    private val providers = listOf(
        ClockWidgetSmall::class.java,
        ClockWidgetMedium::class.java,
        ClockWidgetLarge::class.java
    )

    fun hasWidgets(ctx: Context): Boolean {
        val mgr = AppWidgetManager.getInstance(ctx)
        return providers.any { mgr.getAppWidgetIds(ComponentName(ctx, it)).isNotEmpty() }
    }

    fun updateAll(ctx: Context) {
        val app = ctx.applicationContext
        val mgr = AppWidgetManager.getInstance(app)
        val s = SettingsStore(app).load()
        val now = ZonedDateTime.now()
        val dark = WidgetRenderer.isDark(app)
        for (p in providers) {
            for (id in mgr.getAppWidgetIds(ComponentName(app, p))) {
                try {
                    updateOne(app, mgr, id, s, now, dark)
                } catch (e: Exception) {
                    // یک ویجت خراب نباید بقیه را از کار بیندازد
                }
            }
        }
    }

    private fun updateOne(
        ctx: Context, mgr: AppWidgetManager, id: Int,
        s: ClockSettings, now: ZonedDateTime, dark: Boolean
    ) {
        val o = mgr.getAppWidgetOptions(id)
        val portrait = ctx.resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE
        var wDp = if (portrait) o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
        else o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH)
        var hDp = if (portrait) o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
        else o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
        if (wDp <= 0) wDp = 250
        if (hDp <= 0) hDp = 110

        val density = ctx.resources.displayMetrics.density
        var w = (wDp * density).toInt()
        var h = (hDp * density).toInt()
        if (w * h > MAX_PIXELS) {
            val k = Math.sqrt(MAX_PIXELS.toDouble() / (w.toDouble() * h)).toFloat()
            w = (w * k).toInt()
            h = (h * k).toInt()
        }

        val bmp = WidgetRenderer.render(ctx, s, w, h, now, dark)
        val rv = RemoteViews(ctx.packageName, R.layout.widget_clock)
        rv.setImageViewBitmap(R.id.widget_image, bmp)
        val jd = JalaliCalendar.fromLocalDate(now.toLocalDate())
        rv.setContentDescription(
            R.id.widget_image,
            PersianFormat.time(now, s.use24h) + "، " +
                PersianFormat.date(jd, JalaliCalendar.weekdayName(now.toLocalDate()), PersianFormat.FMT_FULL)
        )
        rv.setOnClickPendingIntent(R.id.widget_root, NotificationController.openAppIntent(ctx))
        mgr.updateAppWidget(id, rv)
    }

    fun canScheduleExact(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < 31) return true
        return ctx.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    }

    /** آلارم دقیقه‌ی بعد؛ اگر ویجتی نیست، لغو می‌شود. نوع RTC (بدون بیدار کردن دستگاه) برای صرفه‌جویی باتری. */
    fun scheduleNext(ctx: Context) {
        val app = ctx.applicationContext
        val am = app.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(
            app, 0,
            Intent(app, ClockReceiver::class.java).setAction(ACTION_TICK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (!hasWidgets(app) && !SettingsStore(app).load().notification) {
            am.cancel(pi)
            return
        }
        val next = (System.currentTimeMillis() / 60_000L + 1) * 60_000L
        try {
            if (canScheduleExact(app)) am.setExactAndAllowWhileIdle(AlarmManager.RTC, next, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC, next, pi)
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC, next, pi)
        }
    }
}
