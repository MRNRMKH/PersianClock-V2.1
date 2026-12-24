package com.example.persianclock

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.delay
import java.time.ZonedDateTime

private val bgPalette = listOf(
    0xFF6750A4, 0xFF1C1B1F, 0xFF006A6A, 0xFF9C4146, 0xFF386A20, 0xFF1D5FA8, 0xFFB3541E, 0xFFFFFFFF
).map { it.toInt() }

private val textPalette = listOf(
    0xFFFFFFFF, 0xFF1C1B1F, 0xFFFFD8E4, 0xFFFFE08A, 0xFFB8F0C8, 0xFFBFD9FF
).map { it.toInt() }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(store: SettingsStore) {
    val ctx = LocalContext.current
    var s by remember { mutableStateOf(store.load()) }
    var exactOk by remember { mutableStateOf(WidgetUpdater.canScheduleExact(ctx)) }

    fun apply(n: ClockSettings, widgets: Boolean = true) {
        val syncNeeded = n.notification != s.notification || n.statusIcon != s.statusIcon
        s = n
        store.save(n)
        if (widgets) WidgetUpdater.updateAll(ctx)
        if (syncNeeded) NotificationController.sync(ctx)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        exactOk = WidgetUpdater.canScheduleExact(ctx)
        WidgetUpdater.scheduleNext(ctx)
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) apply(store.load().copy(notification = true))
        else Toast.makeText(ctx, "برای نمایش اعلان، اجازه‌ی اعلان لازم است", Toast.LENGTH_LONG).show()
    }

    fun toggleNotification(on: Boolean) {
        if (on && !NotificationController.hasPermission(ctx)) {
            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            apply(s.copy(notification = on, statusIcon = if (on) s.statusIcon else false))
        }
    }

    Scaffold(topBar = {
        CenterAlignedTopAppBar(title = { Text("تنظیمات") })
    }) { pad ->
        Column(
            Modifier
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Section("پیش‌نمایش زنده") {
                Preview(s)
                val mgr = AppWidgetManager.getInstance(ctx)
                if (mgr.isRequestPinAppWidgetSupported) {
                    Button(
                        onClick = { mgr.requestPinAppWidget(ComponentName(ctx, ClockWidgetMedium::class.java), null, null) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("افزودن ویجت به صفحه اصلی") }
                } else {
                    Text(
                        "برای افزودن: روی صفحه اصلی نگه دارید ← ویجت‌ها ← «ساعت و تاریخ فارسی»",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Section("شخصی‌سازی ظاهر") { AppearanceControls() }

            Section("قالب ویجت") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("کلاسیک", "مینیمال", "تاریخ‌محور").forEachIndexed { i, name ->
                        FilterChip(selected = s.template == i, onClick = { apply(s.copy(template = i)) }, label = { Text(name) })
                    }
                }
            }

            Section("رنگ‌ها") {
                SwitchRow("هماهنگ با تم روشن/تاریک سیستم", null, s.autoColors) { apply(s.copy(autoColors = it)) }
                if (!s.autoColors) {
                    Text("رنگ پس‌زمینه", style = MaterialTheme.typography.labelLarge)
                    ColorRow(s.bgColor, bgPalette) { apply(s.copy(bgColor = it)) }
                    Text("رنگ نوشته", style = MaterialTheme.typography.labelLarge)
                    ColorRow(s.textColor, textPalette) { apply(s.copy(textColor = it)) }
                }
                Text("شفافیت پس‌زمینه", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = s.bgAlpha / 255f,
                    onValueChange = { apply(s.copy(bgAlpha = (it * 255).toInt()), widgets = false) },
                    onValueChangeFinished = { WidgetUpdater.updateAll(ctx) }
                )
            }

            Section("فونت") {
                val selected = Fonts.effectiveKey(ctx, s.font)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Fonts.options(ctx).forEach { (key, label) ->
                        FilterChip(selected = selected == key, onClick = { apply(s.copy(font = key)) }, label = { Text(label) })
                    }
                }
                if (!Fonts.hasVazir(ctx)) {
                    Text(
                        "برای فونت وزیرمتن، فایل Vazirmatn.ttf را در app/src/main/assets/fonts/ بگذارید و دوباره بسازید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Section("فرمت تاریخ و ساعت") {
                val now = ZonedDateTime.now()
                val ld = now.toLocalDate()
                val jd = JalaliCalendar.fromLocalDate(ld)
                val wd = JalaliCalendar.weekdayName(ld)
                listOf(
                    PersianFormat.FMT_SHORT, PersianFormat.FMT_MEDIUM,
                    PersianFormat.FMT_FULL, PersianFormat.FMT_NUMERIC
                ).forEach { f ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { apply(s.copy(dateFormat = f)) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = s.dateFormat == f, onClick = { apply(s.copy(dateFormat = f)) })
                        Text(PersianFormat.date(jd, wd, f))
                    }
                }
                SwitchRow("ساعت ۲۴ ساعته", null, s.use24h) { apply(s.copy(use24h = it)) }
            }

            Section("اعلان و Status Bar") {
                SwitchRow("اعلان دائمی تاریخ", "با یک Foreground Service سبک اجرا می‌شود", s.notification) { toggleNotification(it) }
                SwitchRow(
                    "آیکون روز در Status Bar",
                    "عدد روز شمسی (مثلاً ۲۶) کنار آیکون‌های بالای صفحه. نیازمند اعلان دائمی است.",
                    s.statusIcon, enabled = s.notification
                ) { apply(s.copy(statusIcon = it)) }
                Text(
                    "اندروید اجازه‌ی نوشتن متن دلخواه در Status Bar را به برنامه‌ها نمی‌دهد؛ " +
                        "فقط یک آیکون کوچک (عدد روز) ممکن است و بعضی گوشی‌ها یا تنظیمات سیستم می‌توانند آن را پنهان کنند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!exactOk && Build.VERSION.SDK_INT >= 31) {
                Section("دقت به‌روزرسانی") {
                    Text(
                        "بدون اجازه‌ی «آلارم دقیق»، ممکن است ویجت گاهی چند دقیقه دیر به‌روز شود " +
                            "(مگر اینکه اعلان دائمی روشن باشد).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(onClick = {
                        ctx.startActivity(
                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}"))
                        )
                    }) { Text("باز کردن تنظیمات آلارم دقیق") }
                }
            }
            Section("درباره برنامه") {
                Text("روزنگار (Rooznegar) — نسخه ۲٫۱", style = MaterialTheme.typography.bodyLarge)
                Text("سازنده: MRNRMKH", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                Text(
                    "تقویم شمسی با مناسبت‌ها، رویداد و یادآور، نشان‌گذاری روزها، ثبت فعالیت روزانه، ویجت و اعلان تاریخ.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(LocalNavInset.current + 8.dp))
        }
    }
}

@Composable
private fun Preview(s: ClockSettings) {
    val ctx = LocalContext.current
    val dark = isSystemInDarkTheme()
    val density = LocalDensity.current.density
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = ZonedDateTime.now()
            delay((60 - now.second) * 1000L)
        }
    }
    val minuteKey = now.toEpochSecond() / 60
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF7F7FD5), Color(0xFF86A8E7), Color(0xFF91EAE4))))
            .padding(16.dp)
    ) {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(280 to 130, 150 to 66).forEach { (wDp, hDp) ->
                val bmp = remember(s, minuteKey, dark, density) {
                    WidgetRenderer.render(ctx, s, (wDp * density).toInt(), (hDp * density).toInt(), now, dark).asImageBitmap()
                }
                Image(bitmap = bmp, contentDescription = null, modifier = Modifier.size(wDp.dp, hDp.dp))
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun SwitchRow(
    title: String, subtitle: String?, checked: Boolean,
    enabled: Boolean = true, onChange: (Boolean) -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

@Composable
private fun ColorRow(selected: Int, colors: List<Int>, onPick: (Int) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        colors.forEach { c ->
            val sel = c == selected
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(c))
                    .border(
                        if (sel) 3.dp else 1.dp,
                        if (sel) MaterialTheme.colorScheme.primary else Color.Gray,
                        CircleShape
                    )
                    .clickable { onPick(c) }
            )
        }
    }
}
