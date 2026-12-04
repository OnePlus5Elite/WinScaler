package com.winlator.cmod.ui.settings

import android.content.SharedPreferences
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.preference.PreferenceManager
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
    val groups = rememberCoreGroups(selected.size)
    val (splitThree, setSplitThree) = rememberThreeCoreLayout()
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(L10nDict.t(title), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (groups.values.any { it.size == 3 }) ThreeCoreLayoutButton(splitThree, setSplitThree)
            GlossaryHelpIcon(title)
        }
        LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(groups.entries.toList(), key = { it.key.name }) { (type, indices) ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(uiStr(type.label()), style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    CpuCoreRows(indices, splitThree, selected, onChange)
                }
            }
        }
    }
}

@Composable
internal fun CpuAffinitySheet(
    title: String,
    selected: List<Boolean>,
    onChange: (List<Boolean>) -> Unit,
    onDismiss: () -> Unit,
    onApply: (() -> Unit)? = null
) {
    val groups = rememberCoreGroups(selected.size)
    val (splitThree, setSplitThree) = rememberThreeCoreLayout()
    MotionSheet(onDismissRequest = onDismiss) { sheet ->
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold, maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (groups.values.any { it.size == 3 }) ThreeCoreLayoutButton(splitThree, setSplitThree)
        }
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
                    CpuCoreRows(indices, splitThree, selected, onChange, Modifier.horizontalScroll(rememberScrollState()))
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

private const val SPLIT_THREE_CORES = "affinity_split_three_cores"

@Composable
private fun rememberThreeCoreLayout(): Pair<Boolean, (Boolean) -> Unit> {
    val context = LocalContext.current
    val preferences = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    var split by remember(preferences) { mutableStateOf(preferences.getBoolean(SPLIT_THREE_CORES, true)) }
    DisposableEffect(preferences) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == SPLIT_THREE_CORES) split = preferences.getBoolean(SPLIT_THREE_CORES, true)
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return split to { value: Boolean -> preferences.edit().putBoolean(SPLIT_THREE_CORES, value).apply() }
}

@Composable
private fun ThreeCoreLayoutButton(split: Boolean, onChange: (Boolean) -> Unit) {
    val label = uiStr(if (split) R.string.affinity_three_cores_two_rows else R.string.affinity_three_cores_one_row)
    TextButton(onClick = { onChange(!split) }) {
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

private fun coreRows(indices: List<Int>, splitThree: Boolean): List<List<Int>> =
    if (indices.size <= 2 || (indices.size == 3 && !splitThree)) listOf(indices)
    else indices.chunked((indices.size + 1) / 2)

@Composable
private fun CpuCoreRows(
    indices: List<Int>,
    splitThree: Boolean,
    selected: List<Boolean>,
    onChange: (List<Boolean>) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        coreRows(indices, splitThree).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                row.forEach { index -> CpuTile(index, selected, onChange) }
            }
        }
    }
}

@Composable
private fun rememberCoreGroups(size: Int): Map<CoreClass, List<Int>> = remember(size) {
    val classes = CpuTopology.readCoreClasses()
    (0 until size).groupBy { classes.getOrElse(it) { CoreClass.UNKNOWN } }.toSortedMap()
}

@Composable
private fun CpuTile(index: Int, selected: List<Boolean>, onChange: (List<Boolean>) -> Unit) {
    val checked = selected[index]
    val colors = MaterialTheme.colorScheme
    val defaultLightAccent = WinlatorThemeManager.currentTheme() == WinlatorThemeType.WHITE &&
        WinlatorThemeManager.accent == 0 && WinlatorThemeManager.tint == 0
    val activeBackground = if (defaultLightAccent) Color.Black else colors.primary
    val activeForeground = if (defaultLightAccent) Color.White else colors.onPrimary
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
        Text("CPU$index", Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal)
    }
}

private fun CoreClass.label(): Int = when (this) {
    CoreClass.EFFICIENCY -> R.string.affinity_efficiency
    CoreClass.PERFORMANCE -> R.string.affinity_performance
    CoreClass.PRIME -> R.string.affinity_prime
    CoreClass.UNKNOWN -> R.string.affinity_unknown
}
