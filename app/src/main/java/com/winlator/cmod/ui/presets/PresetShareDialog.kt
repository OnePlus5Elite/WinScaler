package com.winlator.cmod.ui.presets

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.ComponentDialog
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.winlator.cmod.R
import com.winlator.cmod.community.CommunityPreset
import com.winlator.cmod.community.PresetApply
import com.winlator.cmod.community.PresetHub
import com.winlator.cmod.community.PresetShareCode
import com.winlator.cmod.container.ContainerManager
import com.winlator.cmod.container.Shortcut
import com.winlator.cmod.ui.components.showEdgeToEdge
import com.winlator.cmod.ui.glass.GlassButton
import com.winlator.cmod.ui.glass.GlassButtonStyle
import com.winlator.cmod.ui.glass.GlassHeaderSurface
import com.winlator.cmod.ui.glass.GlassScreen
import com.winlator.cmod.ui.glass.GlassSurface
import com.winlator.cmod.ui.glass.GlassSwitch
import com.winlator.cmod.ui.glass.GlassTextField
import com.winlator.cmod.ui.uiStr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Share a preset/controls code, or import one after an explicit preview. */
object PresetShareDialog {
    @JvmStatic
    @JvmOverloads
    fun show(context: Context, shortcut: Shortcut?, initialData: String? = null) {
        val dialog = ComponentDialog(context)
        dialog.showEdgeToEdge { PresetShareScreen(shortcut, initialData, dialog::dismiss) }
    }
}

