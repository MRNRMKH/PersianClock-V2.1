package com.example.persianclock

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import java.time.ZonedDateTime

/** محتوای بخش «شخصی‌سازی ظاهر» که داخل همان صفحه تنظیمات قبلی قرار می‌گیرد. */
@Composable
fun AppearanceControls() {
    val ctx = LocalContext.current
    val cfg = ThemeState.config
    var showTheme by remember { mutableStateOf(false) }
    var showHero by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "تم فعلی: " + AppThemes.list[cfg.themeId.coerceIn(0, AppThemes.list.size - 1)].name +
                if (cfg.hasCustomColors()) " (با رنگ‌های سفارشی)" else "",
            style = MaterialTheme.typography.bodyMedium
        )
        Button(onClick = { showTheme = true }, modifier = Modifier.fillMaxWidth()) { Text("تم و رنگ‌بندی") }
        OutlinedButton(onClick = { showHero = true }, modifier = Modifier.fillMaxWidth()) { Text("شخصی‌سازی کارت تاریخ صفحه خانه") }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("بلور شیشه‌ای نوار پایین", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "خاموش کردن آن مصرف باتری و پردازش گرافیکی را کم می‌کند. بلور فقط در اندروید ۱۲ به بالا فعال است.",
                    style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant
                )
            }
            Switch(checked = cfg.glassBlur, onCheckedChange = { ThemeState.update(ctx, cfg.copy(glassBlur = it)) })
        }
        TextButton(onClick = { confirmReset = true }) { Text("بازگشت به ظاهر پیش‌فرض", color = cs.error) }
    }

    if (showTheme) ThemeEditorDialog { showTheme = false }
    if (showHero) HeroEditorDialog { showHero = false }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("بازگشت به پیش‌فرض") },
            text = { Text("تم، رنگ‌های سفارشی و ظاهر کارت تاریخ به حالت اولیه برمی‌گردند. اطلاعات تقویم و فعالیت‌ها تغییر نمی‌کنند.") },
            confirmButton = {
                TextButton(onClick = { ThemeState.update(ctx, ThemeConfig()); confirmReset = false }) { Text("بازگردانی") }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("انصراف") } }
        )
    }
}

@Composable
private fun EditorFrame(title: String, onCancel: () -> Unit, onSave: () -> Unit, content: @Composable () -> Unit) {
    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().systemBarsPadding()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onCancel) { Text("انصراف") }
                    Text(title, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
                    Button(onClick = onSave) { Text("ذخیره") }
                }
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    content()
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

// ------------------------------------------------------------------ تم و رنگ‌بندی

@Composable
fun ThemeEditorDialog(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val sysDark = isSystemInDarkTheme()
    var draft by remember { mutableStateOf(ThemeState.config) }
    val resolved = remember(draft, sysDark) { resolveTheme(draft, sysDark) }
    var picking by remember { mutableStateOf<String?>(null) }

    fun setColor(key: String, v: Int) {
        draft = when (key) {
            "primary" -> draft.copy(cPrimary = v)
            "bg" -> draft.copy(cBg = v)
            "card" -> draft.copy(cCard = v)
            "text" -> draft.copy(cText = v)
            "nav" -> draft.copy(cNav = v)
            "icon" -> draft.copy(cIcon = v)
            else -> draft.copy(cIndicator = v)
        }
    }

    class Row3(val key: String, val label: String, val color: Color, val custom: Boolean)

    val rows = listOf(
        Row3("primary", "رنگ اصلی (دکمه‌ها و تأکیدها)", resolved.scheme.primary, draft.cPrimary != 0),
        Row3("bg", "پس‌زمینه صفحات", resolved.scheme.background, draft.cBg != 0),
        Row3("card", "کارت‌های اطلاعاتی", resolved.scheme.surfaceContainerHighest, draft.cCard != 0),
        Row3("text", "نوشته‌ها و عناوین", resolved.scheme.onSurface, draft.cText != 0),
        Row3("nav", "نوار ناوبری پایین", resolved.extras.navTint, draft.cNav != 0),
        Row3("icon", "آیکون‌ها", resolved.extras.icon ?: resolved.scheme.onSurfaceVariant, draft.cIcon != 0),
        Row3("indicator", "نشانگرها (روز جاری و تب انتخاب‌شده)", resolved.extras.indicator ?: resolved.scheme.primary, draft.cIndicator != 0)
    )

    EditorFrame("تم و رنگ‌بندی", onCancel = onClose, onSave = { ThemeState.update(ctx, draft); onClose() }) {
        Text("پیش‌نمایش زنده", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        ThemePreview(resolved)

        Text("تم‌های آماده", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppThemes.list.forEachIndexed { i, def ->
                ThemePresetCard(def, sysDark, draft.themeId == i) { draft = draft.withDefaultColors().copy(themeId = i) }
            }
        }
        Text(
            "انتخاب تم، رنگ‌های سفارشی قبلی را پاک می‌کند.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text("رنگ‌های سفارشی", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        SwatchRow(Accents.list.map { it.lightPrimary }, if (draft.cPrimary != 0) Color(draft.cPrimary) else null) {
            setColor("primary", it.toArgb())
        }
        rows.forEach { r ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(r.color)
                        .border(1.dp, Color.Gray.copy(alpha = 0.5f), CircleShape)
                        .clickable { picking = r.key }
                )
                Text(r.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                if (r.custom) TextButton(onClick = { setColor(r.key, 0) }) { Text("پیش‌فرض") }
                TextButton(onClick = { picking = r.key }) { Text("تغییر") }
            }
        }
        OutlinedButton(onClick = { draft = draft.withDefaultColors().copy(themeId = 0) }, modifier = Modifier.fillMaxWidth()) {
            Text("بازگشت تم و رنگ‌ها به پیش‌فرض")
        }
    }

    picking?.let { key ->
        val row = rows.first { it.key == key }
        ColorPickerDialog(row.label, row.color.toArgb(), onPick = { setColor(key, it); picking = null }, onDismiss = { picking = null })
    }
}

