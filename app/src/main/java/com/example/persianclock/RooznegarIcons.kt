package com.example.persianclock

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * آیکون‌های وکتوری هم‌سبک Lucide: شبکه ۲۴×۲۴، ضخامت خط ۲، سر و اتصال گرد.
 * همه با یک تابع ساخته می‌شوند تا ضخامت و سبک دقیقاً یکسان بماند.
 */
object RIcons {
    private const val FRAME = "M5 4h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z"

    private fun icon(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            paths.forEach { d ->
                addPath(
                    pathData = addPathNodes(d),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round
                )
            }
        }.build()

    private fun gear(): String {
        val sb = StringBuilder()
        val teeth = 8
        val rIn = 7.2
        val rOut = 9.8
        val hb = 0.21
        val ht = 0.12
        fun pt(r: Double, a: Double) =
            String.format(Locale.ROOT, "%.2f %.2f", 12 + r * cos(a), 12 + r * sin(a))
        for (k in 0 until teeth) {
            val a = 2 * PI * k / teeth
            sb.append(if (k == 0) "M" else "L").append(pt(rIn, a - hb))
            sb.append("L").append(pt(rOut, a - ht))
            sb.append("L").append(pt(rOut, a + ht))
            sb.append("L").append(pt(rIn, a + hb))
        }
        sb.append("z")
        return sb.toString()
    }

    val Home by lazy { icon("home", "m3 9 9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z", "M9 22V12h6v10") }

    val Calendar by lazy {
        icon(
            "calendar", FRAME, "M16 2v4", "M8 2v4", "M3 10h18",
            "M8 14h.01", "M12 14h.01", "M16 14h.01", "M8 18h.01", "M12 18h.01", "M16 18h.01"
        )
    }

    val Events by lazy {
        icon("events", FRAME, "M16 2v4", "M8 2v4", "M3 10h18", "M14 16a2 2 0 1 1-4 0 2 2 0 0 1 4 0z")
    }

    val Bell by lazy {
        icon("bell", "M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9", "M10.3 21a1.94 1.94 0 0 0 3.4 0")
    }

    val Settings by lazy { icon("settings", gear(), "M15 12a3 3 0 1 1-6 0 3 3 0 0 1 6 0z") }

    val ChevronDown by lazy { icon("chevron-down", "m6 9 6 6 6-6") }
    val ChevronUp by lazy { icon("chevron-up", "m18 15-6-6-6 6") }
    val CheckCircle by lazy { icon("circle-check", "M22 11.08V12a10 10 0 1 1-5.93-9.14", "m9 11 3 3L22 4") }
    val Bookmark by lazy { icon("bookmark", "m19 21-7-4-7 4V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v16z") }
    val Plus by lazy { icon("plus", "M5 12h14", "M12 5v14") }
}
