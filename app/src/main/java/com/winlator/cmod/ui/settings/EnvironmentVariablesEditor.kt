package com.winlator.cmod.ui.settings

import com.winlator.cmod.ui.L10nDict
import com.winlator.cmod.ui.Motion
import com.winlator.cmod.ui.MotionKind
import com.winlator.cmod.ui.components.MotionDialog
import com.winlator.cmod.ui.components.MotionSheet
import com.winlator.cmod.ui.components.ChoiceOption
import com.winlator.cmod.ui.components.ChoiceSheet
import com.winlator.cmod.ui.components.SequentialScrollColumn
import com.winlator.cmod.ui.components.sequentialScrollChild
import com.winlator.cmod.ui.uiStr
import com.winlator.cmod.R
import com.winlator.cmod.fexcore.FEXCorePresetManager
import com.winlator.cmod.fexcore.FexDiskCache
import android.content.Context
import android.view.Gravity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

enum class EnvValueKind { CHECKBOX, SELECT, MULTI, TEXT, NUMBER }

data class EnvVariableSpec(
    val name: String,
    val kind: EnvValueKind,
    val options: List<String> = emptyList()
)

data class EditableEnvVariable(val name: String, val value: String)

private const val VKD3D_SHADER_MODEL = "VKD3D_SHADER_MODEL"

val knownEnvironmentVariables = listOf(
    EnvVariableSpec("ZINK_DESCRIPTORS", EnvValueKind.SELECT, listOf("auto", "lazy", "cached", "notemplates")),
    EnvVariableSpec("ZINK_DEBUG", EnvValueKind.MULTI, listOf("nir", "spirv", "tgsi", "validation", "sync", "compact", "noreorder")),
    EnvVariableSpec("MESA_SHADER_CACHE_DISABLE", EnvValueKind.CHECKBOX, listOf("false", "true")),
    EnvVariableSpec("MESA_SHADER_CACHE_MAX_SIZE", EnvValueKind.TEXT),
    EnvVariableSpec("mesa_glthread", EnvValueKind.CHECKBOX, listOf("false", "true")),
    EnvVariableSpec("WINEESYNC", EnvValueKind.CHECKBOX, listOf("0", "1")),
    EnvVariableSpec("TU_DEBUG", EnvValueKind.MULTI, listOf("forcecb", "nocb", "deck_emu", "startup", "nir", "nobin", "sysmem", "gmem", "forcebin", "layout", "noubwc", "nomultipos", "nolrz", "nolrzfc", "perf", "perfc", "flushall", "syncdraw", "push_consts_per_stage", "rast_order", "unaligned_store", "log_skip_gmem_ops", "dynamic", "bos", "3d_load", "fdm", "noconform", "rd")),
    EnvVariableSpec("DXVK_HUD", EnvValueKind.MULTI, listOf("scale=0.5", "scale=0.7", "opacity=0.5", "opacity=0.7", "devinfo", "fps", "frametimes", "submissions", "drawcalls", "pipelines", "descriptors", "memory", "gpuload", "version", "api", "cs", "compiler", "samplers")),
    EnvVariableSpec("DXVK_DISABLE_TIMELINE_SEMAPHORES", EnvValueKind.CHECKBOX, listOf("0", "1")),
    EnvVariableSpec("MESA_EXTENSION_MAX_YEAR", EnvValueKind.TEXT),
    EnvVariableSpec(VKD3D_SHADER_MODEL, EnvValueKind.SELECT, listOf("5_1") + (0..9).map { "6_$it" }),
    EnvVariableSpec(FexDiskCache.VARIABLE, EnvValueKind.CHECKBOX, listOf("0", "1")),
    EnvVariableSpec("WRAPPER_BLIT", EnvValueKind.TEXT),
    EnvVariableSpec("FD_DEV_FEATURES", EnvValueKind.TEXT),
    EnvVariableSpec("IR3_SHADER_DEBUG", EnvValueKind.MULTI, listOf("nouboopt", "nopreamble", "noearlypreamble", "nofp16", "nocache", "spillall", "fullsync", "fullnop", "nodescprefetch", "expandrpt", "noaliastex", "noaliasrt")),
    EnvVariableSpec("WRAPPER_MAX_IMAGE_COUNT", EnvValueKind.TEXT),
    EnvVariableSpec("MESA_GL_VERSION_OVERRIDE", EnvValueKind.TEXT),
    EnvVariableSpec("PULSE_LATENCY_MSEC", EnvValueKind.NUMBER),
    EnvVariableSpec("WINE_DO_NOT_CREATE_DXGI_DEVICE_MANAGER", EnvValueKind.CHECKBOX, listOf("0", "1")),
    EnvVariableSpec("WINE_NEW_MEDIASOURCE", EnvValueKind.CHECKBOX, listOf("0", "1")),
    EnvVariableSpec("GALLIUM_HUD", EnvValueKind.MULTI, listOf("simple", "fps", "frametime")),
    EnvVariableSpec("WINE_LARGE_ADDRESS_AWARE", EnvValueKind.CHECKBOX, listOf("0", "1")),
    EnvVariableSpec("WINEDLLOVERRIDES", EnvValueKind.TEXT)
)

