package com.winlator.cmod.ui.glass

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
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A screen header on the fixed black canvas, with no fade or scrim. */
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

/** Kept for call sites: the fixed header has no fade or scrim. */
@Composable
fun GlassHeaderScrim(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(GlassTokens.headerScrimHeight))
}

/**
 * Edge fade disabled: Offscreen+DstIn masks caused stale/strip artifacts on some screens.
 * Keep API as a no-op so callers stay safe; screens use spacing/hairlines instead.
 */
fun Modifier.contentFadeEdges(
    @Suppress("UNUSED_PARAMETER") top: Dp = 0.dp,
    @Suppress("UNUSED_PARAMETER") bottom: Dp = 0.dp,
    @Suppress("UNUSED_PARAMETER") start: Dp = 0.dp,
    @Suppress("UNUSED_PARAMETER") end: Dp = 0.dp
): Modifier = this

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

/** A settings card: a solid GameHub surface1 plate. */
@Composable
fun GlassPreferenceCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(GlassTokens.cardRadius),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        flat = true,
        tint = GlassTokens.flatCardTint,
        onClick = onClick
    ) { content() }
}

/** A square behind a row's icon: a solid GameHub surface3 plate. */
@Composable
fun GlassIconPlate(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(GlassTokens.smallRadius),
    content: @Composable () -> Unit
) {
    GlassSurface(
        modifier = modifier,
        shape = shape,
        flat = true,
        tint = GlassTokens.plateTint
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
    }
}

enum class GlassButtonStyle { Accent, Neutral, Danger }

@Composable
fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = GlassPrefs.enabled(),
    shape: Shape = RoundedCornerShape(28.dp),
    strong: Boolean = true,
    style: GlassButtonStyle? = null,
    content: @Composable RowScope.() -> Unit
) {
    val resolved = style ?: if (strong) GlassButtonStyle.Accent else GlassButtonStyle.Neutral
    val tint = when (resolved) {
        GlassButtonStyle.Accent -> GlassTokens.tintA
        GlassButtonStyle.Neutral -> Color(0xFF1C1C1E)
        GlassButtonStyle.Danger -> GlassTokens.danger
    }
    val fillAlpha = 1f
    val contentColor = when (resolved) {
        GlassButtonStyle.Accent -> Color(0xFF0A0A0C)
        GlassButtonStyle.Neutral -> Color(0xFFFFFFFF)
        GlassButtonStyle.Danger -> Color(0xFF0A0A0C)
    }
    GlassSurface(
        modifier = modifier,
        shape = shape,
        enabled = enabled,
        strong = resolved != GlassButtonStyle.Neutral,
        tint = tint,
        fillAlphaOverride = fillAlpha,
        onClick = onClick
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content
            )
        }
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
    /** Over a game's artwork: still a solid GameHub plate, never translucent glass. */
    @Suppress("UNUSED_PARAMETER") onArtwork: Boolean = false
) {
    val shape = RoundedCornerShape(GlassTokens.chipRadius)
    val chipModifier = if (onLongClick != null) {
        modifier.combinedClickable(enabled = enabled, onClick = onClick, onLongClick = onLongClick)
    } else modifier
    GlassSurface(
        modifier = chipModifier,
        shape = shape,
        enabled = enabled,
        strong = selected,
        tint = if (selected) GlassTokens.tintA else Color(0xFF1C1C1E),
        onClick = if (onLongClick == null) onClick else null
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                CompositionLocalProvider(LocalContentColor provides
                    if (selected && !onArtwork) Color(0xFF0A0A0C) else Color(0xFFFFFFFF)) {
                    leadingIcon()
                }
                Box(Modifier.size(4.dp))
            }
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    onArtwork && selected -> Color(0xFF0A0A0C)
                    onArtwork -> Color.White.copy(alpha = 0.82f)
                    selected -> Color(0xFF0A0A0C)
                    else -> Color(0xFFFFFFFF)
                },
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
        tint = tint,
        innerShadow = false,
        onClick = onClick
    ) {
        Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = Color(0xFF0A0A0C), modifier = Modifier.size(24.dp))
        }
    }
}
