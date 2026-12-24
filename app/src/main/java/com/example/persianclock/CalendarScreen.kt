package com.example.persianclock

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import java.time.DayOfWeek
import java.time.LocalDate

private fun d(n: Int) = PersianFormat.digits(n.toString())

private const val MIN_MONTH_INDEX = 1300 * 12
private const val MAX_MONTH_INDEX = 1599 * 12 + 11

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(store: SettingsStore) {
    val ctx = LocalContext.current
    val today = rememberToday()
    val tj = remember(today) { JalaliCalendar.fromLocalDate(today) }
    var monthIndex by rememberSaveable { mutableStateOf(tj.year * 12 + tj.month - 1) }
    var selDay by rememberSaveable { mutableStateOf(today.toEpochDay()) }
    var hijriOffset by remember { mutableIntStateOf(store.load().hijriOffset) }
    var editor by remember { mutableStateOf<Entry?>(null) }
    var showPicker by remember { mutableStateOf(false) }
    var showOffset by remember { mutableStateOf(false) }
    var weekly by rememberSaveable { mutableStateOf(false) }
    val selected = LocalDate.ofEpochDay(selDay)
    val byDay by remember { derivedStateOf { CalendarRepo.entries.groupBy { it.epochDay } } }
    val year = monthIndex / 12
    val month = monthIndex % 12 + 1
    val cs = MaterialTheme.colorScheme

    fun shift(dir: Int) {
        if (weekly) {
            val nd = LocalDate.ofEpochDay(selDay).plusDays(7L * dir)
            selDay = nd.toEpochDay()
            val j = JalaliCalendar.fromLocalDate(nd)
            monthIndex = (j.year * 12 + j.month - 1).coerceIn(MIN_MONTH_INDEX, MAX_MONTH_INDEX)
        } else {
            monthIndex = (monthIndex + dir).coerceIn(MIN_MONTH_INDEX, MAX_MONTH_INDEX)
        }
    }

    Scaffold(topBar = {
        CenterAlignedTopAppBar(
            title = { Text("تقویم شمسی") },
            actions = {
                TextButton(onClick = {
                    monthIndex = tj.year * 12 + tj.month - 1
                    selDay = today.toEpochDay()
                }) { Text("امروز") }
                TextButton(onClick = { showOffset = true }) { Text("⚙") }
            }
        )
    }) { pad ->
        Column(
            Modifier
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TodayPanel(today, hijriOffset)

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { shift(-1) }) {
                            Text("›", fontSize = 26.sp)
                        }
                        Text(
                            JalaliCalendar.monthNames[month - 1] + " " + d(year),
                            style = MaterialTheme.typography.titleLarge,
                            color = cs.primary,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showPicker = true }
                                .padding(8.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        TextButton(onClick = { shift(1) }) {
                            Text("‹", fontSize = 26.sp)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                        FilterChip(selected = !weekly, onClick = { weekly = false }, label = { Text("ماهانه") })
                        FilterChip(selected = weekly, onClick = {
                            weekly = true
                            val j = JalaliCalendar.fromLocalDate(LocalDate.ofEpochDay(selDay))
                            monthIndex = j.year * 12 + j.month - 1
                        }, label = { Text("هفتگی") })
                    }
                    Row(Modifier.fillMaxWidth()) {
                        JalaliCalendar.weekDayNames.forEachIndexed { i, n ->
                            Text(
                                n.take(1).let { if (i == 3) "س" else it },
                                modifier = Modifier.weight(1f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (i == 6) cs.error else cs.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier.pointerInput(Unit) {
                            var acc = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { acc = 0f },
                                onDragEnd = {
                                    if (acc < -90f) shift(1)
                                    else if (acc > 90f) shift(-1)
                                },
                                onHorizontalDrag = { _, dx -> acc += dx }
                            )
                        }
                    ) {
                        if (weekly) {
                            AnimatedContent(
                                targetState = weekStartOf(selDay),
                                transitionSpec = {
                                    val fwd = targetState > initialState
                                    (slideInHorizontally { w -> if (fwd) -w else w } + fadeIn()) togetherWith
                                        (slideOutHorizontally { w -> if (fwd) w else -w } + fadeOut())
                                },
                                label = "week"
                            ) { ws ->
                                WeekStrip(ws, today, selected, byDay, hijriOffset) { selDay = it.toEpochDay() }
                            }
                        } else AnimatedContent(
                            targetState = monthIndex,
                            transitionSpec = {
                                val fwd = targetState > initialState
                                (slideInHorizontally { w -> if (fwd) -w else w } + fadeIn()) togetherWith
                                    (slideOutHorizontally { w -> if (fwd) w else -w } + fadeOut())
                            },
                            label = "month"
                        ) { idx ->
                            MonthGrid(idx, today, selected, byDay, hijriOffset) { selDay = it.toEpochDay() }
                        }
                    }
                }
            }

            DayPanel(
                selected, hijriOffset, byDay[selDay].orEmpty(),
                onAdd = { kind ->
                    editor = Entry(
                        kind = kind, epochDay = selDay, title = "",
                        color = CalendarPalette.defaultColor(kind), icon = CalendarPalette.defaultIcon(kind)
                    )
                },
                onEdit = { editor = it }
            )

            Text(
                "ساخته‌شده توسط MRNRMKH",
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant
            )
            Spacer(Modifier.height(LocalNavInset.current))
        }
    }

    if (showPicker) {
        MonthPicker(year, month, onPick = { y, m ->
            monthIndex = (y * 12 + m - 1).coerceIn(MIN_MONTH_INDEX, MAX_MONTH_INDEX)
            showPicker = false
        }, onDismiss = { showPicker = false })
    }
    if (showOffset) {
        AlertDialog(
            onDismissRequest = { showOffset = false },
            title = { Text("تنظیم تاریخ قمری") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "تاریخ قمری بر پایه تقویم ام‌القری محاسبه می‌شود و ممکن است با اعلام رسمی ایران " +
                            "۱ تا ۲ روز اختلاف داشته باشد. این عدد را تنظیم کنید تا مناسبت‌های مذهبی و تعطیلات قمری با تقویم رسمی هماهنگ شوند.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { hijriOffset = (hijriOffset - 1).coerceAtLeast(-2) }) { Text("−") }
                        Text(
                            (if (hijriOffset > 0) "+" else "") + PersianFormat.digits(hijriOffset.toString()) + " روز",
                            style = MaterialTheme.typography.titleMedium
                        )
                        TextButton(onClick = { hijriOffset = (hijriOffset + 1).coerceAtMost(2) }) { Text("+") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    store.save(store.load().copy(hijriOffset = hijriOffset))
                    showOffset = false
                }) { Text("ذخیره") }
            },
            dismissButton = { TextButton(onClick = { showOffset = false }) { Text("انصراف") } }
        )
    }
    editor?.let { EntryEditorHost(it) { editor = null } }
}

