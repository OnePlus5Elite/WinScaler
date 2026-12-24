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
 * Shared fixed GameHub 7.0.1 look for store screens: black canvas, solid graphite cards and the
 * neon yellow-green action colour.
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

private val gameHubStoreStyle = StoreStyle(
    background = Brush.verticalGradient(listOf(Color(0xFF000000), Color(0xFF000000))),
    buttonShape = RoundedCornerShape(16.dp),
    cardShape = RoundedCornerShape(24.dp),
    positive = Color(0xFFD2FF30), onPositive = Color(0xFF0A0A0C),
    accent = Color(0xFFD2FF30), onAccent = Color(0xFF0A0A0C),
    secondary = Color(0xFF1C1C1E), onSecondary = Color(0xFFFFFFFF),
    title = Color(0xFFFFFFFF),
)

fun styleOf(store: Store) = gameHubStoreStyle

/** Wraps a store's screens: its colors for every Material component, and its background. */
@Composable
fun StoreTheme(store: Store, content: @Composable () -> Unit) {
    val b = MaterialTheme.colorScheme
    val scheme = b.copy(
        primary = Color(0xFFD2FF30), onPrimary = Color(0xFF0A0A0C),
        primaryContainer = Color(0xFF1C1C1E), onPrimaryContainer = Color(0xFFD2FF30),
        secondary = Color(0xFFE6E6E6), onSecondary = Color(0xFF0A0A0C),
        secondaryContainer = Color(0xFF1C1C1E), onSecondaryContainer = Color(0xFFE6E6E6),
        tertiary = Color(0xFF8FE310), onTertiary = Color(0xFF0A0A0C),
        background = Color(0xFF000000), onBackground = Color(0xFFFFFFFF),
        surface = Color(0xFF141416), onSurface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFF1C1C1E), onSurfaceVariant = Color(0xFFA1A1A6),
        surfaceTint = Color(0xFFD2FF30),
        surfaceBright = Color(0xFF2C2C2E), surfaceDim = Color(0xFF000000),
        surfaceContainerLowest = Color(0xFF000000), surfaceContainerLow = Color(0xFF141416),
        surfaceContainer = Color(0xFF1C1C1E), surfaceContainerHigh = Color(0xFF2C2C2E), surfaceContainerHighest = Color(0xFF2C2C2E),
        outline = Color(0x1CFFFFFF), outlineVariant = Color(0x1FFFFFFF),
        error = Color(0xFFE7535D), onError = Color(0xFF0A0A0C),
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
