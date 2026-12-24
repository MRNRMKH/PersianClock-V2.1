package com.example.persianclock

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import java.time.LocalDate

/** فضای خالی پایین صفحه‌ها تا زیر نوار شناور نروند. */
val LocalNavInset = compositionLocalOf<Dp> { 0.dp }

fun faNum(n: Int): String = PersianFormat.digits(n.toString())

/** افکت لمس: دکمه هنگام فشردن کمی کوچک می‌شود. */
fun Modifier.pressable(onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.94f else 1f, label = "press")
    this.scale(s).clickable(interactionSource = src, indication = null, onClick = onClick)
}

/** کارت قابل باز و بسته شدن با انیمیشن. */
@Composable
fun CollapsibleCard(title: String, initiallyExpanded: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable { mutableStateOf(initiallyExpanded) }
    Card(Modifier.fillMaxWidth().animateContentSize()) {
        Column(Modifier.padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth().pressable { open = !open },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Icon(
                    if (open) RIcons.ChevronUp else RIcons.ChevronDown, contentDescription = null,
                    tint = LocalAppExtras.current.icon ?: MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp)
                )
            }
            AnimatedVisibility(open) {
                Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
            }
        }
    }
}

/** انتخاب تاریخ شمسی (سال، ماه، روز) برای رویداد و یادآور جدید. */
@Composable
fun JalaliDatePickerDialog(initial: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val j0 = remember { JalaliCalendar.fromLocalDate(initial) }
    var y by remember { mutableStateOf(j0.year) }
    var m by remember { mutableStateOf(j0.month) }
    var dd by remember { mutableStateOf(j0.day) }
    val len = JalaliCalendar.monthLength(y, m)
    val day = dd.coerceAtMost(len)
    val cs = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("انتخاب تاریخ") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { y = (y - 1).coerceAtLeast(1300) }) { Text("−") }
                    Text(faNum(y), style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = { y = (y + 1).coerceAtMost(1599) }) { Text("+") }
                }
                for (r in 0 until 4) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (c in 0 until 3) {
                            val mm = r * 3 + c + 1
                            FilterChip(
                                selected = m == mm, onClick = { m = mm },
                                label = { Text(JalaliCalendar.monthNames[mm - 1], maxLines = 1, textAlign = TextAlign.Center) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                for (r in 0 until 5) {
                    Row(Modifier.fillMaxWidth()) {
                        for (c in 0 until 7) {
                            val n = r * 7 + c + 1
                            if (n <= len) {
                                Box(
                                    Modifier.weight(1f).height(36.dp).padding(2.dp).clip(CircleShape)
                                        .background(if (n == day) cs.primary else Color.Transparent)
                                        .clickable { dd = n },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(faNum(n), color = if (n == day) cs.onPrimary else cs.onSurface, style = MaterialTheme.typography.bodySmall)
                                }
                            } else {
                                Box(Modifier.weight(1f).height(36.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onPick(JalaliCalendar.toLocalDate(y, m, day)) }) { Text("تأیید") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

/** تاریخ امروز؛ با بازگشت به برنامه (مثلاً بعد از نیمه‌شب) تازه می‌شود. */
@Composable
fun rememberToday(): LocalDate {
    var today by remember { mutableStateOf(LocalDate.now()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { today = LocalDate.now() }
    return today
}
