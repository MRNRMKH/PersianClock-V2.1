package com.example.persianclock

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateListOf
import androidx.core.app.NotificationCompat
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId

object Kind {
    const val EVENT = 0
    const val MARKER = 1
    const val ACTIVITY = 2
    fun label(k: Int) = when (k) {
        EVENT -> "رویداد"
        MARKER -> "نشان"
        else -> "فعالیت"
    }
}

object Status {
    const val PENDING = 0
    const val DONE = 1
    const val NOT_DONE = 2
    fun label(s: Int) = when (s) {
        DONE -> "انجام شد"
        NOT_DONE -> "انجام نشد"
        else -> "در انتظار"
    }
    fun color(s: Int): Int = when (s) {
        DONE -> 0xFF43A047.toInt()
        NOT_DONE -> 0xFFE53935.toInt()
        else -> 0xFFFFA000.toInt()
    }
    fun next(s: Int) = (s + 1) % 3
}

object CalendarPalette {
    val colors = listOf(
        0xFFE53935, 0xFF1E88E5, 0xFF43A047, 0xFFFDD835,
        0xFF8E24AA, 0xFFFB8C00, 0xFF00ACC1, 0xFFD81B60
    ).map { it.toInt() }
    val colorNames = listOf("قرمز", "آبی", "سبز", "زرد", "بنفش", "نارنجی", "فیروزه‌ای", "صورتی")
    val icons = listOf("⭐", "❤️", "🚩", "🔔", "📌", "🎯", "📚", "🏋️", "✈️", "🎂", "💼", "☕")
    fun defaultColor(kind: Int) = when (kind) {
        Kind.MARKER -> colors[0]
        Kind.ACTIVITY -> colors[2]
        else -> colors[1]
    }
    fun defaultIcon(kind: Int) = when (kind) {
        Kind.MARKER -> "⭐"
        Kind.ACTIVITY -> "🎯"
        else -> "📌"
    }
}

/** رویداد، نشان یا فعالیت؛ هر سه یک مدل مشترک دارند و با Kind از هم جدا می‌شوند. */
data class Entry(
    val id: Long = 0L,
    val kind: Int = Kind.EVENT,
    val epochDay: Long,
    val title: String,
    val desc: String = "",
    val color: Int,
    val icon: String,
    val status: Int = Status.PENDING,
    val remind: Int = -1   // دقیقه از ابتدای روز؛ -1 یعنی بدون یادآور
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("kind", kind).put("day", epochDay)
        .put("title", title).put("desc", desc).put("color", color)
        .put("icon", icon).put("status", status).put("remind", remind)

    companion object {
        fun fromJson(o: JSONObject) = Entry(
            id = o.getLong("id"), kind = o.getInt("kind"), epochDay = o.getLong("day"),
            title = o.getString("title"), desc = o.optString("desc", ""),
            color = o.getInt("color"), icon = o.optString("icon", ""),
            status = o.optInt("status", 0), remind = o.optInt("remind", -1)
        )
    }
}

/** ذخیره‌سازی دائمی و آفلاین (JSON در SharedPreferences). */
object CalendarRepo {
    val entries = mutableStateListOf<Entry>()
    private var prefs: SharedPreferences? = null
    private var loaded = false
    private var lastId = 0L

    @Synchronized
    fun init(ctx: Context) {
        if (loaded) return
        prefs = ctx.applicationContext.getSharedPreferences("calendar_data", Context.MODE_PRIVATE)
        try {
            val arr = JSONArray(prefs?.getString("entries", "[]") ?: "[]")
            for (i in 0 until arr.length()) {
                try {
                    val e = Entry.fromJson(arr.getJSONObject(i))
                    entries.add(e)
                    if (e.id > lastId) lastId = e.id
                } catch (ex: Exception) {
                    // ورودی خراب نادیده گرفته می‌شود
                }
            }
        } catch (ex: Exception) {
        }
        loaded = true
    }

    private fun nextId(): Long {
        val n = maxOf(System.currentTimeMillis(), lastId + 1)
        lastId = n
        return n
    }

    private fun save() {
        val arr = JSONArray()
        entries.forEach { arr.put(it.toJson()) }
        prefs?.edit()?.putString("entries", arr.toString())?.apply()
    }

    fun get(id: Long): Entry? = entries.firstOrNull { it.id == id }

    fun upsert(ctx: Context, e: Entry): Entry {
        val ent = if (e.id == 0L) e.copy(id = nextId()) else e
        val i = entries.indexOfFirst { it.id == ent.id }
        if (i >= 0) entries[i] = ent else entries.add(ent)
        save()
        ReminderScheduler.schedule(ctx, ent)
        return ent
    }

    fun delete(ctx: Context, id: Long) {
        entries.removeAll { it.id == id }
        save()
        ReminderScheduler.cancel(ctx, id)
    }
}

object ReminderScheduler {
    private fun pi(ctx: Context, id: Long): PendingIntent = PendingIntent.getBroadcast(
        ctx, id.hashCode(),
        Intent(ctx, ReminderReceiver::class.java).putExtra("id", id),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    fun cancel(ctx: Context, id: Long) {
        val app = ctx.applicationContext
        app.getSystemService(AlarmManager::class.java).cancel(pi(app, id))
    }

    fun schedule(ctx: Context, e: Entry) {
        val app = ctx.applicationContext
        val am = app.getSystemService(AlarmManager::class.java)
        val p = pi(app, e.id)
        am.cancel(p)
        if (e.kind != Kind.EVENT || e.remind < 0) return
        val at = LocalDate.ofEpochDay(e.epochDay).atStartOfDay(ZoneId.systemDefault())
            .plusMinutes(e.remind.toLong()).toInstant().toEpochMilli()
        if (at <= System.currentTimeMillis()) return
        try {
            if (WidgetUpdater.canScheduleExact(app)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p)
        } catch (ex: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p)
        }
    }

    fun rescheduleAll(ctx: Context) {
        CalendarRepo.init(ctx)
        CalendarRepo.entries.toList().forEach { schedule(ctx, it) }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra("id", 0L)
        CalendarRepo.init(context)
        val e = CalendarRepo.get(id) ?: return
        if (!NotificationController.hasPermission(context)) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel("reminders", "یادآورها", NotificationManager.IMPORTANCE_HIGH)
        )
        val n = NotificationCompat.Builder(context, "reminders")
            .setSmallIcon(R.drawable.ic_stat_calendar)
            .setContentTitle("${e.icon} ${e.title}")
            .setContentText(e.desc.ifBlank { "یادآور رویداد" })
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(NotificationController.openAppIntent(context))
            .build()
        nm.notify(id.hashCode(), n)
    }
}
