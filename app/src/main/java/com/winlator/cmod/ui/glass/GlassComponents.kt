package com.winlator.cmod.ui.glass

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The soft fade under the floating portrait header: scrolled content dissolves before the title. */
@Composable
fun GlassHeaderScrim(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(GlassTokens.headerScrimHeight)
            .background(
                Brush.verticalGradient(
                    listOf(
                        GlassTokens.headerScrimTop,
                        GlassTokens.headerScrimMid,
                        GlassTokens.headerScrimBottom
                    )
                )
            )
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(GlassTokens.cardRadius),
    enabled: Boolean = GlassPrefs.enabled(),
    simple: Boolean = GlassPrefs.simple(),
    strong: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    GlassSurface(
        modifier = modifier,
        shape = shape,
        enabled = enabled,
        simple = simple,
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
    shape: Shape = RoundedCornerShape(16.dp),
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
    shape: Shape = RoundedCornerShape(10.dp),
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

@Composable
fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = GlassPrefs.enabled(),
    simple: Boolean = GlassPrefs.simple(),
    shape: Shape = RoundedCornerShape(GlassTokens.smallRadius),
    strong: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    GlassSurface(
        modifier = modifier,
        shape = shape,
        enabled = enabled,
        simple = simple,
        strong = strong,
        tint = Color.White,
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

@Composable
fun GlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = GlassPrefs.enabled(),
    simple: Boolean = GlassPrefs.simple(),
    /** Over a game's artwork: keep the glass rim but let the picture tint the plate itself. */
    onArtwork: Boolean = false
) {
    val shape = RoundedCornerShape(GlassTokens.chipRadius)
    GlassSurface(
        modifier = modifier,
        shape = shape,
        enabled = enabled,
        simple = simple,
        strong = selected && !onArtwork,
        tint = when {
            !onArtwork -> Color.White
            selected -> Color.White
            else -> Color.Black
        },
        backdrop = !onArtwork,
        fillAlphaOverride = if (onArtwork) (if (selected) 0.84f else 0.34f) else null,
        onClick = onClick
    ) {
        Box(Modifier.padding(horizontal = 15.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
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
    simple: Boolean = GlassPrefs.simple(),
    tint: Color = MaterialTheme.colorScheme.primary
) {
    GlassSurface(
        modifier = modifier.size(size),
        shape = CircleShape,
        enabled = enabled,
        simple = simple,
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