private fun environmentVariableSpec(row: EditableEnvVariable): EnvVariableSpec =
    knownEnvironmentVariables.firstOrNull { it.name == row.name }
        ?: when (row.value.lowercase()) {
            "0", "1" -> EnvVariableSpec(row.name, EnvValueKind.CHECKBOX, listOf("0", "1"))
            "true", "false" -> EnvVariableSpec(row.name, EnvValueKind.CHECKBOX, listOf("false", "true"))
            else -> EnvVariableSpec(row.name, EnvValueKind.TEXT)
        }

internal fun fexDiskCacheDefault(context: Context, version: String?, preset: String, inherited: String = ""): String? {
    if (!FexDiskCache.supports(version)) return null
    val key = FexDiskCache.VARIABLE
    envValue(inherited, key)?.let { return it }
    val presetEnvironment = FEXCorePresetManager.getEnvVars(context, preset)
    return if (presetEnvironment.has(key)) presetEnvironment.get(key) else FexDiskCache.DEFAULT_VALUE
}

fun parseEnvironmentVariables(raw: String): List<EditableEnvVariable> {
    if (raw.isBlank()) return emptyList()
    return raw.split(' ').mapNotNull { token ->
        val split = token.indexOf('=')
        if (split <= 0) null else EditableEnvVariable(token.substring(0, split), token.substring(split + 1))
    }
}

fun serializeEnvironmentVariables(rows: List<EditableEnvVariable>): String = rows
    .filter { it.name.isNotBlank() }
    .joinToString(" ") { "${it.name.trim().replace(" ", "")}=${it.value.trim().replace(" ", "")}" }

