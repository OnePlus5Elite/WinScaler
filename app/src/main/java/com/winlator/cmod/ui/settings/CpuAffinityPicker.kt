package com.winlator.cmod.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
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
    val enabledCount = selected.count { it }
    val colors = MaterialTheme.colorScheme
    MotionSheet(onDismissRequest = onDismiss) { sheet ->
        Text(
            title, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
            maxLines = 3, overflow = TextOverflow.Ellipsis
        )
        FlowRow(
            Modifier.weight(1f, fill = false).fillMaxWidth().padding(horizontal = 16.dp)
                .then(if (onApply == null) Modifier.navigationBarsPadding() else Modifier)
                .verticalScroll(rememberScrollState()).padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            groups.forEach { (type, indices) ->
                val typeName = uiStr(type.label())
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (index in indices) {
                        val checked = selected[index]
                        val label = uiStr(R.string.l_qm_cpu_1_d, index)
                        val enabled = !checked || enabledCount > 1
                        Surface(
                            onClick = { onChange(selected.toMutableList().apply { this[index] = !checked }) },
                            enabled = enabled,
                            modifier = Modifier.semantics { this.selected = checked; contentDescription = typeName },
                            shape = RoundedCornerShape(10.dp),
                            color = if (checked) colors.secondaryContainer else colors.surface,
                            border = colors.selectionTileBorder(checked, enabled)
                        ) {
                            Box(Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center) {
                                Text(label, style = MaterialTheme.typography.labelMedium)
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
