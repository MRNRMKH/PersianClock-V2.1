package com.example.persianclock

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle

open class ClockWidgetBase : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.updateAll(context)
        WidgetUpdater.scheduleNext(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle
    ) {
        WidgetUpdater.updateAll(context)
    }

    override fun onEnabled(context: Context) {
        WidgetUpdater.scheduleNext(context)
    }

    override fun onDisabled(context: Context) {
        WidgetUpdater.scheduleNext(context) // اگر دیگر ویجتی نیست آلارم لغو می‌شود
    }
}

class ClockWidgetSmall : ClockWidgetBase()
class ClockWidgetMedium : ClockWidgetBase()
class ClockWidgetLarge : ClockWidgetBase()
