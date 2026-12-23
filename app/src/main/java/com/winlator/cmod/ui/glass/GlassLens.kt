package com.winlator.cmod.ui.glass

import android.provider.Settings
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun rememberAnimatorScaleEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
}

data class GlassSegment<T>(val value: T, val label: String)

/**
 * GameHub 7.0.1 tab/chip strip: dark graphite chips with an #1F1F1F active plate, a short
 * #D2FF30 accent bar along its bottom edge and accent text. The plate slides between selections.
 */
@Composable
fun <T> GlassSegmentedLensRow(
    segments: List<GlassSegment<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
) {
    if (segments.isEmpty()) return
    val anim = rememberAnimatorScaleEnabled()
    val density = LocalDensity.current
    val positions = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
    val selectedIndex = segments.indexOfFirst { it.value == selected }.coerceAtLeast(0)
    val target = positions[selectedIndex]
    val targetX = with(density) { (target?.first ?: 0f).toDp() }
    val targetW = with(density) { (target?.second ?: 0f).toDp() }
    val posSpec = if (anim) spring<androidx.compose.ui.unit.Dp>(dampingRatio = 0.65f, stiffness = 350f) else snap()
    val x by animateDpAsState(targetX, animationSpec = posSpec, label = "segX")
    val w by animateDpAsState(targetW, animationSpec = posSpec, label = "segW")
    val shape = RoundedCornerShape(GlassTokens.chipRadius)

    Box(modifier) {
        if (target != null && targetW > 0.dp) {
            Box(
                Modifier
                    .offset(x = x, y = 0.dp)
                    .width(w)
                    .height(36.dp)
                    .clip(shape)
                    .background(Color(0xFF1F1F1F))
                    .border(1.dp, GlassTokens.cardBorder, shape)
            ) {
                Box(
                    Modifier.align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp, vertical = 3.dp)
                        .fillMaxWidth()
                        .height(2.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(accent)
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            segments.forEachIndexed { index, seg ->
                val sel = index == selectedIndex
                Box(
                    Modifier
                        .onGloballyPositioned { c -> positions[index] = c.positionInParent().x to c.size.width.toFloat() }
                        .clickable { onSelect(seg.value) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        seg.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                        color = if (sel) accent else Color(0xFFA1A1A6),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
