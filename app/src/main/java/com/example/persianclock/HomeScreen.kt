package com.example.persianclock

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZonedDateTime

private fun relDay(n: Int) = when (n) {
    0 -> "امروز"
    1 -> "فردا"
    else -> faNum(n) + " روز دیگر"
}

private class UpcomingItem(val offset: Int, val title: String, val holiday: Boolean, val isEvent: Boolean)

@Composable
fun HomeScreen(store: SettingsStore, onCalendar: () -> Unit, onActivities: () -> Unit, onMarkers: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val hijriOffset = remember { store.load().hijriOffset }
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = ZonedDateTime.now()
            delay((60 - now.second) * 1000L)
        }
    }
    val today = now.toLocalDate()
    val jd = JalaliCalendar.fromLocalDate(today)
    val byDay by remember { derivedStateOf { CalendarRepo.entries.groupBy { it.epochDay } } }
    var editor by remember { mutableStateOf<Entry?>(null) }

    val occasions = remember(today, hijriOffset) {
        (0..45).flatMap { off ->
            Occasions.forDate(today.plusDays(off.toLong()), hijriOffset).map { UpcomingItem(off, it.title, it.holiday, false) }
        }
    }
    val events = (0..45).flatMap { off ->
        byDay[today.plusDays(off.toLong()).toEpochDay()].orEmpty()
            .filter { it.kind == Kind.EVENT }
            .map { UpcomingItem(off, it.icon + " " + it.title, false, true) }
    }
    val upcoming = (occasions + events).sortedBy { it.offset }.take(7)
    val todays = byDay[today.toEpochDay()].orEmpty()
    val acts = todays.filter { it.kind == Kind.ACTIVITY }
    val actsDone = acts.count { it.status == Status.DONE }

    Box(Modifier.fillMaxSize().background(cs.background)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            HeroCard(now, jd, today, hijriOffset, ThemeState.config, LocalAppExtras.current.themeHero)

            CollapsibleCard("برنامه‌های امروز") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    MiniStat("رویداد", faNum(todays.count { it.kind == Kind.EVENT }))
                    MiniStat("فعالیت", if (acts.isEmpty()) "۰" else faNum(actsDone) + "/" + faNum(acts.size))
                    MiniStat("نشان", faNum(todays.count { it.kind == Kind.MARKER }))
                }
                if (acts.isNotEmpty()) {
                    LinearProgressIndicator(progress = { actsDone.toFloat() / acts.size }, modifier = Modifier.fillMaxWidth())
                }
                if (todays.isEmpty()) {
                    Text("برای امروز چیزی ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                } else {
                    todays.sortedBy { it.kind }.take(5).forEach { e -> EntryRow(e, onEdit = { editor = e }) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(Kind.EVENT, Kind.MARKER, Kind.ACTIVITY).forEach { k ->
                        OutlinedButton(
                            onClick = {
                                editor = Entry(
                                    kind = k, epochDay = today.toEpochDay(), title = "",
                                    color = CalendarPalette.defaultColor(k), icon = CalendarPalette.defaultIcon(k)
                                )
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) { Text("+ " + Kind.label(k), maxLines = 1, softWrap = false, fontSize = 13.sp) }
                    }
                }
            }

            CollapsibleCard("مناسبت‌ها و رویدادهای نزدیک") {
                if (upcoming.isEmpty()) {
                    Text("در ۴۵ روز آینده مناسبتی نیست.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
                upcoming.forEach { u ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            u.title + if (u.holiday) " (تعطیل)" else "",
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (u.holiday) cs.error else cs.onSurface
                        )
                        Text(relDay(u.offset), style = MaterialTheme.typography.labelMedium, color = cs.primary)
                    }
                }
                OutlinedButton(onClick = onCalendar, modifier = Modifier.fillMaxWidth()) { Text("باز کردن تقویم") }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickCard("فعالیت‌ها", "پیگیری کارهای روزانه", RIcons.CheckCircle, onActivities, Modifier.weight(1f))
                QuickCard("نشان‌ها", "روزهای نشان‌دار", RIcons.Bookmark, onMarkers, Modifier.weight(1f))
            }

            Text(
                "روزنگار  •  ساخته‌شده توسط MRNRMKH",
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant
            )
            Spacer(Modifier.height(LocalNavInset.current))
        }
    }
    editor?.let { EntryEditorHost(it) { editor = null } }
}

