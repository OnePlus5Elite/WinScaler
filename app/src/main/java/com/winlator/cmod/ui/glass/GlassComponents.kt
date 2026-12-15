package com.winlator.cmod.ui.glass

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A screen header over the same fade that Settings uses, instead of a solid bar with a hard edge. */
@Composable
fun GlassHeaderSurface(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier.fillMaxWidth()) {
        GlassHeaderScrim(Modifier.matchParentSize())
        content()
    }
}

/** Kept for call sites: header stays transparent, content fades by alpha at the edges instead. */
@Composable
fun GlassHeaderScrim(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(GlassTokens.headerScrimHeight))
}

/** Fades content to transparent at edges (no color overlay). */
fun Modifier.contentFadeEdges(
    top: Dp = 0.dp,
    bottom: Dp = 0.dp,
    start: Dp = 0.dp,
    end: Dp = 0.dp
): Modifier = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
    drawContent()
    if (top.value > 0f) {
        val h = top.toPx().coerceAtMost(size.height)
        drawRect(Brush.verticalGradient(0f to Color.Transparent, 1f to Color.Black, startY = 0f, endY = h), blendMode = BlendMode.DstIn)
    }
    if (bottom.value > 0f) {
        val h = bottom.toPx().coerceAtMost(size.height)
        drawRect(Brush.verticalGradient(0f to Color.Black, 1f to Color.Transparent, startY = size.height - h, endY = size.height), blendMode = BlendMode.DstIn)
    }
    if (start.value > 0f) {
        val w = start.toPx().coerceAtMost(size.width)
        drawRect(Brush.horizontalGradient(0f to Color.Transparent, 1f to Color.Black, startX = 0f, endX = w), blendMode = BlendMode.DstIn)
    }
    if (end.value > 0f) {
        val w = end.toPx().coerceAtMost(size.width)
        drawRect(Brush.horizontalGradient(0f to Color.Black, 1f to Color.Transparent, startX = size.width - w, endX = size.width), blendMode = BlendMode.DstIn)
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(GlassTokens.cardRadius),
    enabled: Boolean = GlassPrefs.enabled(),
    strong: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    GlassSurface(
        modifier = modifier,
        shape = shape,
        enabled = enabled,
        strong = strong,
        flat = true,
        onClick = onClick
    ) {
        Box(Modifier.padding(0.dp)) { content() }
    }
}

/** A settings card: a glass plate, or the plain themed card when Liquid Glass is off. */
@Composable
fun GlassPreferenceCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    if (GlassPrefs.enabled()) {
        GlassSurface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            strong = false,
            flat = true,
            tint = GlassTokens.flatCardTint,
            fillAlphaOverride = GlassTokens.flatCardFillAlpha,
            onClick = onClick
        ) { content() }
    } else {
        val border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        if (onClick != null) {
            Surface(
                onClick = onClick,
                modifier = modifier.fillMaxWidth(),
                shape = shape,
                color = MaterialTheme.colorScheme.surface,
                border = border
            ) { content() }
        } else {
            Surface(
                modifier = modifier.fillMaxWidth(),
                shape = shape,
                color = MaterialTheme.colorScheme.surface,
                border = border
            ) { content() }
        }
    }
}

/** A 38-40 dp square behind a row's icon: one light glass plate in every settings card. */
@Composable
fun GlassIconPlate(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    content: @Composable () -> Unit
) {
    if (GlassPrefs.enabled()) {
        GlassSurface(
            modifier = modifier,
            shape = shape,
            strong = false,
            flat = true,
            tint = Color.White,
            backdrop = false,
            fillAlphaOverride = GlassTokens.plateFillAlpha
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
        }
    } else {
        Surface(modifier, shape = shape, color = MaterialTheme.colorScheme.surfaceVariant) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
        }
    }
}

enum class GlassButtonStyle { Accent, Neutral, Danger }

@Composable
fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = GlassPrefs.enabled(),
    shape: Shape = RoundedCornerShape(GlassTokens.smallRadius),
    strong: Boolean = true,
    style: GlassButtonStyle? = null,
    content: @Composable RowScope.() -> Unit
) {
    val resolved = style ?: if (strong) GlassButtonStyle.Accent else GlassButtonStyle.Neutral
    val tint = when (resolved) {
        GlassButtonStyle.Accent -> GlassTokens.tintA.copy(alpha = 0.30f)
        GlassButtonStyle.Neutral -> Color.White.copy(alpha = 0.12f)
        GlassButtonStyle.Danger -> GlassTokens.danger.copy(alpha = 0.30f)
    }
    GlassSurface(
        modifier = modifier,
        shape = shape,
        enabled = enabled,
        strong = resolved != GlassButtonStyle.Neutral,
        tint = tint,
        fillAlphaOverride = if (resolved == GlassButtonStyle.Neutral) 0.14f else null,
        onClick = onClick
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = GlassPrefs.enabled(),
    onLongClick: (() -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    /** Over a game's artwork: keep the glass rim but let the picture tint the plate itself. */
    onArtwork: Boolean = false
) {
    val shape = RoundedCornerShape(GlassTokens.chipRadius)
    val chipModifier = if (onLongClick != null) {
        modifier.combinedClickable(enabled = enabled, onClick = onClick, onLongClick = onLongClick)
    } else modifier
    GlassSurface(
        modifier = chipModifier,
        shape = shape,
        enabled = enabled,
        strong = selected && !onArtwork,
        tint = when {
            !onArtwork -> Color.White
            selected -> Color.White
            else -> Color.Black
        },
        backdrop = !onArtwork,
        fillAlphaOverride = if (onArtwork) (if (selected) 0.84f else 0.34f) else null,
        onClick = if (onLongClick == null) onClick else null
    ) {
        Row(
            Modifier.padding(horizontal = 15.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Box(Modifier.size(4.dp))
            }
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = if (onArtwork && selected) Color(0xFF111215)
                        else Color.White.copy(alpha = if (selected) 1f else 0.82f),
                maxLines = 1
            )
        }
    }
}

@Composable
fun GlassFab(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    enabled: Boolean = GlassPrefs.enabled(),
    tint: Color = MaterialTheme.colorScheme.primary
) {
    GlassSurface(
        modifier = modifier.size(size),
        shape = CircleShape,
        enabled = enabled,
        strong = true,
        tint = tint.copy(alpha = 0.28f),
        innerShadow = false,
        onClick = onClick
    ) {
        Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(24.dp))
        }
    }
}
