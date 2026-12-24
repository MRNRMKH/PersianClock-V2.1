package com.example.persianclock

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb

/**
 * تنظیمات ظاهر (تم، رنگ‌های سفارشی و کارت تاریخ).
 * مقدار 0 برای رنگ‌ها یعنی «پیش‌فرض تم».
 */
data class ThemeConfig(
    val themeId: Int = 0,
    val cPrimary: Int = 0, val cBg: Int = 0, val cCard: Int = 0, val cText: Int = 0,
    val cNav: Int = 0, val cIcon: Int = 0, val cIndicator: Int = 0,
    val glassBlur: Boolean = true,
    // کارت تاریخ صفحه خانه
    val heroStyle: Int = 0,        // 0 گرادیانی، 1 ساده، 2 شیشه‌ای
    val heroSource: Int = 0,       // 0 هماهنگ با تم، 1 گرادیان آماده، 2 اختصاصی
    val heroPreset: Int = 0,
    val heroCount: Int = 3,        // تعداد رنگ گرادیان اختصاصی (۲ یا ۳)
    val heroC1: Int = 0xFF3B2F8F.toInt(),
    val heroC2: Int = 0xFF1F6FB8.toInt(),
    val heroC3: Int = 0xFF16A9B8.toInt(),
    val heroAlpha: Int = 255,
    val heroDateColor: Int = 0, val heroClockColor: Int = 0, val heroWeekdayColor: Int = 0
) {
    fun hasCustomColors() = listOf(cPrimary, cBg, cCard, cText, cNav, cIcon, cIndicator).any { it != 0 }

    fun withDefaultHero(): ThemeConfig {
        val d = ThemeConfig()
        return copy(
            heroStyle = d.heroStyle, heroSource = d.heroSource, heroPreset = d.heroPreset, heroCount = d.heroCount,
            heroC1 = d.heroC1, heroC2 = d.heroC2, heroC3 = d.heroC3, heroAlpha = d.heroAlpha,
            heroDateColor = 0, heroClockColor = 0, heroWeekdayColor = 0
        )
    }

    fun withDefaultColors() = copy(cPrimary = 0, cBg = 0, cCard = 0, cText = 0, cNav = 0, cIcon = 0, cIndicator = 0)
}

class ThemeStore(ctx: Context) {
    private val p = ctx.applicationContext.getSharedPreferences("rooznegar_theme", Context.MODE_PRIVATE)

    fun hasData() = p.contains("themeId")

    fun load(): ThemeConfig {
        val d = ThemeConfig()
        return try {
            ThemeConfig(
                themeId = p.getInt("themeId", d.themeId),
                cPrimary = p.getInt("cPrimary", 0), cBg = p.getInt("cBg", 0), cCard = p.getInt("cCard", 0),
                cText = p.getInt("cText", 0), cNav = p.getInt("cNav", 0), cIcon = p.getInt("cIcon", 0),
                cIndicator = p.getInt("cIndicator", 0),
                glassBlur = p.getBoolean("glassBlur", d.glassBlur),
                heroStyle = p.getInt("heroStyle", d.heroStyle), heroSource = p.getInt("heroSource", d.heroSource),
                heroPreset = p.getInt("heroPreset", d.heroPreset), heroCount = p.getInt("heroCount", d.heroCount),
                heroC1 = p.getInt("heroC1", d.heroC1), heroC2 = p.getInt("heroC2", d.heroC2),
                heroC3 = p.getInt("heroC3", d.heroC3), heroAlpha = p.getInt("heroAlpha", d.heroAlpha),
                heroDateColor = p.getInt("heroDateColor", 0), heroClockColor = p.getInt("heroClockColor", 0),
                heroWeekdayColor = p.getInt("heroWeekdayColor", 0)
            )
        } catch (e: Exception) {
            d
        }
    }

