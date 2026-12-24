package com.example.persianclock

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.layer.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class NavItem(val label: String, val icon: ImageVector)

/**
 * نوار ناوبری شناور شیشه‌ای.
 * محتوای پشت نوار در یک GraphicsLayer ضبط می‌شود (backdrop)، سپس یک نسخه‌ی بلورشده‌ی آن
 * داخل کپسول رسم می‌شود. بلور واقعی از اندروید ۱۲ (API 31) به بالا کار می‌کند؛
 * در نسخه‌های پایین‌تر شیشه فقط کدر‌تر و بدون بلور است.
 */
@Composable
fun GlassNavBar(
    items: List<NavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    backdrop: GraphicsLayer,
    modifier: Modifier = Modifier
) {
    val ex = LocalAppExtras.current
    val dark = ex.dark
    val shape = RoundedCornerShape(50)
    val blurOk = Build.VERSION.SDK_INT >= 31 && ex.glassBlur
    val blurLayer = rememberGraphicsLayer()
    SideEffect { blurLayer.renderEffect = BlurEffect(36f, 36f, TileMode.Clamp) }
    var origin by remember { mutableStateOf(Offset.Zero) }

    val tint = ex.navTint.copy(alpha = if (blurOk) (if (dark) 0.50f else 0.55f) else 0.92f)
    val sheen = Brush.verticalGradient(listOf(Color.White.copy(alpha = if (dark) 0.10f else 0.38f), Color.Transparent))
    val rim = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = if (dark) 0.38f else 0.95f), Color.White.copy(alpha = if (dark) 0.06f else 0.28f))
    )

    Box(
        modifier
            .fillMaxWidth()
            .height(70.dp)
            .shadow(
                18.dp, shape,
                ambientColor = Color.Black.copy(alpha = 0.10f),
                spotColor = Color.Black.copy(alpha = 0.20f)
            )
            .clip(shape)
            .onGloballyPositioned { origin = it.positionInRoot() }
            .drawBehind {
                if (blurOk) {
                    blurLayer.record {
                        translate(-origin.x, -origin.y) { drawLayer(backdrop) }
                    }
                    drawLayer(blurLayer)
                }
            }
            .background(tint)
            .background(sheen)
            .border(1.dp, rim, shape)
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { i, item ->
                NavItemView(item, i == selected, { onSelect(i) }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun NavItemView(item: NavItem, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    val pill by animateFloatAsState(
        if (selected) 1f else 0f,
        spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow), label = "navPill"
    )
    val ex = LocalAppExtras.current
    val sel = ex.indicator ?: cs.primary
    val color = lerp(ex.icon ?: cs.onSurfaceVariant, sel, pill)
    Box(
        modifier
            .fillMaxHeight()
            .padding(vertical = 6.dp, horizontal = 2.dp)
            .pressable(onClick)
            .semantics {
                contentDescription = item.label
                role = Role.Tab
                this.selected = selected
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = pill
                    scaleX = 0.82f + 0.18f * pill
                    scaleY = 0.82f + 0.18f * pill
                }
                .clip(RoundedCornerShape(50))
                .background(sel.copy(alpha = 0.16f))
                .border(1.dp, sel.copy(alpha = 0.28f), RoundedCornerShape(50))
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(
                item.icon, contentDescription = null, tint = color,
                modifier = Modifier.size(22.dp).graphicsLayer { translationY = -2.dp.toPx() * pill }
            )
            Text(
                item.label, color = color, fontSize = 10.sp, maxLines = 1,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}
