package com.example.persianclock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate

private class OccasionRow(val date: LocalDate, val title: String, val holiday: Boolean)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventsScreen(store: SettingsStore) {
    val cs = MaterialTheme.colorScheme
    val today = rememberToday()
    val hijriOffset = remember { store.load().hijriOffset }
    var mode by rememberSaveable { mutableStateOf(0) }       // 0 رویدادها، 1 مناسبت‌ها
    var pickDate by remember { mutableStateOf(false) }
    var editor by remember { mutableStateOf<Entry?>(null) }

    val events = CalendarRepo.entries.filter { it.kind == Kind.EVENT }
    val upcoming = events.filter { it.epochDay >= today.toEpochDay() }.sortedBy { it.epochDay }
    val past = events.filter { it.epochDay < today.toEpochDay() }.sortedByDescending { it.epochDay }.take(30)
    val occasions = remember(today, hijriOffset) {
        (0..180).flatMap { off ->
            val d = today.plusDays(off.toLong())
            Occasions.forDate(d, hijriOffset).map { OccasionRow(d, it.title, it.holiday) }
        }
    }

    Scaffold(topBar = { CenterAlignedTopAppBar(title = { Text("رویدادها") }) }) { pad ->
        LazyColumn(
            Modifier.padding(pad).padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("رویدادهای من") })
                        FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("مناسبت‌ها") })
                    }
                    if (mode == 0) {
                        Button(onClick = { pickDate = true }, modifier = Modifier.fillMaxWidth()) { Text("+ رویداد جدید") }
                    }
                }
            }
            if (mode == 0) {
                if (events.isEmpty()) {
                    item {
                        Text(
                            "هنوز رویدادی ثبت نشده. با دکمه بالا یک رویداد بسازید یا از تب «تقویم» روی هر روز رویداد اضافه کنید.",
                            style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                }
                if (upcoming.isNotEmpty()) {
                    item { Header("پیش رو") }
                    items(upcoming, key = { it.id }) { e -> EntryRow(e, showDate = true, onEdit = { editor = e }) }
                }
                if (past.isNotEmpty()) {
                    item { Header("گذشته") }
                    items(past, key = { it.id }) { e -> EntryRow(e, showDate = true, onEdit = { editor = e }) }
                }
            } else {
                item { Header("مناسبت‌های ۶ ماه آینده") }
                items(occasions) { o ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            Occasions.fullJalaliText(o.date),
                            style = MaterialTheme.typography.labelLarge, color = cs.primary,
                            modifier = Modifier.weight(0.45f)
                        )
                        Text(
                            o.title + if (o.holiday) " (تعطیل)" else "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (o.holiday) cs.error else cs.onSurface,
                            modifier = Modifier.weight(0.55f)
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(LocalNavInset.current)) }
        }
    }

    if (pickDate) {
        JalaliDatePickerDialog(today, onPick = { d ->
            pickDate = false
            editor = Entry(
                kind = Kind.EVENT, epochDay = d.toEpochDay(), title = "",
                color = CalendarPalette.defaultColor(Kind.EVENT), icon = CalendarPalette.defaultIcon(Kind.EVENT)
            )
        }, onDismiss = { pickDate = false })
    }
    editor?.let { EntryEditorHost(it) { editor = null } }
}

@Composable
private fun Header(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
}
