package com.example.persianclock

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import java.util.Locale

private fun hexOf(argb: Int): String = String.format(Locale.ROOT, "%06X", argb and 0xFFFFFF)

/** انتخابگر رنگ: جعبه‌ی اشباع/روشنی + نوار طیف رنگ + کد هگز. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorPickerDialog(title: String, initial: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val start = remember {
        FloatArray(3).also { android.graphics.Color.colorToHSV(if (initial == 0) 0xFF3F3A9E.toInt() else initial, it) }
    }
    var h by remember { mutableStateOf(start[0]) }
    var s by remember { mutableStateOf(start[1]) }
    var v by remember { mutableStateOf(start[2]) }
    fun argb(): Int = android.graphics.Color.HSVToColor(floatArrayOf(h, s, v))
    var hex by remember { mutableStateOf(hexOf(argb())) }
    val rainbow = remember { (0..6).map { Color(android.graphics.Color.HSVToColor(floatArrayOf(it * 60f, 1f, 1f))) } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .pointerInput(Unit) {
                                detectTapGestures { o ->
                                    s = (o.x / size.width).coerceIn(0f, 1f)
                                    v = 1f - (o.y / size.height).coerceIn(0f, 1f)
                                    hex = hexOf(argb())
                                }
                            }
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    s = (change.position.x / size.width).coerceIn(0f, 1f)
                                    v = 1f - (change.position.y / size.height).coerceIn(0f, 1f)
                                    hex = hexOf(argb())
                                }
                            }
                            .drawBehind {
                                val pure = Color(android.graphics.Color.HSVToColor(floatArrayOf(h, 1f, 1f)))
                                drawRect(Brush.horizontalGradient(listOf(Color.White, pure)))
                                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                                drawCircle(
                                    Color.White, 11.dp.toPx(),
                                    Offset(s * size.width, (1f - v) * size.height),
                                    style = Stroke(3.dp.toPx())
                                )
                            }
                    )
                    Box(Modifier.fillMaxWidth().height(36.dp), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp))
                                .background(Brush.horizontalGradient(rainbow))
                        )
                        Slider(
                            value = h / 360f,
                            onValueChange = { h = it * 360f; hex = hexOf(argb()) },
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.Transparent,
                                inactiveTrackColor = Color.Transparent
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).background(Color(argb()))
                                .border(1.dp, Color.Gray.copy(alpha = 0.5f), CircleShape)
                        )
                        OutlinedTextField(
                            value = hex,
                            onValueChange = { t ->
                                val clean = t.uppercase().filter { it in "0123456789ABCDEF" }.take(6)
                                hex = clean
                                if (clean.length == 6) {
                                    val a = FloatArray(3)
                                    android.graphics.Color.colorToHSV(android.graphics.Color.parseColor("#$clean"), a)
                                    h = a[0]; s = a[1]; v = a[2]
                                }
                            },
                            prefix = { Text("#") },
                            singleLine = true,
                            label = { Text("کد رنگ") },
                            modifier = Modifier.width(150.dp)
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onPick(argb()) }) { Text("تأیید") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

/** ردیف رنگ‌های آماده. */
@Composable
fun SwatchRow(colors: List<Color>, selected: Color?, onPick: (Color) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        colors.forEach { c ->
            val sel = c == selected
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(c)
                    .border(if (sel) 3.dp else 1.dp, if (sel) Color.White else Color.Gray.copy(alpha = 0.5f), CircleShape)
                    .clickable { onPick(c) }
            )
        }
    }
}
