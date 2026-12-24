package com.example.persianclock

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarkersScreen(onBack: (() -> Unit)? = null) {
    var query by rememberSaveable { mutableStateOf("") }
    var colorFilter by rememberSaveable { mutableStateOf(0) }   // 0 = همه
    var iconFilter by rememberSaveable { mutableStateOf("") }
    var editor by remember { mutableStateOf<Entry?>(null) }
    val cs = MaterialTheme.colorScheme

    val all = CalendarRepo.entries.filter { it.kind == Kind.MARKER }
    val q = query.trim()
    val list = all
        .filter { colorFilter == 0 || it.color == colorFilter }
        .filter { iconFilter.isEmpty() || it.icon == iconFilter }
        .filter { q.isEmpty() || it.title.contains(q) || it.desc.contains(q) }
        .sortedByDescending { it.epochDay }
    val days = all.map { it.epochDay }.distinct().size

    Scaffold(topBar = { CenterAlignedTopAppBar(
        title = { Text("روزهای نشان‌دار") },
        navigationIcon = { if (onBack != null) TextButton(onClick = onBack) { Text("بازگشت") } }
    ) }) { pad ->
        LazyColumn(
            Modifier.padding(pad).padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            PersianFormat.digits(all.size.toString()) + " نشان روی " +
                                PersianFormat.digits(days.toString()) + " روز",
                            style = MaterialTheme.typography.titleMedium, color = cs.primary
                        )
                        OutlinedTextField(
                            query, { query = it }, singleLine = true,
                            label = { Text("جست‌وجو بر اساس عنوان") }, modifier = Modifier.fillMaxWidth()
                        )
                        Text("رنگ", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            FilterChip(selected = colorFilter == 0, onClick = { colorFilter = 0 }, label = { Text("همه") })
                            CalendarPalette.colors.forEach { c ->
                                val sel = colorFilter == c
                                Box(
                                    Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(c))
                                        .border(if (sel) 3.dp else 0.5.dp, if (sel) cs.onSurface else Color.Gray, CircleShape)
                                        .clickable { colorFilter = if (sel) 0 else c }
                                )
                            }
                        }
                        Text("نوع نشان (آیکون)", style = MaterialTheme.typography.labelLarge)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = iconFilter.isEmpty(), onClick = { iconFilter = "" }, label = { Text("همه") })
                            CalendarPalette.icons.forEach { ic ->
                                Box(
                                    Modifier
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (iconFilter == ic) cs.secondaryContainer else Color.Transparent)
                                        .clickable { iconFilter = if (iconFilter == ic) "" else ic }
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) { Text(ic, fontSize = 18.sp) }
                            }
                        }
                    }
                }
            }
            if (list.isEmpty()) {
                item {
                    Text(
                        if (all.isEmpty()) "هنوز نشانی ثبت نشده. در تب «تقویم» یک روز را انتخاب کنید و «+ نشان» را بزنید."
                        else "نشانی با این فیلترها پیدا نشد.",
                        style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            }
            items(list, key = { it.id }) { e -> EntryRow(e, showDate = true, onEdit = { editor = e }) }
            item { Text("ساخته‌شده توسط MRNRMKH", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp)) }
            item { Spacer(Modifier.height(LocalNavInset.current)) }
        }
    }
    editor?.let { EntryEditorHost(it) { editor = null } }
}