    fun save(c: ThemeConfig) {
        p.edit()
            .putInt("themeId", c.themeId)
            .putInt("cPrimary", c.cPrimary).putInt("cBg", c.cBg).putInt("cCard", c.cCard)
            .putInt("cText", c.cText).putInt("cNav", c.cNav).putInt("cIcon", c.cIcon)
            .putInt("cIndicator", c.cIndicator)
            .putBoolean("glassBlur", c.glassBlur)
            .putInt("heroStyle", c.heroStyle).putInt("heroSource", c.heroSource)
            .putInt("heroPreset", c.heroPreset).putInt("heroCount", c.heroCount)
            .putInt("heroC1", c.heroC1).putInt("heroC2", c.heroC2).putInt("heroC3", c.heroC3)
            .putInt("heroAlpha", c.heroAlpha)
            .putInt("heroDateColor", c.heroDateColor).putInt("heroClockColor", c.heroClockColor)
            .putInt("heroWeekdayColor", c.heroWeekdayColor)
            .apply()
    }
}

/** تنها منبع حقیقت برای ظاهر؛ با تغییر آن کل برنامه فوراً به‌روز می‌شود. */
object ThemeState {
    var config by mutableStateOf(ThemeConfig())
        private set

    fun init(ctx: Context, legacyAccent: Int) {
        val store = ThemeStore(ctx)
        var c = store.load()
        if (!store.hasData() && legacyAccent in 1 until Accents.list.size) {
            // مهاجرت از انتخاب رنگ نسخه قبل
            c = c.copy(cPrimary = Accents.list[legacyAccent].lightPrimary.toArgb())
            store.save(c)
        }
        config = c
    }

    fun update(ctx: Context, c: ThemeConfig) {
        config = c
        ThemeStore(ctx).save(c)
    }
}

class Accent(val name: String, val lightPrimary: Color)

/** رنگ‌های آماده برای انتخاب سریع رنگ اصلی. */
object Accents {
    val list = listOf(
        Accent("بنفش", Color(0xFF3F3A9E)),
        Accent("آبی", Color(0xFF1565C0)),
        Accent("فیروزه‌ای", Color(0xFF00796B)),
        Accent("سبز", Color(0xFF2E7D32)),
        Accent("صورتی", Color(0xFFC2185B)),
        Accent("نارنجی", Color(0xFFC75B00))
    )
}

class Palette(val primary: Color, val bg: Color, val card: Color, val text: Color, val hero: List<Color>)

class ThemeDef(val name: String, val dark: Boolean?, val a: Palette, val b: Palette? = null) {
    fun isDark(systemDark: Boolean) = dark ?: systemDark
    fun palette(systemDark: Boolean): Palette = if (dark == null && systemDark) (b ?: a) else a
}

object AppThemes {
    private val purpleHero = listOf(Color(0xFF3B2F8F), Color(0xFF1F6FB8), Color(0xFF16A9B8))
    private val lightP = Palette(Color(0xFF3F3A9E), Color(0xFFF5F6FA), Color.White, Color(0xFF16182A), purpleHero)
    private val darkP = Palette(Color(0xFFB9B4FF), Color(0xFF0A0F1F), Color(0xFF1D2442), Color(0xFFE4E6F5), purpleHero)