@Composable
private fun PresetShareScreen(shortcut: Shortcut?, initialData: String?, close: () -> Unit) {
    val context = LocalContext.current
    var importText by remember { mutableStateOf(initialData.orEmpty()) }
    var decoded by remember { mutableStateOf<PresetShareCode.Package?>(null) }
    var error by remember { mutableStateOf<PresetShareCode.Error?>(null) }
    var target by remember { mutableStateOf(shortcut) }
    var games by remember { mutableStateOf<List<Shortcut>>(emptyList()) }
    var loadingGames by remember { mutableStateOf(false) }
    var applying by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(shortcut) {
        if (shortcut == null) {
            loadingGames = true
            games = withContext(Dispatchers.IO) { ContainerManager(context).loadShortcuts() }
            loadingGames = false
        }
    }

    fun decode() {
        when (val r = PresetShareCode.decode(importText)) {
            is PresetShareCode.Decoded.Ok -> {
                decoded = r.pkg
                error = null
                if (target == null && games.size == 1) target = games.first()
            }
            is PresetShareCode.Decoded.Fail -> {
                decoded = null
                error = r.error
            }
        }
    }

    fun paste() {
        val cm = context.getSystemService(ClipboardManager::class.java)
        val text = cm?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
        if (!text.isNullOrBlank()) importText = text
    }

    val qrPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val bitmap = withContext(Dispatchers.IO) { loadSampled(context, uri) }
            val text = withContext(Dispatchers.IO) { bitmap?.let(PresetShareCode::decodeQr) }
            bitmap?.recycle()
            if (text.isNullOrBlank()) {
                error = PresetShareCode.Error.QR
                decoded = null
            } else {
                importText = text
                decode()
            }
        }
    }

    BackHandler { close() }

    GlassScreen(modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
        GlassHeaderSurface {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = close) { Icon(Icons.Outlined.ArrowBack, uiStr(R.string.l_lib_back)) }
                Column(Modifier.weight(1f)) {
                    Text(uiStr(R.string.l_ps_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    shortcut?.let {
                        Text(it.name, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(.5f))
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (shortcut != null) {
                ExportSection(shortcut)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(.5f))
            }

            Text(uiStr(R.string.l_ps_import), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(uiStr(R.string.l_ps_import_hint), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            GlassTextField(
                value = importText,
                onValueChange = { importText = it.take(PresetShareCode.MAX_TEXT + 1) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp, max = 220.dp),
                label = uiStr(R.string.l_ps_code),
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton(onClick = ::paste, modifier = Modifier.weight(1f), style = GlassButtonStyle.Neutral) {
                    Icon(Icons.Outlined.ContentPaste, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                    Text(uiStr(R.string.l_ps_paste), maxLines = 1)
                }
                GlassButton(onClick = { qrPicker.launch("image/*") }, modifier = Modifier.weight(1f), style = GlassButtonStyle.Neutral) {
                    Icon(Icons.Outlined.QrCodeScanner, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                    Text(uiStr(R.string.l_ps_pick_qr), maxLines = 1)
                }
            }
            GlassButton(onClick = ::decode, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp)) {
                Text(uiStr(R.string.l_ps_parse), fontWeight = FontWeight.SemiBold)
            }
            error?.let { Text(errorText(it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }

            val pkg = decoded
            if (pkg != null) {
                PreviewCard(pkg, target)
                when {
                    loadingGames -> CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    target == null -> {
                        Text(uiStr(R.string.l_ps_choose_game), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        if (games.isEmpty()) Text(uiStr(R.string.l_ps_no_games), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        games.forEach { g ->
                            GlassSurface(
                                onClick = { target = g },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                strong = false
                            ) {
                                Column(Modifier.fillMaxWidth().padding(10.dp)) {
                                    Text(g.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(g.container?.getName().orEmpty(), style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            }
                        }
                    }
                    else -> {
                        val p = pkg.toPreset()
                        if (p != null) {
                            if (applying) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text(progress.ifBlank { uiStr(R.string.l_ps_applying) }, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            GlassButton(
                                enabled = !applying,
                                onClick = {
                                    scope.launch {
                                        applying = true
                                        progress = uiStr(R.string.l_ps_applying)
                                        val result = runCatching {
                                            withContext(Dispatchers.IO) {
                                                PresetApply.apply(context, target!!, p, withControls = pkg.hasControls) { msg ->
                                                    scope.launch { progress = msg }
                                                }
                                            }
                                        }
                                        applying = false
                                        result.onSuccess {
                                            Toast.makeText(context, uiStr(R.string.l_ps_applied), Toast.LENGTH_SHORT).show()
                                            close()
                                        }.onFailure {
                                            Toast.makeText(context, uiStr(R.string.l_ps_failed, it.message ?: it.javaClass.simpleName),
                                                Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(50.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text(uiStr(R.string.l_ps_apply), fontWeight = FontWeight.SemiBold) }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        }
    }
}

@Composable
private fun ExportSection(shortcut: Shortcut) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var includeSettings by remember { mutableStateOf(true) }
    val controlsId = remember(shortcut) { shortcut.getExtra("controlsProfile", "0").toIntOrNull() ?: 0 }
    var includeControls by remember { mutableStateOf(false) }
    var includeAuthor by remember { mutableStateOf(false) }
    var author by remember { mutableStateOf(PresetHub.savedAuthor(context)) }
    var code by remember { mutableStateOf("") }
    var qr by remember { mutableStateOf<Bitmap?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    Text(uiStr(R.string.l_ps_export), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    Text(uiStr(R.string.l_ps_export_hint), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(uiStr(R.string.l_ps_settings), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        GlassSwitch(checked = includeSettings, onCheckedChange = { includeSettings = it })
    }
    if (controlsId > 0) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(uiStr(R.string.l_ps_controls), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            GlassSwitch(checked = includeControls, onCheckedChange = { includeControls = it })
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(uiStr(R.string.l_ps_author), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        GlassSwitch(checked = includeAuthor, onCheckedChange = { includeAuthor = it })
    }
    if (includeAuthor) {
        GlassTextField(author, { author = it.take(40) }, Modifier.fillMaxWidth(), singleLine = true,
            label = uiStr(R.string.l_ps_author_name))
    }
    GlassButton(
        enabled = !busy,
        onClick = {
            if (!includeSettings && !includeControls) {
                message = uiStr(R.string.l_ps_error_no_data)
                return@GlassButton
            }
            if (includeAuthor && author.isBlank()) {
                message = uiStr(R.string.l_ps_author_missing)
                return@GlassButton
            }
            message = ""
            busy = true
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        val controls = if (includeControls) CommunityPreset.controlsOfProfile(context, controlsId) else null
                        val version = runCatching {
                            context.packageManager.getPackageInfo(context.packageName, 0).versionName
                        }.getOrNull().orEmpty()
                        if (includeSettings) {
                            val preset = CommunityPreset.capture(
                                context, shortcut, title = "", notes = "",
                                author = if (includeAuthor) author else "",
                                includeArgs = false, appVersion = version, token = "",
                                includeSettings = true, controls = controls,
                            )
                            PresetShareCode.encode(preset, includeAuthor)
                        } else {
                            PresetShareCode.encodeControls(controls ?: return@runCatching "", shortcut.name, author, includeAuthor)
                        }
                    }.getOrDefault("")
                }
                busy = false
                if (text.isBlank()) {
                    message = uiStr(R.string.l_ps_error_no_data)
                } else {
                    code = text
                    qr = withContext(Dispatchers.IO) { PresetShareCode.qr(text) }
                }
            }
        },
        modifier = Modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(12.dp)
    ) { Text(uiStr(R.string.l_ps_make_code), fontWeight = FontWeight.SemiBold) }
    if (message.isNotBlank()) Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)

    if (code.isNotBlank()) {
        GlassTextField(
            value = code,
            onValueChange = {},
            modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp, max = 160.dp),
            readOnly = true,
            label = uiStr(R.string.l_ps_code),
            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton(onClick = {
                context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(
                    ClipData.newPlainText("WinScaler preset", code)
                )
                Toast.makeText(context, uiStr(R.string.l_ps_copied), Toast.LENGTH_SHORT).show()
            }, modifier = Modifier.weight(1f), style = GlassButtonStyle.Neutral) {
                Icon(Icons.Outlined.ContentCopy, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                Text(uiStr(R.string.l_ps_copy))
            }
            GlassButton(onClick = { qr = if (qr == null) PresetShareCode.qr(code) else null }, modifier = Modifier.weight(1f), style = GlassButtonStyle.Neutral) {
                Icon(Icons.Outlined.QrCode2, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                Text(uiStr(R.string.l_ps_qr))
            }
        }
        val image = qr
        if (image != null) {
            Text(uiStr(R.string.l_ps_qr), style = MaterialTheme.typography.labelLarge)
            Image(image.asImageBitmap(), null, Modifier.fillMaxWidth().height(260.dp))
        } else {
            Text(uiStr(R.string.l_ps_qr_too_large), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    Text(uiStr(R.string.l_ps_share_code), style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun PreviewCard(pkg: PresetShareCode.Package, target: Shortcut?) {
    val settings = pkg.preset?.settings.orEmpty()
    val controlsName = pkg.controls?.optString("name").orEmpty().ifBlank { pkg.preset?.controlsName.orEmpty() }
    val controlsCount = pkg.controls?.optJSONArray("elements")?.length() ?: pkg.preset?.controlsElements ?: 0
    val type = when {
        pkg.hasSettings && pkg.hasControls -> uiStr(R.string.l_ps_type_both)
        pkg.hasControls -> uiStr(R.string.l_ps_type_controls)
        else -> uiStr(R.string.l_ps_type_preset)
    }
    GlassSurface(shape = RoundedCornerShape(12.dp), strong = false) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(uiStr(R.string.l_ps_preview), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(pkg.name.ifBlank { "—" }, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(uiStr(R.string.l_ps_type) + ": " + type, style = MaterialTheme.typography.bodySmall)
            if (pkg.game.isNotBlank()) Text(uiStr(R.string.l_ps_game) + ": " + pkg.game,
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (pkg.author.isNotBlank()) Text(pkg.author, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (target != null && pkg.game.isNotBlank() &&
                !pkg.game.equals(target.name, ignoreCase = true) &&
                CommunityPreset.gameKey(pkg.game) != CommunityPreset.gameKey(target.name)) {
                Text(uiStr(R.string.l_ps_other_game, pkg.game, target.name), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error)
            }
            if (settings.isNotEmpty()) {
                Text(uiStr(R.string.l_ps_changes), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                settings.forEach { (k, v) ->
                    val old = target?.let { CommunityPreset.effective(it, k).orEmpty() }.orEmpty()
                    Text(CommunityPreset.label(k), style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text((old.ifBlank { "—" }).take(120) + "  →  " + v.take(120),
                        style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                }
            } else {
                Text(uiStr(R.string.l_ps_no_changes), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (pkg.hasControls) Text(uiStr(R.string.l_ps_controls_summary, controlsName.ifBlank { "Controls" }, controlsCount),
                style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun errorText(error: PresetShareCode.Error): String = when (error) {
    PresetShareCode.Error.EMPTY -> uiStr(R.string.l_ps_error_empty)
    PresetShareCode.Error.TOO_LARGE -> uiStr(R.string.l_ps_error_too_large)
    PresetShareCode.Error.BAD_BASE64 -> uiStr(R.string.l_ps_error_bad_base64)
    PresetShareCode.Error.BAD_JSON -> uiStr(R.string.l_ps_error_bad_json)
    PresetShareCode.Error.VERSION -> uiStr(R.string.l_ps_error_version)
    PresetShareCode.Error.NO_DATA -> uiStr(R.string.l_ps_error_no_data)
    PresetShareCode.Error.QR -> uiStr(R.string.l_ps_error_qr)
}

private fun loadSampled(context: Context, uri: Uri): Bitmap? = runCatching {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
}.getOrNull()
