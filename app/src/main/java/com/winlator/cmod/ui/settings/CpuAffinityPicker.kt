package com.winlator.cmod.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.winlator.cmod.R
import com.winlator.cmod.perf.CpuTopology
import com.winlator.cmod.perf.CpuTopology.CoreClass
import com.winlator.cmod.ui.L10nDict
import com.winlator.cmod.ui.components.GlossaryHelpIcon
import com.winlator.cmod.ui.components.MotionSheet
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
    val enabledCount = selected.count { it }
    MotionSheet(onDismissRequest = onDismiss) { sheet ->
        Text(
            title, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
            maxLines = 3, overflow = TextOverflow.Ellipsis
        )
        Column(
            Modifier.weight(1f, fill = false).fillMaxWidth().padding(horizontal = 16.dp)
                .then(if (onApply == null) Modifier.navigationBarsPadding() else Modifier)
                .verticalScroll(rememberScrollState())
        ) {
            selected.forEachIndexed { index, checked ->
                val enabled = !checked || enabledCount > 1
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                        .toggleable(checked, enabled = enabled, role = Role.Switch) { next ->
                            onChange(selected.toMutableList().apply { this[index] = next })
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(uiStr(R.string.l_qm_cpu_1_d, index), Modifier.width(54.dp),
                        style = MaterialTheme.typography.labelLarge)
                    Text(uiStr(classes[index].label()), Modifier.weight(1f).padding(horizontal = 4.dp),
                        textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface)
                    Box(Modifier.width(54.dp), contentAlignment = Alignment.CenterEnd) {
                        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
                    }
                }
                if (index != selected.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .55f))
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
