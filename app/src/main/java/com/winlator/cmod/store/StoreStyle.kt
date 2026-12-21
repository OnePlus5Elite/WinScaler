package com.winlator.cmod.store

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Shared GameHub 7.0.1 look for store screens: graphite canvas, dark rounded cards and the neon
 * yellow-green action colour.
 */
data class StoreStyle(
    val background: Brush,
    val buttonShape: Shape,
    val cardShape: Shape,
    /** Main action (install, add, sign in). */
    val positive: Color,
    val onPositive: Color,
    /** Other actions. */
    val accent: Color,
    val onAccent: Color,
    val secondary: Color,
    val onSecondary: Color,
    /** The store's own name style in headers. */
    val title: Color,
)

val LocalStoreStyle = staticCompositionLocalOf<StoreStyle?> { null }

private val steamStyle = StoreStyle(
    background = Brush.verticalGradient(listOf(Color(0xFF0B0C0E), Color(0xFF141416))),
    buttonShape = RoundedCornerShape(16.dp),
    cardShape = RoundedCornerShape(24.dp),
    positive = Color(0xFFD2FF30), onPositive = Color(0xFF0B0C0E),
    accent = Color(0xFFD2FF30), onAccent = Color(0xFF0B0C0E),
    secondary = Color(0xFF1F1F1F), onSecondary = Color(0xFFE6E6E6),
    title = Color(0xFFF2F2F2),
)

private val epicStyle = StoreStyle(
    background = Brush.verticalGradient(listOf(Color(0xFF0B0C0E), Color(0xFF1F1F1F))),
    buttonShape = RoundedCornerShape(16.dp),
    cardShape = RoundedCornerShape(24.dp),
    positive = Color(0xFFD2FF30), onPositive = Color(0xFF0B0C0E),
    accent = Color(0xFFD2FF30), onAccent = Color(0xFF0B0C0E),
    secondary = Color(0xFF1F1F1F), onSecondary = Color(0xFFE6E6E6),
    title = Color(0xFFF2F2F2),
)

fun styleOf(store: Store) = if (store == Store.STEAM) steamStyle else epicStyle

/** Wraps a store's screens: its colors for every Material component, and its background. */
@Composable
fun StoreTheme(store: Store, content: @Composable () -> Unit) {
    val b = MaterialTheme.colorScheme
    val scheme = if (store == Store.STEAM) b.copy(
        primary = Color(0xFFD2FF30), onPrimary = Color(0xFF0B0C0E),
        primaryContainer = Color(0xFF1F1F1F), onPrimaryContainer = Color(0xFFD2FF30),
        secondary = Color(0xFFE6E6E6), onSecondary = Color(0xFF0B0C0E),
        secondaryContainer = Color(0xFF1F1F1F), onSecondaryContainer = Color(0xFFE6E6E6),
        tertiary = Color(0xFF8FE310), onTertiary = Color(0xFF0B0C0E),
        background = Color(0xFF0B0C0E), onBackground = Color(0xFFF2F2F2),
        surface = Color(0xFF141416), onSurface = Color(0xFFF2F2F2),
        surfaceVariant = Color(0xFF1F1F1F), onSurfaceVariant = Color(0xFFA1A1A6),
        surfaceTint = Color(0xFFD2FF30),
        surfaceBright = Color(0xFF2A2A2E), surfaceDim = Color(0xFF0B0C0E),
        surfaceContainerLowest = Color(0xFF0B0C0E), surfaceContainerLow = Color(0xFF141416),
        surfaceContainer = Color(0xFF1F1F1F), surfaceContainerHigh = Color(0xFF252525), surfaceContainerHighest = Color(0xFF333333),
        outline = Color(0xFF333333), outlineVariant = Color(0xFF1F1F1F),
        error = Color(0xFFE7535D), onError = Color(0xFF0B0C0E),
    ) else b.copy(
        primary = Color(0xFFD2FF30), onPrimary = Color(0xFF0B0C0E),
        primaryContainer = Color(0xFF1F1F1F), onPrimaryContainer = Color(0xFFD2FF30),
        secondary = Color(0xFFE6E6E6), onSecondary = Color(0xFF0B0C0E),
        secondaryContainer = Color(0xFF1F1F1F), onSecondaryContainer = Color(0xFFE6E6E6),
        tertiary = Color(0xFF8FE310), onTertiary = Color(0xFF0B0C0E),
        background = Color(0xFF0B0C0E), onBackground = Color(0xFFF2F2F2),
        surface = Color(0xFF141416), onSurface = Color(0xFFF2F2F2),
        surfaceVariant = Color(0xFF1F1F1F), onSurfaceVariant = Color(0xFFA1A1A6),
        surfaceTint = Color(0xFFD2FF30),
        surfaceBright = Color(0xFF2A2A2E), surfaceDim = Color(0xFF0B0C0E),
        surfaceContainerLowest = Color(0xFF0B0C0E), surfaceContainerLow = Color(0xFF141416),
        surfaceContainer = Color(0xFF1F1F1F), surfaceContainerHigh = Color(0xFF252525), surfaceContainerHighest = Color(0xFF333333),
        outline = Color(0xFF333333), outlineVariant = Color(0xFF1F1F1F),
        error = Color(0xFFE7535D), onError = Color(0xFF0B0C0E),
    )
    val style = styleOf(store)
    MaterialTheme(colorScheme = scheme, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) {
        CompositionLocalProvider(LocalStoreStyle provides style) {
            Box(Modifier.fillMaxSize().background(style.background)) { content() }
        }
    }
}

/** A store's button: [positive] for the main action, otherwise its plain accent button. */
@Composable
fun StoreButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, positive: Boolean = false,
                content: @Composable RowScope.() -> Unit) {
    val s = LocalStoreStyle.current
    if (s == null) { Button(onClick = onClick, modifier = modifier, enabled = enabled, content = content); return }
    Button(onClick = onClick, modifier = modifier, enabled = enabled, shape = s.buttonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (positive) s.positive else s.accent,
            contentColor = if (positive) s.onPositive else s.onAccent,
            disabledContainerColor = s.secondary.copy(alpha = .35f),
            disabledContentColor = s.onSecondary.copy(alpha = .5f),
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp), content = content)
}

/** A store's secondary button (pause, cancel, remove…). */
@Composable
fun StoreSecondaryButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
                         content: @Composable RowScope.() -> Unit) {
    val s = LocalStoreStyle.current
    if (s == null) { Button(onClick = onClick, modifier = modifier, enabled = enabled, content = content); return }
    Button(onClick = onClick, modifier = modifier, enabled = enabled, shape = s.buttonShape,
        colors = ButtonDefaults.buttonColors(containerColor = s.secondary, contentColor = s.onSecondary),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp), content = content)
}
