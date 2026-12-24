package com.example.persianclock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivitiesScreen(onBack: (() -> Unit)? = null) {
    val today = rememberToday()
    var period by rememberSaveable { mutableStateOf(1) }       // 0 هفته، 1 ماه، 2 سال
    var statusFilter by rememberSaveable { mutableStateOf(-1) }
    var query by rememberSaveable { mutableStateOf("") }
    var editor by remember { mutableStateOf<Entry?>(null) }
    val cs = MaterialTheme.colorScheme

    val acts = CalendarRepo.entries.filter { it.kind == Kind.ACTIVITY }
    val jd = JalaliCalendar.fromLocalDate(today)
    val range: LongRange = when (period) {
        0 -> {
            val s = today.minusDays(((today.dayOfWeek.value + 1) % 7).toLong()).toEpochDay()
            s..s + 6
        }
        1 -> {
            val f = JalaliCalendar.toLocalDate(jd.year, jd.month, 1).toEpochDay()
            f..f + JalaliCalendar.monthLength(jd.year, jd.month) - 1
        }
        else -> {
            val f = JalaliCalendar.toLocalDate(jd.year, 1, 1).toEpochDay()
            val l = JalaliCalendar.toLocalDate(jd.year, 12, JalaliCalendar.monthLength(jd.year, 12)).toEpochDay()
            f..l
        }
    }
    val inRange = acts.filter { it.epochDay in range }
    val done = inRange.count { it.status == Status.DONE }
    val notDone = inRange.count { it.status == Status.NOT_DONE }
    val pending = inRange.count { it.status == Status.PENDING }
    val ratio = if (inRange.isEmpty()) 0f else done.toFloat() / inRange.size

    val q = query.trim()
    val filtered = acts
        .filter { statusFilter < 0 || it.status == statusFilter }
        .filter {
            q.isEmpty() || it.title.contains(q) || it.desc.contains(q) ||
                Occasions.fullJalaliText(LocalDate.ofEpochDay(it.epochDay)).contains(PersianFormat.digits(q))
        }
        .sortedByDescending { it.epochDay }
        .groupBy { it.epochDay }

    Scaffold(topBar = { CenterAlignedTopAppBar(
        title = { Text("فعالیت‌ها") },
        navigationIcon = { if (onBack != null) TextButton(onClick = onBack) { Text("بازگشت") } }
    ) }) { pad ->
        LazyColumn(
            Modifier.padding(pad).padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("آمار فعالیت‌ها", style = MaterialTheme.typography.titleMedium, color = cs.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("هفتگی", "ماهانه", "سالانه").forEachIndexed { i, n ->
                                FilterChip(selected = period == i, onClick = { period = i }, label = { Text(n) })
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Stat("انجام شد", done, Status.color(Status.DONE))
                            Stat("انجام نشد", notDone, Status.color(Status.NOT_DONE))
                            Stat("در انتظار", pending, Status.color(Status.PENDING))
                        }
                        LinearProgressIndicator(progress = { ratio }, modifier = Modifier.fillMaxWidth())
                        Text(
                            if (inRange.isEmpty()) "در این بازه فعالیتی ثبت نشده است."
                            else "نرخ انجام: " + PersianFormat.digits((ratio * 100).toInt().toString()) + "٪ از " +
                                PersianFormat.digits(inRange.size.toString()) + " فعالیت",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        query, { query = it }, singleLine = true,
                        label = { Text("جست‌وجو در عنوان، توضیحات یا تاریخ") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = statusFilter < 0, onClick = { statusFilter = -1 }, label = { Text("همه") })
                        listOf(Status.DONE, Status.NOT_DONE, Status.PENDING).forEach { s ->
                            FilterChip(selected = statusFilter == s, onClick = { statusFilter = s }, label = { Text(Status.label(s)) })
                        }
                    }
                }
            }
            if (filtered.isEmpty()) {
                item {
                    Text(
                        "فعالیتی پیدا نشد. از تب «تقویم» روی هر روز (گذشته، امروز یا آینده) فعالیت ثبت کنید.",
                        style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            }
            filtered.forEach { (day, list) ->
                item(key = "h$day") {
                    Text(
                        Occasions.fullJalaliText(LocalDate.ofEpochDay(day)),
                        style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(list, key = { it.id }) { e -> EntryRow(e, onEdit = { editor = e }) }
            }
            item { Text("ساخته‌شده توسط MRNRMKH", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp)) }
            item { Spacer(Modifier.height(LocalNavInset.current)) }
        }
    }
    editor?.let { EntryEditorHost(it) { editor = null } }
}

@Composable
private fun Stat(label: String, value: Int, color: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(PersianFormat.digits(value.toString()), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = androidx.compose.ui.graphics.Color(color))
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}
