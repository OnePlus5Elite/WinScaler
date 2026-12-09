package com.winlator.cmod.ui.glass

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * The one dialog shell for the app: a glass plate with the same radius, rim and tint as the
 * cards. With Liquid Glass off it is the previous Material dialog, so every caller keeps its
 * normal look.
 */
@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    shape: Shape = RoundedCornerShape(GlassTokens.cornerRadius),
    containerColor: Color = Color.Transparent,
    tonalElevation: Dp = 0.dp,
    properties: DialogProperties = DialogProperties(usePlatformDefaultWidth = false)
) {
    if (!GlassPrefs.enabled()) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            confirmButton = confirmButton,
            modifier = modifier,
            dismissButton = dismissButton,
            icon = icon,
            title = title,
            text = text,
            shape = shape,
            containerColor = if (containerColor == Color.Transparent) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else containerColor,
            tonalElevation = tonalElevation,
            properties = properties
        )
        return
    }
    if (LocalInGameOverlay.current) {
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
                dismissOnClickOutside = false
            )
        ) {
            BackHandler { onDismissRequest() }
            BoxWithConstraints(Modifier.fillMaxSize().imePadding()) {
                val available = maxHeight - 48.dp
                Box(
                    Modifier.fillMaxSize()
                        .background(Color.Black.copy(alpha = GlassTokens.inGameScrimAlpha))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismissRequest
                        )
                )
                InGameMatteSurface(
                    modifier = modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp, vertical = 24.dp)
                        .widthIn(min = 280.dp, max = 560.dp)
                        .heightIn(max = available),
                    shape = shape,
                    fillAlpha = GlassTokens.inGameMatteCardFillAlpha
                ) {
                    DialogBody(icon, title, text, confirmButton, dismissButton)
                }
            }
        }
        return
    }
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnClickOutside = false
        )
    ) {
        DisposableEffect(Unit) {
            GlassMotion.pushDialog()
            onDispose { GlassMotion.popDialog() }
        }
        BackHandler { onDismissRequest() }
        BoxWithConstraints(Modifier.fillMaxSize().imePadding()) {
            val available = maxHeight - 48.dp
            Box(
                Modifier.fillMaxSize()
                    .background(GlassTokens.scrim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismissRequest
                    )
            )
            GlassSurface(
                modifier = modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp, vertical = 24.dp)
                    .widthIn(min = 280.dp, max = 560.dp)
                    .heightIn(max = available),
                shape = shape,
                strong = true,
                tint = GlassTokens.cardTint,
                fillAlphaOverride = GlassTokens.cardFillAlpha
            ) {
                DialogBody(icon, title, text, confirmButton, dismissButton)
            }
        }
    }
}

@Composable
private fun DialogBody(
    icon: (@Composable () -> Unit)?,
    title: (@Composable () -> Unit)?,
    text: (@Composable () -> Unit)?,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)?
) {
    Column(Modifier.fillMaxWidth().padding(24.dp)) {
        if (icon != null) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { icon() }
            Spacer(Modifier.height(16.dp))
        }
        if (title != null) {
            title()
            Spacer(Modifier.height(14.dp))
        }
        if (text != null) {
            Box(Modifier.fillMaxWidth().weight(1f, fill = false)) { text() }
            Spacer(Modifier.height(22.dp))
        }
        DialogButtonBar(confirmButton = confirmButton, dismissButton = dismissButton)
    }
}

/**
 * Two buttons sit on the right while they fit. If the labels would be clipped, they become a
 * full-width column with the primary action first, then the dismiss action.
 */
@Composable
private fun DialogButtonBar(
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)?
) {
    Layout(
        content = {
            dismissButton?.invoke()
            confirmButton()
        },
        modifier = Modifier.fillMaxWidth()
    ) { measurables, constraints ->
        val gap = 8.dp.roundToPx()
        val maxWidth = constraints.maxWidth
        val natural = measurables.map { it.measure(Constraints(maxWidth = maxWidth)) }
        val rowWidth = natural.sumOf { it.width } + if (natural.size > 1) gap * (natural.size - 1) else 0
        val vertical = natural.size > 1 && rowWidth > maxWidth
        val placeables = if (vertical) {
            measurables.map { it.measure(Constraints(minWidth = maxWidth, maxWidth = maxWidth)) }
        } else {
            natural
        }
        val width = maxWidth
        val height = if (vertical) {
            placeables.sumOf { it.height } + if (placeables.size > 1) gap * (placeables.size - 1) else 0
        } else {
            placeables.maxOf { it.height }
        }
        layout(width, height) {
            if (vertical) {
                var y = 0
                for (i in placeables.indices.reversed()) {
                    val placeable = placeables[i]
                    placeable.placeRelative(0, y)
                    y += placeable.height + gap
                }
            } else {
                var x = width
                for (i in placeables.indices.reversed()) {
                    val placeable = placeables[i]
                    x -= placeable.width
                    placeable.placeRelative(x, (height - placeable.height) / 2)
                    x -= gap
                }
            }
        }
    }
}
