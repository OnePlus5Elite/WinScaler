package com.winlator.cmod.ui.library

import com.winlator.cmod.ui.uiStr
import com.winlator.cmod.ui.landscapeRailInset
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.winlator.cmod.MainActivity
import com.winlator.cmod.R
import com.winlator.cmod.ui.components.selectionTileBorder

@Composable
internal fun LibraryRootWithoutEmptyDescription(
    items: List<LibraryItem>,
    grid: Boolean,
    query: String,
    selectedShortcutPath: MutableState<String?>,
    callbacks: LibraryCallbacks
) {
    if (items.isNotEmpty() || query.isNotBlank()) {
        LibraryRoot(items, grid, query, selectedShortcutPath, callbacks)
        return
    }

    val activity = LocalContext.current as? MainActivity
    val glass = com.winlator.cmod.ui.glass.GlassPrefs.enabled()
    val landscape = LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .then(if (glass) Modifier else Modifier.background(MaterialTheme.colorScheme.background))
                .then(
                    if (landscape) Modifier.padding(start = 14.dp, end = 14.dp + landscapeRailInset())
                    else Modifier.padding(horizontal = 14.dp)
                )
                .padding(top = if (glass && !landscape) 70.dp else 0.dp)
        ) {
            Row(
                Modifier.padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EmptyFilterChip(uiStr(R.string.l_lib_all), true)
                EmptyFilterChip(uiStr(R.string.l_lib_favorites), false)
                EmptyFilterChip(uiStr(R.string.l_lib_recent), false)
            }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val emptyPlateSize = if (landscape) 62.dp else 76.dp
                    val emptyPlateShape = RoundedCornerShape(18.dp)
                    if (glass) {
                        com.winlator.cmod.ui.glass.GlassIconPlate(
                            modifier = Modifier.size(emptyPlateSize),
                            shape = emptyPlateShape
                        ) {
                            Icon(
                                Icons.Outlined.SportsEsports,
                                null,
                                modifier = Modifier.size(if (landscape) 30.dp else 38.dp),
                                tint = androidx.compose.ui.graphics.Color.White
                            )
                        }
                    } else {
                        Surface(
                            modifier = Modifier.size(emptyPlateSize),
                            shape = emptyPlateShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.SportsEsports,
                                    null,
                                    modifier = Modifier.size(if (landscape) 30.dp else 38.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(uiStr(R.string.l_lib_add_games), style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        uiStr(R.string.l_lib_add_games_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        AddGamesFab(activity, Modifier.align(Alignment.BottomEnd).padding(end = landscapeRailInset()))
        if (glass && !landscape) com.winlator.cmod.ui.glass.GlassHeaderScrim()
    }
}

@Composable
private fun EmptyFilterChip(label: String, selected: Boolean) {
    if (com.winlator.cmod.ui.glass.GlassPrefs.enabled()) {
        com.winlator.cmod.ui.glass.GlassChip(label = label, selected = selected, onClick = {})
        return
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.surfaceVariant else androidx.compose.ui.graphics.Color.Transparent,
        border = MaterialTheme.colorScheme.selectionTileBorder(selected)
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelLarge
        )
    }
}