    // ترتیب فهرست نباید عوض شود (شماره در تنظیمات ذخیره می‌شود)
    val list = listOf(
        ThemeDef("هماهنگ با سیستم", null, lightP, darkP),
        ThemeDef("روشن (Light)", false, lightP),
        ThemeDef("تاریک (Dark)", true, darkP),
        ThemeDef(
            "مشکی AMOLED", true,
            Palette(Color(0xFFA796FF), Color(0xFF000000), Color(0xFF111116), Color(0xFFEDEEF5),
                listOf(Color(0xFF2A1F6B), Color(0xFF1A4F8F), Color(0xFF0E7C8A)))
        ),
        ThemeDef(
            "آبی اقیانوسی", false,
            Palette(Color(0xFF0277BD), Color(0xFFEFF6FB), Color.White, Color(0xFF0B2236),
                listOf(Color(0xFF01579B), Color(0xFF0288D1), Color(0xFF26C6DA)))
        ),
        ThemeDef(
            "بنفش مدرن", false,
            Palette(Color(0xFF6E3FE0), Color(0xFFF6F2FF), Color.White, Color(0xFF1D1033),
                listOf(Color(0xFF4A1FA8), Color(0xFF7C4DFF), Color(0xFFB388FF)))
        ),
        ThemeDef(
            "سبز زمردی", false,
            Palette(Color(0xFF00875A), Color(0xFFF0F8F4), Color.White, Color(0xFF0C2A1F),
                listOf(Color(0xFF006B4F), Color(0xFF00A870), Color(0xFF5CD6A6)))
        ),
        ThemeDef(
            "نارنجی غروب", false,
            Palette(Color(0xFFE65100), Color(0xFFFFF5EE), Color.White, Color(0xFF33170A),
                listOf(Color(0xFFBF360C), Color(0xFFFF7043), Color(0xFFFFB74D)))
        ),
        ThemeDef(
            "صورتی ملایم", false,
            Palette(Color(0xFFD81B60), Color(0xFFFFF1F5), Color.White, Color(0xFF3A0F1F),
                listOf(Color(0xFFAD1457), Color(0xFFEC6A9C), Color(0xFFFFA6C1)))
        ),
        ThemeDef(
            "سرمه‌ای", true,
            Palette(Color(0xFF82B1FF), Color(0xFF0B1530), Color(0xFF14224A), Color(0xFFE6ECFF),
                listOf(Color(0xFF0D2A6B), Color(0xFF1F4FB5), Color(0xFF2D8AE0)))
        ),
        ThemeDef(
            "خاکستری مینیمال", false,
            Palette(Color(0xFF455A64), Color(0xFFF2F3F4), Color.White, Color(0xFF1B1F22),
                listOf(Color(0xFF37474F), Color(0xFF546E7A), Color(0xFF90A4AE)))
        ),
        ThemeDef(
            "گرادیان شفق", true,
            Palette(Color(0xFF5EEAD4), Color(0xFF0A1220), Color(0xFF141F36), Color(0xFFE6F6F2),
                listOf(Color(0xFF7C3AED), Color(0xFF2563EB), Color(0xFF14B8A6)))
        ),
        ThemeDef(
            "گرادیان غروب", true,
            Palette(Color(0xFFFFA07A), Color(0xFF1A0F1C), Color(0xFF2A1A2E), Color(0xFFFFEEF0),
                listOf(Color(0xFF5E2B97), Color(0xFFE0457B), Color(0xFFFFA45B)))
        )
    )
}

class HeroPreset(val name: String, val colors: List<Color>)

object HeroPresets {
    val list = listOf(
        HeroPreset("اقیانوس", listOf(Color(0xFF3B2F8F), Color(0xFF1F6FB8), Color(0xFF16A9B8))),
        HeroPreset("شفق", listOf(Color(0xFF7C3AED), Color(0xFF2563EB), Color(0xFF14B8A6))),
        HeroPreset("غروب", listOf(Color(0xFF5E2B97), Color(0xFFE0457B), Color(0xFFFFA45B))),
        HeroPreset("زمرد", listOf(Color(0xFF006B4F), Color(0xFF00A870), Color(0xFF5CD6A6))),
        HeroPreset("نارنج", listOf(Color(0xFFBF360C), Color(0xFFFF7043), Color(0xFFFFB74D))),
        HeroPreset("گل رز", listOf(Color(0xFFAD1457), Color(0xFFEC6A9C), Color(0xFFFFA6C1))),
        HeroPreset("نیمه‌شب", listOf(Color(0xFF0D1B3D), Color(0xFF1B3A7A), Color(0xFF2D6CC0))),
        HeroPreset("گرافیت", listOf(Color(0xFF232526), Color(0xFF414345), Color(0xFF6B6E70)))
    )
}

/** رنگ‌های اضافه‌ای که در ColorScheme مواد نیستند. */
class AppExtras(
    val dark: Boolean,
    val navTint: Color,
    val icon: Color?,
    val indicator: Color?,
    val glassBlur: Boolean,
    val themeHero: List<Color>
)

val LocalAppExtras = staticCompositionLocalOf {
    AppExtras(false, Color.White, null, null, true, HeroPresets.list[0].colors)
}

