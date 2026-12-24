package com.example.persianclock

import java.time.ZonedDateTime

object PersianFormat {
    const val FMT_SHORT = 0     // ۲۶ آذر
    const val FMT_MEDIUM = 1    // ۲۶ آذر ۱۴۰۵
    const val FMT_FULL = 2      // پنجشنبه ۲۶ آذر ۱۴۰۵
    const val FMT_NUMERIC = 3   // ۱۴۰۵/۰۹/۲۶

    private val gregorianMonths = arrayOf(
        "ژانویه", "فوریه", "مارس", "آوریل", "مه", "ژوئن",
        "ژوئیه", "اوت", "سپتامبر", "اکتبر", "نوامبر", "دسامبر"
    )

    fun digits(s: String): String {
        val sb = StringBuilder(s.length)
        for (ch in s) sb.append(if (ch in '0'..'9') '۰' + (ch - '0') else ch)
        return sb.toString()
    }

    private fun pad2(n: Int) = if (n < 10) "0$n" else "$n"

    fun time(now: ZonedDateTime, use24h: Boolean): String {
        val h = now.hour
        val m = now.minute
        return if (use24h) {
            digits("${pad2(h)}:${pad2(m)}")
        } else {
            val h12 = if (h % 12 == 0) 12 else h % 12
            digits("$h12:${pad2(m)}") + if (h < 12) " ق.ظ" else " ب.ظ"
        }
    }

    fun monthName(jd: JalaliDate) = JalaliCalendar.monthNames[jd.month - 1]

    fun date(jd: JalaliDate, weekday: String, fmt: Int): String {
        val day = digits(jd.day.toString())
        val year = digits(jd.year.toString())
        val short = "$day ${monthName(jd)}"
        return when (fmt) {
            FMT_SHORT -> short
            FMT_MEDIUM -> "$short $year"
            FMT_FULL -> "$weekday $short $year"
            else -> digits("${jd.year}/${pad2(jd.month)}/${pad2(jd.day)}")
        }
    }

    fun gregorian(now: ZonedDateTime): String =
        digits("${now.dayOfMonth}") + " " + gregorianMonths[now.monthValue - 1] + " " + digits("${now.year}")
}