@Composable
fun HeroCard(
    now: ZonedDateTime, jd: JalaliDate, today: LocalDate, hijriOffset: Int,
    cfg: ThemeConfig, themeHero: List<Color>
) {
    val cs = MaterialTheme.colorScheme
    val dark = LocalAppExtras.current.dark
    val shape = RoundedCornerShape(30.dp)
    val colors = heroColors(cfg, themeHero)
    val alpha = cfg.heroAlpha.coerceIn(0, 255) / 255f
    val (dateC, clockC, weekC) = heroTextColors(cfg, colors, cs.onSurface)

    val base = Modifier.fillMaxWidth().clip(shape)
    val styled: Modifier = when (cfg.heroStyle) {
        1 -> base
            .background(colors.first().copy(alpha = alpha))
            .drawBehind {
                drawCircle(Color.White.copy(alpha = 0.10f), size.minDimension * 0.55f, Offset(size.width * 0.9f, size.height * 0.08f))
                drawCircle(Color.White.copy(alpha = 0.07f), size.minDimension * 0.38f, Offset(size.width * 0.05f, size.height))
            }
        2 -> base
            .background(cs.surface)
            .drawBehind {
                drawCircle(colors[0].copy(alpha = 0.55f), size.minDimension * 0.60f, Offset(size.width * 0.15f, size.height * 0.20f))
                drawCircle(colors[1].copy(alpha = 0.50f), size.minDimension * 0.55f, Offset(size.width * 0.85f, size.height * 0.35f))
                drawCircle(colors.last().copy(alpha = 0.45f), size.minDimension * 0.50f, Offset(size.width * 0.50f, size.height))
            }
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = if (dark) 0.10f else 0.30f), Color.White.copy(alpha = 0.04f))))
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.7f), Color.White.copy(alpha = 0.12f))), shape)
        else -> base
            .background(Brush.linearGradient(colors.map { it.copy(alpha = alpha) }))
            .drawBehind {
                drawCircle(Color.White.copy(alpha = 0.10f), size.minDimension * 0.55f, Offset(size.width * 0.9f, size.height * 0.08f))
                drawCircle(Color.White.copy(alpha = 0.07f), size.minDimension * 0.38f, Offset(size.width * 0.05f, size.height))
            }
    }

    Box(styled.padding(22.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clip(RoundedCornerShape(50)).background(weekC.copy(alpha = 0.18f)).padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Text(JalaliCalendar.weekdayName(today), color = weekC, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                }
                Text(PersianFormat.time(now, true), color = clockC, fontSize = 30.sp, fontWeight = FontWeight.Light)
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(faNum(jd.day), color = dateC, fontSize = 84.sp, fontWeight = FontWeight.Bold, lineHeight = 90.sp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.padding(bottom = 12.dp)) {
                    Text(PersianFormat.monthName(jd), color = dateC, fontSize = 30.sp, fontWeight = FontWeight.SemiBold)
                    Text(faNum(jd.year), color = dateC.copy(alpha = 0.85f), fontSize = 20.sp)
                }
            }
            Text(
                Occasions.gregorianText(today) + "   •   " + Occasions.hijriText(today, hijriOffset),
                color = dateC.copy(alpha = 0.82f), fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun QuickCard(title: String, sub: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    Card(modifier.pressable(onClick)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(cs.primaryContainer), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = LocalAppExtras.current.icon ?: cs.primary, modifier = Modifier.size(22.dp))
            }
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
    }
}
