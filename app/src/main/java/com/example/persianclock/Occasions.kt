package com.example.persianclock

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

data class Occasion(val title: String, val holiday: Boolean)
data class HijriInfo(val year: Int, val month: Int, val day: Int, val length: Int)

/**
 * مناسبت‌ها و تعطیلات رسمی ایران.
 * - مناسبت‌های شمسی ثابت‌اند و دقیق هستند.
 * - مناسبت‌های قمری از تقویم ام‌القری محاسبه می‌شوند و ممکن است با اعلام رسمی ایران
 *   ۱ تا ۲ روز اختلاف داشته باشند؛ با «hijriOffset» در برنامه تنظیم می‌شود.
 * برای به‌روزرسانی سالانه کافی است جدول‌های زیر را ویرایش کنید.
 */
object Occasions {
    private val hijriMonthNames = arrayOf(
        "محرم", "صفر", "ربیع‌الاول", "ربیع‌الثانی", "جمادی‌الاول", "جمادی‌الثانی",
        "رجب", "شعبان", "رمضان", "شوال", "ذی‌القعده", "ذی‌الحجه"
    )
    private val gregorianMonths = arrayOf(
        "ژانویه", "فوریه", "مارس", "آوریل", "مه", "ژوئن",
        "ژوئیه", "اوت", "سپتامبر", "اکتبر", "نوامبر", "دسامبر"
    )

    // کلید = ماه*100 + روز (شمسی)
    private val solar: Map<Int, Occasion> = mapOf(
        101 to Occasion("عید نوروز", true),
        102 to Occasion("عید نوروز", true),
        103 to Occasion("عید نوروز", true),
        104 to Occasion("عید نوروز", true),
        112 to Occasion("روز جمهوری اسلامی ایران", true),
        113 to Occasion("روز طبیعت (سیزده‌بدر)", true),
        201 to Occasion("روز بزرگداشت سعدی", false),
        225 to Occasion("روز بزرگداشت فردوسی", false),
        314 to Occasion("رحلت امام خمینی (ره)", true),
        315 to Occasion("قیام ۱۵ خرداد", true),
        601 to Occasion("روز بزرگداشت ابوعلی سینا و روز پزشک", false),
        627 to Occasion("روز شعر و ادب فارسی (بزرگداشت شهریار)", false),
        720 to Occasion("روز بزرگداشت حافظ", false),
        813 to Occasion("روز دانش‌آموز", false),
        916 to Occasion("روز دانشجو", false),
        930 to Occasion("شب یلدا", false),
        1112 to Occasion("بازگشت امام خمینی (ره) به ایران", false),
        1122 to Occasion("پیروزی انقلاب اسلامی", true),
        1205 to Occasion("روز اسفندگان (سپندارمذگان)", false),
        1229 to Occasion("ملی شدن صنعت نفت ایران", true)
    )

    // کلید = ماه*100 + روز (قمری)
    private val lunar: Map<Int, Occasion> = mapOf(
        101 to Occasion("آغاز سال قمری (غرّه محرم)", false),
        109 to Occasion("تاسوعای حسینی", true),
        110 to Occasion("عاشورای حسینی", true),
        220 to Occasion("اربعین حسینی", true),
        228 to Occasion("رحلت پیامبر اکرم (ص) و شهادت امام حسن مجتبی (ع)", true),
        308 to Occasion("شهادت امام حسن عسکری (ع)", false),
        317 to Occasion("میلاد پیامبر اکرم (ص) و امام جعفر صادق (ع)", true),
        603 to Occasion("شهادت حضرت فاطمه زهرا (س)", true),
        713 to Occasion("ولادت امام علی (ع) و روز پدر", true),
        727 to Occasion("مبعث پیامبر اکرم (ص)", true),
        803 to Occasion("ولادت امام حسین (ع) و روز پاسداران", false),
        804 to Occasion("ولادت حضرت عباس (ع) و روز جانباز", false),
        815 to Occasion("ولادت حضرت قائم (عج) - نیمه شعبان", true),
        919 to Occasion("ضربت خوردن امام علی (ع)", false),
        921 to Occasion("شهادت امام علی (ع)", true),
        1001 to Occasion("عید سعید فطر", true),
        1002 to Occasion("تعطیل به مناسبت عید فطر", true),
        1025 to Occasion("شهادت امام جعفر صادق (ع)", true),
        1111 to Occasion("ولادت امام رضا (ع)", false),
        1210 to Occasion("عید سعید قربان", true),
        1218 to Occasion("عید سعید غدیر خم", true)
    )

    fun hijri(d: LocalDate, offset: Int): HijriInfo? = try {
        val h = HijrahDate.from(d.plusDays(offset.toLong()))
        HijriInfo(
            h.get(ChronoField.YEAR), h.get(ChronoField.MONTH_OF_YEAR),
            h.get(ChronoField.DAY_OF_MONTH), h.lengthOfMonth()
        )
    } catch (e: Exception) {
        null
    }

    fun forDate(d: LocalDate, offset: Int): List<Occasion> {
        val out = ArrayList<Occasion>()
        val jd = JalaliCalendar.fromLocalDate(d)
        solar[jd.month * 100 + jd.day]?.let { out.add(it) }
        val h = hijri(d, offset)
        if (h != null) {
            lunar[h.month * 100 + h.day]?.let { out.add(it) }
            if (h.month == 2 && h.day == h.length) out.add(Occasion("شهادت امام رضا (ع)", true))
        }
        return out
    }

    fun isHoliday(d: LocalDate, offset: Int): Boolean =
        d.dayOfWeek == java.time.DayOfWeek.FRIDAY || forDate(d, offset).any { it.holiday }

    fun hijriText(d: LocalDate, offset: Int): String {
        val h = hijri(d, offset) ?: return "—"
        return PersianFormat.digits(h.day.toString()) + " " + hijriMonthNames[h.month - 1] + " " +
            PersianFormat.digits(h.year.toString())
    }

    fun gregorianText(d: LocalDate): String =
        PersianFormat.digits(d.dayOfMonth.toString()) + " " + gregorianMonths[d.monthValue - 1] + " " +
            PersianFormat.digits(d.year.toString())

    fun fullJalaliText(d: LocalDate): String =
        PersianFormat.date(JalaliCalendar.fromLocalDate(d), JalaliCalendar.weekdayName(d), PersianFormat.FMT_FULL)

    fun timeText(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        return PersianFormat.digits((if (h < 10) "0$h" else "$h") + ":" + (if (m < 10) "0$m" else "$m"))
    }
}
