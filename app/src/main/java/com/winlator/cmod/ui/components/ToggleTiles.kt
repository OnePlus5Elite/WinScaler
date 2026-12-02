package com.winlator.cmod.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Small on/off tiles used for HUD metrics: the active tile uses the accent colour. */
@Composable
internal fun ToggleTiles(
    items: List<Pair<Int, String>>,
    perRow: Int = 3,
    isOn: @Composable (Int) -> Boolean,
    onToggle: (Int, Boolean) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in items.chunked(perRow)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((idx, name) in row) {
                    val on = isOn(idx)
                    Surface(
                        onClick = { onToggle(idx, !on) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (on) scheme.primary else scheme.surfaceVariant.copy(alpha = 0.45f),
                        border = scheme.selectionTileBorder(on),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                            Text(
                                name,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (on) scheme.onPrimary else scheme.onSurfaceVariant
                            )
                        }
                    }
                }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
