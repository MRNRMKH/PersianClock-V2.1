package com.example.persianclock

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import java.time.ZonedDateTime

/**
 * ویجت، پیش‌نمایش و آیکون Status Bar همه با همین رندرر تصویر می‌سازند،
 * تا فونت و ارقام فارسی همه‌جا یکسان و دقیق باشد.
 */
object WidgetRenderer {
    private class Line(val text: String, val frac: Float, val bold: Boolean = false, val alpha: Float = 1f)

    fun isDark(ctx: Context): Boolean =
        (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    fun render(ctx: Context, s: ClockSettings, wPx: Int, hPx: Int, now: ZonedDateTime, dark: Boolean): Bitmap {
        val w = wPx.coerceAtLeast(2)
        val h = hPx.coerceAtLeast(2)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgBase: Int
        val fg: Int
        if (s.autoColors) {
            bgBase = if (dark) 0xFF2B2930.toInt() else 0xFFF3EDF7.toInt()
            fg = if (dark) 0xFFE6E0E9.toInt() else 0xFF1D1B20.toInt()
        } else {
            bgBase = s.bgColor
            fg = s.textColor
        }
        val bg = (bgBase and 0x00FFFFFF) or (s.bgAlpha.coerceIn(0, 255) shl 24)

        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = bg
        val radius = minOf(w, h) * 0.22f
        canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), radius, radius, p)

        // ---- متن‌ها ----
        val date = now.toLocalDate()
        val jd = JalaliCalendar.fromLocalDate(date)
        val weekday = JalaliCalendar.weekdayName(date)
        val time = PersianFormat.time(now, s.use24h)
        val full = s.dateFormat == PersianFormat.FMT_FULL
        val plain = PersianFormat.date(jd, weekday, if (full) PersianFormat.FMT_MEDIUM else s.dateFormat)
        val combined = if (full) PersianFormat.date(jd, weekday, PersianFormat.FMT_FULL) else "$weekday، $plain"
        val flat = w.toFloat() / h > 2.6f

        val lines: List<Line> = when (s.template) {
            1 -> listOf(Line(time, 0.5f), Line(combined, 0.15f, alpha = 0.75f))
            2 -> {
                val dayStr = PersianFormat.digits(jd.day.toString())
                val monthStr = PersianFormat.monthName(jd)
                val yearStr = PersianFormat.digits(jd.year.toString())
                if (flat) listOf(Line("$dayStr $monthStr", 0.42f, true), Line("$weekday · $time", 0.2f, alpha = 0.8f))
                else listOf(
                    Line(dayStr, 0.44f, true),
                    Line("$monthStr $yearStr", 0.14f),
                    Line("$weekday · $time", 0.12f, alpha = 0.8f)
                )
            }
            else -> if (flat) listOf(Line(time, 0.46f, true), Line(combined, 0.2f, alpha = 0.85f))
            else listOf(Line(time, 0.38f, true), Line(weekday, 0.13f, alpha = 0.85f), Line(plain, 0.13f))
        }

        val tp = Paint(Paint.ANTI_ALIAS_FLAG)
        tp.typeface = Fonts.typeface(ctx, s.font)
        tp.textAlign = Paint.Align.CENTER

        val maxW = w * 0.88f
        val sizes = lines.map { l ->
            tp.isFakeBoldText = l.bold
            tp.textSize = l.frac * h
            val tw = tp.measureText(l.text)
            if (tw > maxW) tp.textSize * maxW / tw else tp.textSize
        }.toMutableList()
        var total = sizes.sumOf { (it * 1.2f).toDouble() }.toFloat()
        val limit = h * 0.86f
        if (total > limit) {
            val k = limit / total
            for (i in sizes.indices) sizes[i] = sizes[i] * k
            total = limit
        }

        var y = (h - total) / 2f
        for ((i, l) in lines.withIndex()) {
            tp.isFakeBoldText = l.bold
            tp.textSize = sizes[i]
            tp.color = (fg and 0x00FFFFFF) or ((255 * l.alpha).toInt() shl 24)
            val box = sizes[i] * 1.2f
            val fm = tp.fontMetrics
            val baseline = y + (box - (fm.descent - fm.ascent)) / 2f - fm.ascent
            canvas.drawText(l.text, w / 2f, baseline, tp)
            y += box
        }
        return bmp
    }

    /** آیکون کوچک نوار وضعیت: عدد روز شمسی (فقط کانال آلفا مهم است). */
    fun renderDayIcon(text: String): Bitmap {
        val size = 96
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.WHITE
        p.textAlign = Paint.Align.CENTER
        p.typeface = Typeface.DEFAULT_BOLD
        p.textSize = 76f
        val tw = p.measureText(text)
        if (tw > size * 0.95f) p.textSize = p.textSize * size * 0.95f / tw
        val fm = p.fontMetrics
        c.drawText(text, size / 2f, size / 2f - (fm.ascent + fm.descent) / 2f, p)
        return bmp
    }
}
