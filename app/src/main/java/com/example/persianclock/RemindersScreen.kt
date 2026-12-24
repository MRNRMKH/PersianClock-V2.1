package com.example.persianclock

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen() {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val today = rememberToday()
    var granted by remember { mutableStateOf(NotificationController.hasPermission(ctx)) }
    var exactOk by remember { mutableStateOf(WidgetUpdater.canScheduleExact(ctx)) }
    var editor by remember { mutableStateOf<Entry?>(null) }
    var pickDate by remember { mutableStateOf(false) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        granted = NotificationController.hasPermission(ctx)
        exactOk = WidgetUpdater.canScheduleExact(ctx)
    }

    val events = CalendarRepo.entries.filter { it.kind == Kind.EVENT && it.epochDay >= today.toEpochDay() }
    val active = events.filter { it.remind >= 0 }.sortedBy { it.epochDay * 1440 + it.remind }
    val inactive = events.filter { it.remind < 0 }.sortedBy { it.epochDay }

    fun needPermission() {
        if (Build.VERSION.SDK_INT >= 33 && !NotificationController.hasPermission(ctx)) {
            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(topBar = { CenterAlignedTopAppBar(title = { Text("یادآورها") }) }) { pad ->
        LazyColumn(
            Modifier.padding(pad).padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("وضعیت اعلان‌ها", style = MaterialTheme.typography.titleMedium, color = cs.primary)
                        Text(
                            if (granted) "اجازه‌ی اعلان داده شده است؛ یادآورها نمایش داده می‌شوند."
                            else "اجازه‌ی اعلان داده نشده؛ بدون آن یادآورها نمایش داده نمی‌شوند.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (granted) cs.onSurface else cs.error
                        )
                        if (!granted && Build.VERSION.SDK_INT >= 33) {
                            OutlinedButton(onClick = { needPermission() }) { Text("درخواست اجازه‌ی اعلان") }
                        }
                        if (!exactOk && Build.VERSION.SDK_INT >= 31) {
                            Text(
                                "بدون «آلارم دقیق» ممکن است یادآور با چند دقیقه تأخیر برسد.",
                                style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant
                            )
                            OutlinedButton(onClick = {
                                ctx.startActivity(
                                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}"))
                                )
                            }) { Text("باز کردن تنظیمات آلارم دقیق") }
                        }
                        Button(onClick = { pickDate = true }, modifier = Modifier.fillMaxWidth()) { Text("+ یادآور جدید") }
                    }
                }
            }
            item { Text("یادآورهای فعال", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp)) }
            if (active.isEmpty()) {
                item { Text("یادآور فعالی ندارید.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant) }
            }
            items(active, key = { "a" + it.id }) { e ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) { EntryRow(e, showDate = true, onEdit = { editor = e }) }
                    Switch(checked = true, onCheckedChange = { CalendarRepo.upsert(ctx, e.copy(remind = -1)) })
                }
            }
            if (inactive.isNotEmpty()) {
                item { Text("رویدادهای بدون یادآور", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp)) }
                items(inactive, key = { "i" + it.id }) { e ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1f)) { EntryRow(e, showDate = true, onEdit = { editor = e }) }
                        TextButton(onClick = {
                            needPermission()
                            CalendarRepo.upsert(ctx, e.copy(remind = 9 * 60))
                        }) { Text("فعال‌سازی") }
                    }
                }
            }
            item { Spacer(Modifier.height(LocalNavInset.current)) }
        }
    }

    if (pickDate) {
        JalaliDatePickerDialog(today, onPick = { d ->
            pickDate = false
            needPermission()
            editor = Entry(
                kind = Kind.EVENT, epochDay = d.toEpochDay(), title = "", remind = 9 * 60,
                color = CalendarPalette.defaultColor(Kind.EVENT), icon = "🔔"
            )
        }, onDismiss = { pickDate = false })
    }
    editor?.let { EntryEditorHost(it) { editor = null } }
}
