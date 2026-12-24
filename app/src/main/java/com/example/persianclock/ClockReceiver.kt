package com.example.persianclock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** آلارم دقیقه‌ای + رویدادهای سیستم + نگهبان اعلان (اگر سرویس کشته شد دوباره بالا می‌آورد). */
class ClockReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            NotificationController.ACTION_RESTART -> NotificationController.sync(context)

            NotificationController.ACTION_REPOST -> {
                NotificationController.repost(context)
                return
            }

            WidgetUpdater.ACTION_TICK ->
                if (SettingsStore(context).load().notification && !DateService.running) {
                    NotificationController.sync(context)
                }
        }
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED ->
                ReminderScheduler.rescheduleAll(context)
        }
        WidgetUpdater.updateAll(context)
        WidgetUpdater.scheduleNext(context)
    }
}
