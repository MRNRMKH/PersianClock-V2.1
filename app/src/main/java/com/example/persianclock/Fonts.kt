package com.example.persianclock

import android.content.Context
import android.graphics.Typeface

/**
 * برای استفاده از Vazirmatn فایل Vazirmatn.ttf را در app/src/main/assets/fonts/ قرار دهید.
 * اگر فایل نباشد، به‌طور خودکار فونت سیستم استفاده می‌شود.
 */
object Fonts {
    private val cache = HashMap<String, Typeface>()

    fun hasVazir(ctx: Context): Boolean = try {
        ctx.applicationContext.assets.list("fonts")?.any { it.equals("Vazirmatn.ttf", ignoreCase = true) } == true
    } catch (e: Exception) {
        false
    }

    fun options(ctx: Context): List<Pair<String, String>> = buildList {
        if (hasVazir(ctx)) add("vazir" to "وزیرمتن")
        add("sans" to "پیش‌فرض")
        add("light" to "سبک")
        add("condensed" to "فشرده")
        add("serif" to "سریف")
        add("mono" to "مونو")
    }

    fun effectiveKey(ctx: Context, key: String): String =
        if (options(ctx).any { it.first == key }) key else "sans"

    fun typeface(ctx: Context, key: String): Typeface = synchronized(cache) {
        cache.getOrPut(key) {
            when (key) {
                "vazir" -> try {
                    Typeface.createFromAsset(ctx.applicationContext.assets, "fonts/Vazirmatn.ttf")
                } catch (e: Exception) {
                    Typeface.DEFAULT
                }
                "light" -> Typeface.create("sans-serif-light", Typeface.NORMAL)
                "condensed" -> Typeface.create("sans-serif-condensed", Typeface.NORMAL)
                "serif" -> Typeface.SERIF
                "mono" -> Typeface.MONOSPACE
                else -> Typeface.DEFAULT
            }
        }
    }
}