@Composable
private fun ThemePresetCard(def: ThemeDef, sysDark: Boolean, selected: Boolean, onClick: () -> Unit) {
    val pal = def.palette(sysDark)
    val cs = MaterialTheme.colorScheme
    Column(Modifier.width(92.dp).pressable(onClick), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            Modifier
                .size(92.dp, 112.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(pal.bg)
                .border(if (selected) 3.dp else 1.dp, if (selected) cs.primary else Color.Gray.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                .padding(8.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.fillMaxWidth().height(28.dp).clip(RoundedCornerShape(8.dp)).background(Brush.linearGradient(pal.hero)))
                Box(Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(8.dp)).background(pal.card)) {
                    Box(
                        Modifier.align(Alignment.CenterStart).padding(start = 6.dp).size(34.dp, 8.dp)
                            .clip(RoundedCornerShape(4.dp)).background(pal.text.copy(alpha = 0.5f))
                    )
                }
                Box(Modifier.size(42.dp, 12.dp).clip(RoundedCornerShape(6.dp)).background(pal.primary))
            }
        }
        Text(def.name, style = MaterialTheme.typography.labelSmall, maxLines = 1, textAlign = TextAlign.Center)
    }
}

/** پیش‌نمایش با رنگ‌های پیش‌نویس (قبل از ذخیره). */
@Composable
private fun ThemePreview(resolved: ResolvedTheme) {
    MaterialTheme(colorScheme = resolved.scheme, typography = MaterialTheme.typography) {
        CompositionLocalProvider(LocalAppExtras provides resolved.extras) {
            val cs = MaterialTheme.colorScheme
            val ex = LocalAppExtras.current
            val sel = ex.indicator ?: cs.primary
            val unsel = ex.icon ?: cs.onSurfaceVariant
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(cs.background).padding(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(18.dp))
                            .background(Brush.linearGradient(ex.themeHero)),
                        contentAlignment = Alignment.Center
                    ) { Text("۲ دی ۱۴۰۵", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp) }
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("کارت اطلاعاتی", style = MaterialTheme.typography.titleSmall, color = cs.primary)
                            Text("نمونه‌ی متن عادی و توضیحات برنامه", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Button(onClick = {}) { Text("دکمه") }
                                OutlinedButton(onClick = {}) { Text("ثانویه") }
                                FilterChip(selected = true, onClick = {}, label = { Text("چیپ") })
                            }
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(50))
                            .background(ex.navTint.copy(alpha = 0.85f))
                            .border(1.dp, cs.outlineVariant, RoundedCornerShape(50)),
                        horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(RIcons.Home, null, tint = sel, modifier = Modifier.size(22.dp))
                        Icon(RIcons.Calendar, null, tint = unsel, modifier = Modifier.size(22.dp))
                        Icon(RIcons.Bell, null, tint = unsel, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ کارت تاریخ

@Composable
fun HeroEditorDialog(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val sysDark = isSystemInDarkTheme()
    val cs = MaterialTheme.colorScheme
    var draft by remember { mutableStateOf(ThemeState.config) }
    val resolved = remember(ThemeState.config, sysDark) { resolveTheme(ThemeState.config, sysDark) }
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = ZonedDateTime.now()
            delay((60 - now.second) * 1000L)
        }
    }
    val today = now.toLocalDate()
    val jd = JalaliCalendar.fromLocalDate(today)
    val hijriOffset = remember { SettingsStore(ctx).load().hijriOffset }
    val themeHero = resolved.extras.themeHero
    val colors = heroColors(draft, themeHero)
    val (dateC, clockC, weekC) = heroTextColors(draft, colors, cs.onSurface)
    var picking by remember { mutableStateOf<String?>(null) }

    EditorFrame("کارت تاریخ صفحه خانه", onCancel = onClose, onSave = { ThemeState.update(ctx, draft); onClose() }) {
        Text("پیش‌نمایش زنده", style = MaterialTheme.typography.titleSmall, color = cs.primary)
        HeroCard(now, jd, today, hijriOffset, draft, themeHero)

        Text("سبک کارت", style = MaterialTheme.typography.titleSmall, color = cs.primary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("گرادیانی", "ساده", "شیشه‌ای").forEachIndexed { i, n ->
                FilterChip(selected = draft.heroStyle == i, onClick = { draft = draft.copy(heroStyle = i) }, label = { Text(n) })
            }
        }

        Text(if (draft.heroStyle == 1) "رنگ کارت" else "رنگ‌ها و گرادیان", style = MaterialTheme.typography.titleSmall, color = cs.primary)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GradientChoice("هماهنگ با تم", themeHero, draft.heroSource == 0) { draft = draft.copy(heroSource = 0) }
            HeroPresets.list.forEachIndexed { i, p ->
                GradientChoice(p.name, p.colors, draft.heroSource == 1 && draft.heroPreset == i) {
                    draft = draft.copy(heroSource = 1, heroPreset = i)
                }
            }
            GradientChoice("اختصاصی", heroColors(draft.copy(heroSource = 2), themeHero), draft.heroSource == 2) {
                draft = draft.copy(heroSource = 2)
            }
        }
        if (draft.heroSource == 2) {
            if (draft.heroStyle != 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = draft.heroCount == 2, onClick = { draft = draft.copy(heroCount = 2) }, label = { Text("۲ رنگ") })
                    FilterChip(selected = draft.heroCount == 3, onClick = { draft = draft.copy(heroCount = 3) }, label = { Text("۳ رنگ") })
                }
            }
            val n = if (draft.heroStyle == 1) 1 else draft.heroCount
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                (1..n).forEach { idx ->
                    val c = when (idx) { 1 -> draft.heroC1; 2 -> draft.heroC2; else -> draft.heroC3 }
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(Color(c))
                            .border(1.dp, Color.Gray.copy(alpha = 0.5f), CircleShape)
                            .clickable { picking = "c$idx" }
                    )
                }
                Text("برای تغییر هر رنگ روی آن بزنید", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        } else if (draft.heroStyle == 1) {
            Text("در حالت ساده، رنگ اول گرادیان انتخابی استفاده می‌شود.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }

        if (draft.heroStyle != 2) {
            Text("شفافیت پس‌زمینه", style = MaterialTheme.typography.titleSmall, color = cs.primary)
            Slider(value = draft.heroAlpha / 255f, onValueChange = { draft = draft.copy(heroAlpha = (it * 255).toInt().coerceIn(40, 255)) })
        }

        Text("رنگ نوشته‌ها", style = MaterialTheme.typography.titleSmall, color = cs.primary)
        listOf(
            Triple("date", "تاریخ (روز، ماه و سال)", dateC),
            Triple("clock", "ساعت", clockC),
            Triple("week", "نام روز هفته", weekC)
        ).forEach { (key, label, color) ->
            val custom = when (key) { "date" -> draft.heroDateColor; "clock" -> draft.heroClockColor; else -> draft.heroWeekdayColor } != 0
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(color)
                        .border(1.dp, Color.Gray.copy(alpha = 0.5f), CircleShape)
                        .clickable { picking = key }
                )
                Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                if (custom) TextButton(onClick = {
                    draft = when (key) {
                        "date" -> draft.copy(heroDateColor = 0)
                        "clock" -> draft.copy(heroClockColor = 0)
                        else -> draft.copy(heroWeekdayColor = 0)
                    }
                }) { Text("خودکار") }
                TextButton(onClick = { picking = key }) { Text("تغییر") }
            }
        }

        OutlinedButton(onClick = { draft = draft.withDefaultHero() }, modifier = Modifier.fillMaxWidth()) {
            Text("بازگشت کارت به طراحی پیش‌فرض")
        }
    }

    picking?.let { key ->
        val initial = when (key) {
            "c1" -> draft.heroC1; "c2" -> draft.heroC2; "c3" -> draft.heroC3
            "date" -> dateC.toArgb(); "clock" -> clockC.toArgb(); else -> weekC.toArgb()
        }
        ColorPickerDialog(
            "انتخاب رنگ", initial,
            onPick = { c ->
                draft = when (key) {
                    "c1" -> draft.copy(heroC1 = c)
                    "c2" -> draft.copy(heroC2 = c)
                    "c3" -> draft.copy(heroC3 = c)
                    "date" -> draft.copy(heroDateColor = c)
                    "clock" -> draft.copy(heroClockColor = c)
                    else -> draft.copy(heroWeekdayColor = c)
                }
                picking = null
            },
            onDismiss = { picking = null }
        )
    }
}

@Composable
private fun GradientChoice(name: String, colors: List<Color>, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.width(84.dp).pressable(onClick), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            Modifier.size(84.dp, 54.dp).clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(colors))
                .border(if (selected) 3.dp else 1.dp, if (selected) cs.primary else Color.Gray.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
        )
        Text(name, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}
