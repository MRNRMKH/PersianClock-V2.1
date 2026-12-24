package com.example.persianclock

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.core.view.WindowCompat

private fun Typography.withFont(f: FontFamily) = Typography(
    displayLarge = displayLarge.copy(fontFamily = f),
    displayMedium = displayMedium.copy(fontFamily = f),
    displaySmall = displaySmall.copy(fontFamily = f),
    headlineLarge = headlineLarge.copy(fontFamily = f),
    headlineMedium = headlineMedium.copy(fontFamily = f),
    headlineSmall = headlineSmall.copy(fontFamily = f),
    titleLarge = titleLarge.copy(fontFamily = f),
    titleMedium = titleMedium.copy(fontFamily = f),
    titleSmall = titleSmall.copy(fontFamily = f),
    bodyLarge = bodyLarge.copy(fontFamily = f),
    bodyMedium = bodyMedium.copy(fontFamily = f),
    bodySmall = bodySmall.copy(fontFamily = f),
    labelLarge = labelLarge.copy(fontFamily = f),
    labelMedium = labelMedium.copy(fontFamily = f),
    labelSmall = labelSmall.copy(fontFamily = f)
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** همه‌ی صفحه‌ها فقط از این تم (ColorScheme + AppExtras) رنگ می‌گیرند. */
@Composable
fun PersianClockTheme(content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val ctx = LocalContext.current
    val cfg = ThemeState.config
    val resolved = remember(cfg, systemDark) { resolveTheme(cfg, systemDark) }
    val typography = if (Fonts.hasVazir(ctx)) {
        Typography().withFont(FontFamily(Fonts.typeface(ctx, "vazir")))
    } else Typography()

    // رنگ نوار وضعیت و ناوبری سیستم هم‌رنگ تم برنامه شود
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window
            if (window != null) {
                window.statusBarColor = resolved.bg.toArgb()
                window.navigationBarColor = resolved.bg.toArgb()
                val c = WindowCompat.getInsetsController(window, view)
                c.isAppearanceLightStatusBars = !resolved.extras.dark
                c.isAppearanceLightNavigationBars = !resolved.extras.dark
            }
        }
    }

    CompositionLocalProvider(LocalAppExtras provides resolved.extras) {
        MaterialTheme(colorScheme = resolved.scheme, typography = typography, content = content)
    }
}
