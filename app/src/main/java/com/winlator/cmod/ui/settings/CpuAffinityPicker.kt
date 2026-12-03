package com.winlator.cmod.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.winlator.cmod.R
import com.winlator.cmod.perf.CpuTopology
import com.winlator.cmod.perf.CpuTopology.CoreClass
import com.winlator.cmod.ui.L10nDict
import com.winlator.cmod.ui.components.GlossaryHelpIcon
import com.winlator.cmod.ui.components.MotionSheet
import com.winlator.cmod.ui.components.selectionTileBorder
import com.winlator.cmod.ui.theme.WinlatorThemeManager
import com.winlator.cmod.ui.theme.WinlatorThemeType
import com.winlator.cmod.ui.uiStr

@Composable
internal fun CpuSelectorRow(title: String, selected: List<Boolean>, onChange: (List<Boolean>) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val label = L10nDict.t(title)
    Surface(onClick = { open = true }, modifier = Modifier.fillMaxWidth(), color = Color.Transparent) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleSmall)
                Text(uiStr(R.string.affinity_count, selected.count { it }, selected.size),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            GlossaryHelpIcon(title)
            Icon(Icons.Outlined.KeyboardArrowDown, null, modifier = Modifier.padding(start = 16.dp))
        }
    }
    if (open) CpuAffinitySheet(label, selected, onChange, onDismiss = { open = false })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CpuAffinitySheet(
    title: String,
    selected: List<Boolean>,
    onChange: (List<Boolean>) -> Unit,
    onDismiss: () -> Unit,
    onApply: (() -> Unit)? = null
) {
    val classes = remember(selected.size) {
        val detected = CpuTopology.readCoreClasses()
        List(selected.size) { detected.getOrElse(it) { CoreClass.UNKNOWN } }
    }
    val groups = remember(classes) { classes.indices.groupBy { classes[it] }.toSortedMap() }
    val colors = MaterialTheme.colorScheme
    val defaultLightAccent = WinlatorThemeManager.currentTheme() == WinlatorThemeType.WHITE &&
        WinlatorThemeManager.accent == 0 && WinlatorThemeManager.tint == 0
    val activeBackground = if (defaultLightAccent) Color.Black else colors.primary
    val activeForeground = if (defaultLightAccent) Color.White else colors.onPrimary
    MotionSheet(onDismissRequest = onDismiss) { sheet ->
        Text(
            title, Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 6.dp),
            style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
            maxLines = 3, overflow = TextOverflow.Ellipsis
        )
        Column(
            Modifier.weight(1f, fill = false).fillMaxWidth().padding(horizontal = 16.dp)
                .then(if (onApply == null) Modifier.navigationBarsPadding() else Modifier)
                .verticalScroll(rememberScrollState()).padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            groups.forEach { (type, indices) ->
                val typeName = uiStr(type.label())
                val groupState = when {
                    indices.all { selected[it] } -> ToggleableState.On
                    indices.any { selected[it] } -> ToggleableState.Indeterminate
                    else -> ToggleableState.Off
                }
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(typeName, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                        TriStateCheckbox(
                            state = groupState,
                            onClick = {
                                val next = selected.toMutableList()
                                indices.forEach { next[it] = groupState != ToggleableState.On }
                                if (next.any { it }) onChange(next)
                            },
                            modifier = Modifier.height(32.dp).semantics { contentDescription = typeName }
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (index in indices) {
                            val checked = selected[index]
                            Surface(
                                onClick = {
                                    val next = selected.toMutableList().apply { this[index] = !checked }
                                    if (next.any { it }) onChange(next)
                                },
                                modifier = Modifier.semantics { this.selected = checked },
                                shape = RoundedCornerShape(9.dp),
                                color = if (checked) activeBackground else Color.Transparent,
                                contentColor = if (checked) activeForeground else colors.onSurface,
                                border = colors.selectionTileBorder(checked)
                            ) {
                                Text(
                                    "CPU$index",
                                    Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                    fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }
        if (onApply != null) {
            Row(
                Modifier.align(Alignment.End).navigationBarsPadding().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = sheet::close) { Text(uiStr(R.string.l_qm_cancel)) }
                TextButton(onClick = { onApply(); sheet.close() }) { Text(uiStr(R.string.l_qm_apply)) }
            }
        }
    }
}

private fun CoreClass.label(): Int = when (this) {
    CoreClass.EFFICIENCY -> R.string.affinity_efficiency
    CoreClass.PERFORMANCE -> R.string.affinity_performance
    CoreClass.PRIME -> R.string.affinity_prime
    CoreClass.UNKNOWN -> R.string.affinity_unknown
}