class ResolvedTheme(val scheme: ColorScheme, val extras: AppExtras, val bg: Color)

private val LightBase = lightColorScheme(error = Color(0xFFD6334A), onError = Color.White)
private val DarkBase = darkColorScheme(error = Color(0xFFFF6B80), onError = Color(0xFF3B0010))

fun resolveTheme(cfg: ThemeConfig, systemDark: Boolean): ResolvedTheme {
    val def = AppThemes.list[cfg.themeId.coerceIn(0, AppThemes.list.size - 1)]
    val dark = def.isDark(systemDark)
    val pal = def.palette(systemDark)
    fun pick(custom: Int, base: Color) = if (custom != 0) Color(custom) else base

    var primary = pick(cfg.cPrimary, pal.primary)
    if (dark && cfg.cPrimary != 0 && primary.luminance() < 0.3f) primary = lerp(primary, Color.White, 0.35f)
    val bg = pick(cfg.cBg, pal.bg)
    val card = pick(cfg.cCard, pal.card)
    val text = pick(cfg.cText, pal.text)

    val onPrimary = if (primary.luminance() > 0.5f) Color(0xFF111118) else Color.White
    val container = if (dark) lerp(primary, Color.Black, 0.6f) else lerp(primary, Color.White, 0.82f)
    val onContainer = if (dark) lerp(primary, Color.White, 0.85f) else lerp(primary, Color.Black, 0.75f)
    val base = if (dark) DarkBase else LightBase

    val scheme = base.copy(
        primary = primary, onPrimary = onPrimary,
        primaryContainer = container, onPrimaryContainer = onContainer,
        secondary = primary, onSecondary = onPrimary,
        secondaryContainer = container, onSecondaryContainer = onContainer,
        background = bg, onBackground = text,
        surface = bg, onSurface = text,
        surfaceVariant = lerp(card, text, 0.07f),
        onSurfaceVariant = lerp(text, bg, 0.30f),
        outline = lerp(text, bg, 0.55f),
        outlineVariant = lerp(text, bg, 0.78f),
        surfaceDim = bg, surfaceBright = card,
        surfaceContainerLowest = bg,
        surfaceContainerLow = lerp(bg, card, 0.35f),
        surfaceContainer = lerp(bg, card, 0.60f),
        surfaceContainerHigh = lerp(bg, card, 0.85f),
        surfaceContainerHighest = card
    )
    val extras = AppExtras(
        dark = dark,
        navTint = pick(cfg.cNav, card),
        icon = if (cfg.cIcon != 0) Color(cfg.cIcon) else null,
        indicator = if (cfg.cIndicator != 0) Color(cfg.cIndicator) else null,
        glassBlur = cfg.glassBlur,
        themeHero = pal.hero
    )
    return ResolvedTheme(scheme, extras, bg)
}

fun heroColors(cfg: ThemeConfig, themeHero: List<Color>): List<Color> = when (cfg.heroSource) {
    1 -> HeroPresets.list[cfg.heroPreset.coerceIn(0, HeroPresets.list.size - 1)].colors
    2 -> if (cfg.heroCount == 2) listOf(Color(cfg.heroC1), Color(cfg.heroC2))
    else listOf(Color(cfg.heroC1), Color(cfg.heroC2), Color(cfg.heroC3))
    else -> themeHero
}

/** رنگ خودکار متن کارت تاریخ بر اساس روشنی پس‌زمینه؛ در صورت انتخاب کاربر، همان رنگ. */
fun heroTextColors(cfg: ThemeConfig, colors: List<Color>, onSurface: Color): Triple<Color, Color, Color> {
    val auto = if (cfg.heroStyle == 2) onSurface else {
        val used = if (cfg.heroStyle == 1) listOf(colors.first()) else colors
        val avg = used.map { it.luminance() }.average().toFloat()
        if (avg > 0.6f && cfg.heroAlpha > 140) Color(0xFF14162A) else Color.White
    }
    fun pick(c: Int) = if (c != 0) Color(c) else auto
    return Triple(pick(cfg.heroDateColor), pick(cfg.heroClockColor), pick(cfg.heroWeekdayColor))
}
