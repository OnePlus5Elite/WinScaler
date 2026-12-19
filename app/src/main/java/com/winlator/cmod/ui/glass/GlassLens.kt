package com.winlator.cmod.ui.glass

import android.provider.Settings
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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

@Composable
fun <T> GlassSegmentedLensRow(
    segments: List<GlassSegment<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
) {
    if (segments.isEmpty()) return
    if (!GlassPrefs.enabled()) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically) {
            segments.forEach { seg ->
                val sel = seg.value == selected
                Text(
                    seg.label,
                    modifier = Modifier
                        .clip(RoundedCornerShape(GlassTokens.chipRadius))
                        .clickable { onSelect(seg.value) }
                        .background(if (sel) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                    color = if (sel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
        return
    }
    val anim = rememberAnimatorScaleEnabled()
    val density = LocalDensity.current
    val positions = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
    val selectedIndex = segments.indexOfFirst { it.value == selected }.coerceAtLeast(0)
    val target = positions[selectedIndex]
    val targetX = with(density) { (target?.first ?: 0f).toDp() }
    val targetW = with(density) { (target?.second ?: 0f).toDp() }
    val posSpec = if (anim) spring<androidx.compose.ui.unit.Dp>(dampingRatio = 0.65f, stiffness = 350f) else snap()
    val scaleSpec = if (anim) spring<Float>(dampingRatio = 0.65f, stiffness = 320f) else snap()
    val x by animateDpAsState(targetX, animationSpec = posSpec, label = "segX")
    val w by animateDpAsState(targetW, animationSpec = posSpec, label = "segW")
    val moving = anim && (x != targetX)
    val scale by animateFloatAsState(if (moving) 1.08f else 1f, animationSpec = scaleSpec, label = "segScale")

    Box(modifier) {
        if (target != null && targetW > 0.dp) {
            val shape = RoundedCornerShape(GlassTokens.chipRadius)
            Box(
                Modifier
                    .offset(x = x, y = 0.dp)
                    .width(w)
                    .height(36.dp)
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .clip(shape)
                    .background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.34f), accent.copy(alpha = 0.24f), Color.White.copy(alpha = 0.12f))))
                    .border(1.dp, Color.White.copy(alpha = if (moving) 0.82f else 0.55f), shape)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            segments.forEachIndexed { index, seg ->
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val pScale by animateFloatAsState(if (pressed) 1.12f else 1f, animationSpec = scaleSpec, label = "segP")
                val sel = index == selectedIndex
                Box(
                    Modifier
                        .onGloballyPositioned { c -> positions[index] = c.positionInParent().x to c.size.width.toFloat() }
                        .clickable(interactionSource = interaction, indication = null) { onSelect(seg.value) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .graphicsLayer { if (sel) { scaleX = pScale; scaleY = pScale } },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        seg.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                        color = if (sel) Color.White else Color.White.copy(alpha = 0.82f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