@Composable
fun EnvironmentVariablesEditor(
    value: String,
    onChanged: (String) -> Unit,
    modifier: Modifier = Modifier,
    fexDiskCacheDefault: String? = null
) {
    val rows = remember(value) {
        mutableStateListOf<EditableEnvVariable>().apply { addAll(parseEnvironmentVariables(value)) }
    }
    var addOpen by rememberSaveable { mutableStateOf(false) }
    var pendingRemoval by rememberSaveable { mutableStateOf<String?>(null) }

    fun commit() = onChanged(serializeEnvironmentVariables(rows))

    val defaultRow = fexDiskCacheDefault?.takeIf { rows.none { row -> row.name == FexDiskCache.VARIABLE } }
        ?.let { EditableEnvVariable(FexDiskCache.VARIABLE, it) }
    val visibleRows = rows + listOfNotNull(defaultRow)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingsCard {
            if (visibleRows.isEmpty()) {
                Text(
                    uiStr(R.string.l_env_no_environment_variables_added),
                    modifier = Modifier.padding(14.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                visibleRows.forEachIndexed { index, row ->
                    EnvironmentVariableRow(
                        row = row,
                        onValue = { newValue ->
                            if (index in rows.indices) {
                                rows[index] = row.copy(value = newValue)
                            } else {
                                rows.add(row.copy(value = newValue))
                            }
                            commit()
                        },
                        onNameClick = if (index in rows.indices) ({ pendingRemoval = row.name }) else null
                    )
                    if (index != visibleRows.lastIndex) SettingsDivider()
                }
            }
            SettingsDivider()
            Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                TextButton(
                    onClick = { addOpen = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                ) {
                    Icon(Icons.Outlined.Add, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.size(7.dp))
                    Text(uiStr(R.string.l_lbl_add_variable), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }

    pendingRemoval?.let { name ->
        AlertDialog(
            onDismissRequest = { pendingRemoval = null },
            title = { Text(uiStr(R.string.l_env_remove_variable, name)) },
            confirmButton = {
                TextButton(onClick = {
                    val index = rows.indexOfFirst { it.name == name }
                    if (index >= 0) {
                        rows.removeAt(index)
                        commit()
                    }
                    pendingRemoval = null
                }) { Text(uiStr(R.string.l_ctr_remove)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoval = null }) { Text(uiStr(R.string.l_qm_cancel)) }
            }
        )
    }

    if (addOpen) {
        AddEnvironmentVariableDialog(
            existing = visibleRows.map { it.name }.toSet(),
            onDismiss = { addOpen = false },
            onAdd = { name, initial ->
                rows.add(EditableEnvVariable(name, initial))
                commit()
                addOpen = false
            }
        )
    }
}

@Composable
private fun EnvironmentVariableRow(
    row: EditableEnvVariable,
    onValue: (String) -> Unit,
    onNameClick: (() -> Unit)?
) {
    val spec = environmentVariableSpec(row)
    var pickerOpen by remember(row.name) { mutableStateOf(false) }
    val isChoice = spec.kind == EnvValueKind.SELECT || spec.kind == EnvValueKind.MULTI
    val nameAction = if (onNameClick != null) Modifier.clickable(role = Role.Button, onClick = onNameClick) else Modifier
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(row.name, modifier = nameAction.fillMaxWidth().padding(vertical = 4.dp), fontWeight = FontWeight.SemiBold)
                if (isChoice) {
                    Text(
                        row.value.ifBlank {
                            if (spec.kind == EnvValueKind.MULTI) L10nDict.t("None") else uiStr(R.string.l_ed_choose)
                        },
                        modifier = Modifier.fillMaxWidth().clickable { pickerOpen = true }.padding(bottom = 4.dp),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
            if (isChoice) IconButton(onClick = { pickerOpen = true }) {
                Icon(Icons.Outlined.KeyboardArrowDown, uiStr(R.string.l_env_select_values))
            }
            if (spec.kind == EnvValueKind.CHECKBOX)
                EnvironmentVariableSwitch(row.name, row.value, spec.options, onValue)
        }
        if (spec.kind == EnvValueKind.NUMBER || spec.kind == EnvValueKind.TEXT) {
            OutlinedTextField(
                value = row.value,
                onValueChange = { onValue(if (spec.kind == EnvValueKind.NUMBER) it.filter(Char::isDigit) else it) },
                label = { Text(uiStr(R.string.l_lbl_value)) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 3.dp),
                singleLine = true,
                shape = RoundedCornerShape(10.dp)
            )
        }
    }
    if (pickerOpen) {
        if (spec.kind == EnvValueKind.SELECT) {
            ChoiceSheet(
                title = row.name,
                options = spec.options.map { ChoiceOption(it, title = L10nDict.t(it)) },
                selected = row.value,
                onPick = { onValue(it.value) },
                onDismiss = { pickerOpen = false }
            )
        } else if (spec.kind == EnvValueKind.MULTI) {
            MultiEnvironmentChoice(spec.options, row.value, onValue) { pickerOpen = false }
        }
    }
}

@Composable
private fun EnvironmentVariableSwitch(name: String, value: String, options: List<String>, onValue: (String) -> Unit) {
    val (off, on) = options
    Switch(
        checked = value.equals(on, ignoreCase = true),
        onCheckedChange = { onValue(if (it) on else off) },
        modifier = Modifier.semantics { contentDescription = name }
    )
}

@Composable
private fun MultiEnvironmentChoice(options: List<String>, value: String, onChanged: (String) -> Unit, onDismiss: () -> Unit) {
    val selected = remember(value) {
        mutableStateListOf<String>().apply {
            addAll(value.split(',').map(String::trim).filter(String::isNotEmpty))
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                onChanged(selected.joinToString(","))
                onDismiss()
            }) { Text(uiStr(R.string.l_ed_done)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(uiStr(R.string.l_qm_cancel)) } },
        title = { Text(uiStr(R.string.l_env_select_values)) },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(options) { option ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = option in selected,
                            onCheckedChange = { enabled ->
                                if (enabled) { if (option !in selected) selected.add(option) }
                                else selected.remove(option)
                            }
                        )
                        Text(option, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    )
}

/**
 * Add a variable: the name is typed straight away (any name), the arrow on the name field opens
 * the known variables (filtered by what is typed, the ones already in the list left out), and the
 * value is right below. A name already in the list says so instead of the Add button doing nothing
 * (it used to: the dialog started on the first known variable, often one the container had).
 */
@Composable
private fun AddEnvironmentVariableDialog(
    existing: Set<String>,
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var value by rememberSaveable { mutableStateOf("") }
    var suggestionsOpen by rememberSaveable { mutableStateOf(false) }

    val cleanName = name.trim().replace(" ", "").substringBefore('=')
    val duplicate = cleanName.isNotEmpty() && cleanName in existing
    val spec = knownEnvironmentVariables.firstOrNull { it.name == cleanName }
    val shaderModels = spec?.takeIf { it.name == VKD3D_SHADER_MODEL }?.options
    val suggestions = knownEnvironmentVariables
        .filter { it.name != FexDiskCache.VARIABLE && it.name !in existing && it.name.contains(cleanName, ignoreCase = true) }
    val canAdd = cleanName.isNotEmpty() && !duplicate &&
        (shaderModels == null || value in shaderModels)
    val optionsHint = spec?.takeUnless { it.kind == EnvValueKind.CHECKBOX || it.name == VKD3D_SHADER_MODEL }
        ?.options?.takeIf { it.isNotEmpty() }
        ?.let { uiStr(R.string.env_add_options, it.joinToString(", ")) }

    val landscape = rememberEditorLandscape()
    val suggestionHeight = if (landscape) minOf(140.dp, LocalConfiguration.current.screenHeightDp.dp / 3f) else 220.dp
    val title = uiStr(R.string.l_lbl_add_environment_variable)
    val confirm: @Composable () -> Unit = {
        TextButton(
            enabled = canAdd,
            onClick = {
                val typed = value.trim().replace(" ", "")
                val initial = when (spec?.kind) {
                    EnvValueKind.CHECKBOX -> {
                        val (off, on) = spec.options
                        if (typed.equals(on, ignoreCase = true)) on else off
                    }
                    EnvValueKind.SELECT -> typed.ifEmpty { spec.options.firstOrNull().orEmpty() }
                    else -> typed
                }
                onAdd(cleanName, initial)
            }
        ) { Text(uiStr(R.string.l_lbl_add)) }
    }
    val cancel: @Composable () -> Unit = {
        TextButton(onClick = onDismiss) { Text(uiStr(R.string.l_qm_cancel)) }
    }
    val form: @Composable () -> Unit = {
        val arrowTurn by animateFloatAsState(
            if (suggestionsOpen) 180f else 0f,
            if (suggestionsOpen) Motion.tween(MotionKind.VAR_LIST) else Motion.exitTween(MotionKind.VAR_LIST),
            label = "arrow"
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(uiStr(R.string.env_add_name)) },
            singleLine = true,
            isError = duplicate,
            supportingText = if (duplicate) ({ Text(uiStr(R.string.env_add_already_added)) }) else null,
            trailingIcon = {
                IconButton(onClick = { suggestionsOpen = !suggestionsOpen }) {
                    Icon(
                        Icons.Outlined.KeyboardArrowDown,
                        uiStr(R.string.env_add_suggestions),
                        modifier = Modifier.graphicsLayer { rotationZ = arrowTurn }
                    )
                }
            },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        )
        // The "Variables list" motion (picker windows' curve, 1.1 x as long, until tuned) for
        // the list and its arrow alike; a tap on the arrow mid-way turns it back.
        AnimatedVisibility(
            visible = suggestionsOpen && suggestions.isNotEmpty(),
            enter = expandVertically(Motion.tween(MotionKind.VAR_LIST), expandFrom = Alignment.Top) + fadeIn(Motion.tween(MotionKind.VAR_LIST)),
            exit = shrinkVertically(Motion.exitTween(MotionKind.VAR_LIST), shrinkTowards = Alignment.Top) +
                fadeOut(Motion.exitTween(MotionKind.VAR_LIST))
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                // Outline and fill as the fields around it: the window's grey, the fields' outline.
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                color = AlertDialogDefaults.containerColor,
                modifier = Modifier.padding(top = 6.dp).fillMaxWidth()
            ) {
                val listState = rememberLazyListState()
                LazyColumn(
                    modifier = Modifier.heightIn(max = suggestionHeight).then(sequentialScrollChild(listState)),
                    state = listState
                ) {
                    items(suggestions, key = { it.name }) { s ->
                        Text(
                            s.name,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    name = s.name
                                    value = ""
                                    suggestionsOpen = false
                                }
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        when {
            spec?.kind == EnvValueKind.CHECKBOX -> Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(uiStr(R.string.l_lbl_value), Modifier.weight(1f))
                EnvironmentVariableSwitch(cleanName, value, spec.options) { value = it }
            }
            shaderModels != null -> SettingChoice(
                label = "Value",
                selected = value.takeIf { it in shaderModels } ?: uiStr(R.string.l_ed_choose),
                entries = shaderModels,
                inline = true
            ) { value = it }
            else -> OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(uiStr(R.string.l_lbl_value)) },
                singleLine = true,
                supportingText = if (optionsHint != null) ({ Text(optionsHint) }) else null,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (landscape) {
        MotionSheet(
            onDismissRequest = onDismiss,
            showCloseButtonInSideSheet = false,
            minimumSideHeightForInput = 200.dp
        ) {
            BoxWithConstraints(Modifier.fillMaxHeight().imePadding().padding(horizontal = 16.dp)) {
                val compact = maxHeight < 160.dp
                val actions: @Composable () -> Unit = {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        cancel()
                        confirm()
                    }
                }
                Column {
                    if (!compact) {
                        Text(title, Modifier.padding(vertical = 10.dp), style = MaterialTheme.typography.titleMedium)
                    }
                    SequentialScrollColumn(Modifier.weight(1f, fill = false)) {
                        form()
                        if (compact) actions()
                    }
                    if (!compact) actions()
                }
            }
        }
    } else {
        MotionDialog(
            onDismissRequest = onDismiss,
            title = title,
            growth = 228.dp,
            confirmButton = confirm,
            dismissButton = cancel
        ) {
            PinDialogToTop()
            form()
        }
    }
}

/** Keeps the dialog this is called in at a fixed spot near the top instead of centred. */
@Composable
private fun PinDialogToTop() {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window ?: return
    val top = (LocalView.current.resources.displayMetrics.heightPixels * 0.12f).toInt()
    SideEffect {
        window.setGravity(Gravity.TOP or Gravity.CENTER_HORIZONTAL)
        val lp = window.attributes
        if (lp.y != top) { lp.y = top; window.attributes = lp }
    }
}