@Composable
private fun TodayPanel(today: LocalDate, hijriOffset: Int) {
    val jd = JalaliCalendar.fromLocalDate(today)
    val left = JalaliCalendar.monthLength(jd.year, jd.month) - jd.day
    val occ = Occasions.forDate(today, hijriOffset)
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(Occasions.fullJalaliText(today), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "ماه " + PersianFormat.monthName(jd) + " " + d(jd.year) + "  •  " +
                    (if (left == 0) "امروز آخرین روز ماه است" else d(left) + " روز تا پایان ماه"),
                style = MaterialTheme.typography.bodyMedium
            )
            if (occ.isEmpty()) {
                Text("مناسبتی برای امروز ثبت نشده است", style = MaterialTheme.typography.bodySmall)
            } else {
                occ.forEach {
                    Text(
                        "• " + it.title + if (it.holiday) " (تعطیل)" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (it.holiday) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthGrid(
    monthIndex: Int, today: LocalDate, selected: LocalDate,
    byDay: Map<Long, List<Entry>>, hijriOffset: Int, onSelect: (LocalDate) -> Unit
) {
    val y = monthIndex / 12
    val m = monthIndex % 12 + 1
    val first = JalaliCalendar.toLocalDate(y, m, 1)
    val startOffset = (first.dayOfWeek.value + 1) % 7
    val len = JalaliCalendar.monthLength(y, m)
    val holidays = remember(monthIndex, hijriOffset) {
        (1..len).map { Occasions.isHoliday(first.plusDays((it - 1).toLong()), hijriOffset) }
    }
    Column {
        for (r in 0 until 6) {
            Row(Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val day = r * 7 + c - startOffset + 1
                    if (day in 1..len) {
                        val date = first.plusDays((day - 1).toLong())
                        DayCell(
                            day, date == today, date == selected, holidays[day - 1],
                            byDay[date.toEpochDay()], onClick = { onSelect(date) }
                        )
                    } else {
                        Spacer(Modifier.weight(1f).height(54.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.DayCell(
    day: Int, isToday: Boolean, isSelected: Boolean, holiday: Boolean,
    es: List<Entry>?, onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ind = LocalAppExtras.current.indicator ?: cs.primary
    val onInd = if (ind.luminance() > 0.5f) Color(0xFF111118) else Color.White
    val dots = es.orEmpty().map { if (it.kind == Kind.ACTIVITY) Status.color(it.status) else it.color }.distinct().take(3)
    val marker = es.orEmpty().firstOrNull { it.kind == Kind.MARKER }
    Box(
        Modifier
            .weight(1f)
            .height(54.dp)
            .padding(2.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) cs.secondaryContainer else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (isToday) ind else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    d(day),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        isToday -> onInd
                        holiday -> cs.error
                        else -> cs.onSurface
                    }
                )
            }
            Row(
                Modifier.height(9.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                dots.forEach { Box(Modifier.size(5.dp).clip(CircleShape).background(Color(it))) }
            }
        }
        if (marker != null) {
            Text(marker.icon, fontSize = 9.sp, modifier = Modifier.align(Alignment.TopEnd).padding(2.dp))
        }
    }
}

@Composable
private fun DayPanel(
    date: LocalDate, hijriOffset: Int, entries: List<Entry>,
    onAdd: (Int) -> Unit, onEdit: (Entry) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val occ = Occasions.forDate(date, hijriOffset)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(Occasions.fullJalaliText(date), style = MaterialTheme.typography.titleMedium, color = cs.primary)
            Text("میلادی: " + Occasions.gregorianText(date), style = MaterialTheme.typography.bodyMedium)
            Text("قمری: " + Occasions.hijriText(date, hijriOffset), style = MaterialTheme.typography.bodyMedium)
            occ.forEach {
                Text(
                    "• " + it.title + if (it.holiday) " (تعطیل رسمی)" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (it.holiday) cs.error else cs.onSurface
                )
            }
            if (date.dayOfWeek == DayOfWeek.FRIDAY) {
                Text("• جمعه (تعطیل هفتگی)", style = MaterialTheme.typography.bodyMedium, color = cs.error)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onAdd(Kind.EVENT) }, Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) { Text("+ رویداد", maxLines = 1, softWrap = false, fontSize = 13.sp) }
                OutlinedButton(onClick = { onAdd(Kind.MARKER) }, Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) { Text("+ نشان", maxLines = 1, softWrap = false, fontSize = 13.sp) }
                OutlinedButton(onClick = { onAdd(Kind.ACTIVITY) }, Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) { Text("+ فعالیت", maxLines = 1, softWrap = false, fontSize = 13.sp) }
            }
            if (entries.isEmpty()) {
                Text("برای این روز چیزی ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            } else {
                entries.sortedBy { it.kind }.forEach { e -> EntryRow(e, onEdit = { onEdit(e) }) }
            }
        }
    }
}

@Composable
fun EntryRow(e: Entry, showDate: Boolean = false, onEdit: () -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(cs.surfaceVariant.copy(alpha = 0.45f))
            .clickable(onClick = onEdit)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier.size(38.dp).clip(CircleShape).background(Color(e.color).copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) { Text(e.icon.ifBlank { "•" }) }
        Column(Modifier.weight(1f)) {
            Text(e.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            if (e.desc.isNotBlank()) {
                Text(e.desc, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            Text(
                Kind.label(e.kind) +
                    (if (e.kind == Kind.EVENT && e.remind >= 0) "  🔔 " + Occasions.timeText(e.remind) else "") +
                    (if (showDate) "  •  " + Occasions.fullJalaliText(LocalDate.ofEpochDay(e.epochDay)) else ""),
                style = MaterialTheme.typography.labelSmall,
                color = Color(e.color)
            )
        }
        if (e.kind == Kind.ACTIVITY) {
            val sc = Color(Status.color(e.status))
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(sc.copy(alpha = 0.18f))
                    .clickable { CalendarRepo.upsert(ctx, e.copy(status = Status.next(e.status))) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) { Text(Status.label(e.status), color = sc, style = MaterialTheme.typography.labelMedium) }
        }
    }
}

@Composable
private fun MonthPicker(year: Int, month: Int, onPick: (Int, Int) -> Unit, onDismiss: () -> Unit) {
    var y by remember { mutableIntStateOf(year) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("انتخاب ماه و سال") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { y = (y - 1).coerceAtLeast(1300) }) { Text("−") }
                    Text(d(y), style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = { y = (y + 1).coerceAtMost(1599) }) { Text("+") }
                }
                for (r in 0 until 4) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (c in 0 until 3) {
                            val m = r * 3 + c + 1
                            FilterChip(
                                selected = y == year && m == month,
                                onClick = { onPick(y, m) },
                                label = { Text(JalaliCalendar.monthNames[m - 1], maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("بستن") } }
    )
}

/** ویرایشگر مشترک رویداد / نشان / فعالیت (افزودن، ویرایش، حذف). */
@Composable
fun EntryEditorHost(initial: Entry, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    var kind by remember { mutableIntStateOf(initial.kind) }
    var title by remember { mutableStateOf(initial.title) }
    var desc by remember { mutableStateOf(initial.desc) }
    var color by remember { mutableIntStateOf(initial.color) }
    var icon by remember { mutableStateOf(initial.icon) }
    var status by remember { mutableIntStateOf(initial.status) }
    var remind by remember { mutableIntStateOf(initial.remind) }
    val isNew = initial.id == 0L

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text((if (isNew) "افزودن " else "ویرایش ") + Kind.label(kind) + " — " + Occasions.fullJalaliText(LocalDate.ofEpochDay(initial.epochDay)), style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(Kind.EVENT, Kind.MARKER, Kind.ACTIVITY).forEach { k ->
                        FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(Kind.label(k)) })
                    }
                }
                OutlinedTextField(title, { title = it }, label = { Text("عنوان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(desc, { desc = it }, label = { Text("توضیحات (اختیاری)") }, modifier = Modifier.fillMaxWidth(), minLines = 2)

                Text("رنگ", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    CalendarPalette.colors.forEach { c ->
                        val sel = c == color
                        Box(
                            Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .border(if (sel) 3.dp else 0.5.dp, if (sel) cs.onSurface else Color.Gray, CircleShape)
                                .clickable { color = c }
                        )
                    }
                }
                Text("آیکون", style = MaterialTheme.typography.labelLarge)
                for (chunk in CalendarPalette.icons.chunked(6)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        chunk.forEach { ic ->
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (ic == icon) cs.secondaryContainer else Color.Transparent)
                                    .clickable { icon = ic },
                                contentAlignment = Alignment.Center
                            ) { Text(ic, fontSize = 20.sp) }
                        }
                    }
                }
                if (kind == Kind.ACTIVITY) {
                    Text("وضعیت", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(Status.DONE, Status.NOT_DONE, Status.PENDING).forEach { s ->
                            FilterChip(selected = status == s, onClick = { status = s }, label = { Text(Status.label(s), maxLines = 1) })
                        }
                    }
                }
                if (kind == Kind.EVENT) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("یادآور", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = remind >= 0, onCheckedChange = { on ->
                            remind = if (on) (if (remind < 0) 9 * 60 else remind) else -1
                            if (on && Build.VERSION.SDK_INT >= 33 &&
                                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        })
                    }
                    if (remind >= 0) {
                        OutlinedButton(onClick = {
                            TimePickerDialog(ctx, { _, h, m -> remind = h * 60 + m }, remind / 60, remind % 60, true).show()
                        }, modifier = Modifier.fillMaxWidth()) { Text("ساعت یادآور: " + Occasions.timeText(remind)) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = title.isNotBlank(), onClick = {
                CalendarRepo.upsert(
                    ctx,
                    initial.copy(
                        kind = kind, title = title.trim(), desc = desc.trim(), color = color,
                        icon = icon, status = if (kind == Kind.ACTIVITY) status else Status.PENDING,
                        remind = if (kind == Kind.EVENT) remind else -1
                    )
                )
                onClose()
            }) { Text("ذخیره") }
        },
        dismissButton = {
            Row {
                if (!isNew) {
                    TextButton(onClick = { CalendarRepo.delete(ctx, initial.id); onClose() }) {
                        Text("حذف", color = cs.error)
                    }
                }
                TextButton(onClick = onClose) { Text("انصراف") }
            }
        }
    )
}

private fun weekStartOf(epochDay: Long): Long {
    val d = LocalDate.ofEpochDay(epochDay)
    return d.minusDays(((d.dayOfWeek.value + 1) % 7).toLong()).toEpochDay()
}

@Composable
private fun WeekStrip(
    startEpoch: Long, today: LocalDate, selected: LocalDate,
    byDay: Map<Long, List<Entry>>, hijriOffset: Int, onSelect: (LocalDate) -> Unit
) {
    Row(Modifier.fillMaxWidth()) {
        for (i in 0 until 7) {
            val date = LocalDate.ofEpochDay(startEpoch + i)
            val jd = JalaliCalendar.fromLocalDate(date)
            DayCell(
                jd.day, date == today, date == selected,
                Occasions.isHoliday(date, hijriOffset), byDay[date.toEpochDay()]
            ) { onSelect(date) }
        }
    }
}
