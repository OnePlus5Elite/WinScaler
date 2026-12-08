package com.winlator.cmod.ui.glass

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/** Dropdown menu drawn on the same glass plate as the rest of the app. */
@Composable
fun GlassMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset.Zero,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = GlassPrefs.enabled()
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        offset = offset,
        shape = RoundedCornerShape(GlassTokens.smallRadius),
        containerColor = if (glass) GlassTokens.cardTint.copy(alpha = 0.98f)
            else MaterialTheme.colorScheme.surface,
        tonalElevation = if (glass) 0.dp else 3.dp,
        shadowElevation = if (glass) GlassTokens.shadowElevation else 3.dp,
        border = if (glass) BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)) else null,
        content = content
    )
}
