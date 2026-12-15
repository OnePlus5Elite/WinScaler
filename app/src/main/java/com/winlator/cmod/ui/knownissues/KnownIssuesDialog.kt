package com.winlator.cmod.ui.knownissues

import android.content.Context
import android.widget.Toast
import androidx.activity.ComponentDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.winlator.cmod.R
import com.winlator.cmod.community.KnownIssue
import com.winlator.cmod.community.KnownIssues
import com.winlator.cmod.community.PresetApply
import com.winlator.cmod.container.Shortcut
import com.winlator.cmod.ui.components.showEdgeToEdge
import com.winlator.cmod.ui.glass.GlassButton
import com.winlator.cmod.ui.glass.GlassButtonStyle
import com.winlator.cmod.ui.glass.GlassChip
import com.winlator.cmod.ui.glass.GlassDialog
import com.winlator.cmod.ui.glass.GlassHeaderSurface
import com.winlator.cmod.ui.glass.GlassScreen
import com.winlator.cmod.ui.glass.GlassSurface
import com.winlator.cmod.ui.glass.GlassTextField
import com.winlator.cmod.ui.glass.contentFadeEdges
import com.winlator.cmod.ui.uiStr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The known issues of one game, or the whole database when [shortcut] is null.
 * Recommendations are applied through [PresetApply], with the same backup / undo as a preset.
 */
object KnownIssuesDialog {
    @JvmStatic
    fun show(context: Context, shortcut: Shortcut?) {
        val dialog = ComponentDialog(context)
        dialog.showEdgeToEdge { KnownIssuesScreen(shortcut, dialog::dismiss) }
    }
}

@Composable
private fun KnownIssuesScreen(shortcut: Shortcut?, close: () -> Unit) {
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    var refreshing by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("all") }
    var undoState by remember { mutableIntStateOf(0) }

    val issues = remember(shortcut, refreshTick) {
        if (shortcut != null) KnownIssues.forShortcut(context, shortcut) else KnownIssues.all(context)
    }
    val game = remember(shortcut, refreshTick) {
        if (shortcut != null) KnownIssues.gameTitle(context, shortcut).ifBlank { shortcut.name } else ""
    }
    val canUndo = remember(shortcut, undoState) { shortcut != null && PresetApply.canUndo(shortcut) }
    val appliedLabel = remember(shortcut, undoState) { shortcut?.let(PresetApply::appliedLabel).orEmpty() }

    LaunchedEffect(Unit) {
        refreshing = true
        val changed = withContext(Dispatchers.IO) { KnownIssues.refresh(context) }
        refreshing = false
        if (changed) refreshTick++
    }

    val filtered = issues.filter { issue ->
        (status == "all" || issue.status == status) &&
            (query.isBlank() ||
                issue.gameTitle.contains(query, ignoreCase = true) ||
                issue.title.contains(query, ignoreCase = true) ||
                issue.description.contains(query, ignoreCase = true))
    }

    BackHandler { close() }

    GlassScreen(modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
        GlassHeaderSurface {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = close) { Icon(Icons.Outlined.ArrowBack, uiStr(R.string.l_lib_back)) }
                Column(Modifier.weight(1f)) {
                    Text(
                        if (shortcut == null) uiStr(R.string.l_ki_database) else uiStr(R.string.l_ki_known_issues),
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        if (shortcut != null) game else uiStr(R.string.l_ki_count, issues.size),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                if (refreshing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(.5f))

        GlassTextField(
            value = query,
            onValueChange = { query = it.take(80) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            singleLine = true,
            leadingIcon = { Icon(Icons.Outlined.Search, null, Modifier.size(20.dp)) },
            placeholder = uiStr(R.string.l_ki_search_hint)
        )
        val chipScroll = remember { ScrollState(0) }
        LaunchedEffect(Unit) { chipScroll.scrollTo(0) }
        Box(
            Modifier.fillMaxWidth().drawWithContent {
                drawContent()
                val fade = 22.dp.toPx()
                drawRect(brush = Brush.horizontalGradient(0f to Color.Transparent, 1f to Color.Black, startX = size.width - fade, endX = size.width), blendMode = BlendMode.DstIn)
            }
        ) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(chipScroll).padding(start = 16.dp, end = 26.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassChip(label = uiStr(R.string.l_ki_all), selected = status == "all", onClick = { status = "all" })
                GlassChip(label = uiStr(R.string.l_ki_status_works), selected = status == "works", onClick = { status = "works" })
                GlassChip(label = uiStr(R.string.l_ki_status_partial), selected = status == "partial", onClick = { status = "partial" })
                GlassChip(label = uiStr(R.string.l_ki_status_broken), selected = status == "broken", onClick = { status = "broken" })
            }
        }

        if (canUndo && shortcut != null) {
            GlassSurface(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), shape = RoundedCornerShape(12.dp),
                strong = false) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(uiStr(R.string.l_ki_active), fontWeight = FontWeight.SemiBold)
                        Text(appliedLabel, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    GlassButton(onClick = {
                        if (PresetApply.undo(shortcut)) Toast.makeText(context, uiStr(R.string.l_ki_restored), Toast.LENGTH_SHORT).show()
                        undoState++
                    }, style = GlassButtonStyle.Neutral) { Text(uiStr(R.string.l_ki_undo)) }
                }
            }
        }

        when {
            issues.isEmpty() -> EmptyState(
                icon = Icons.Outlined.CheckCircle,
                title = uiStr(R.string.l_ki_no_known_issues),
                hint = uiStr(R.string.l_ki_no_known_issues_hint)
            )
            filtered.isEmpty() -> EmptyState(
                icon = Icons.Outlined.Search,
                title = uiStr(R.string.l_ki_no_results),
                hint = uiStr(R.string.l_ki_no_results_hint)
            )
            else -> LazyColumn(
                Modifier.fillMaxSize().contentFadeEdges(top = 8.dp, bottom = 14.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(uiStr(R.string.l_ki_hint), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                items(filtered, key = { it.id }) { issue ->
                    IssueCard(shortcut, issue, showGame = shortcut == null, onApplied = { undoState++ })
                }
            }
        }
        }
    }
}

@Composable
private fun EmptyState(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, hint: String) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun IssueCard(shortcut: Shortcut?, issue: KnownIssue, showGame: Boolean, onApplied: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preview = remember(shortcut, issue) {
        if (shortcut == null) emptyList() else KnownIssues.preview(shortcut, issue)
    }
    var busy by remember { mutableStateOf<String?>(null) }
    var report by remember { mutableStateOf<List<String>?>(null) }
    var confirm by remember { mutableStateOf(false) }
    val rec = issue.recommendation
    val base = Color(0xFF121A28)
    val cardBg = base.copy(alpha = 0.82f)
    val secondary = ensureContrast(Color.White.copy(alpha = 0.82f), cardBg, 4.5f)
    val tertiary = ensureContrast(Color.White.copy(alpha = 0.72f), cardBg, 3f)

    GlassSurface(shape = RoundedCornerShape(12.dp), strong = true) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (showGame) {
                Text(issue.gameTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Metadata(issue)
            }
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(statusIcon(issue.status), null, Modifier.size(20.dp), tint = statusColor(issue.status))
                Text(issue.title, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                if (issue.example) ExampleBadge()
                StatusBadge(issue.status)
            }
            if (!showGame) Metadata(issue, color = tertiary)
            if (issue.description.isNotBlank()) Text(issue.description, style = MaterialTheme.typography.bodyMedium)
            if (issue.automatic) Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Build, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(6.dp))
                Text(uiStr(R.string.l_ki_automatic), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }

            if (rec != null) {
                GlassSurface(shape = RoundedCornerShape(10.dp), strong = false, fillAlphaOverride = 0.22f) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(uiStr(R.string.l_ki_recommendation), style = MaterialTheme.typography.labelLarge,
                            color = secondary, fontWeight = FontWeight.SemiBold)
                        if (rec.title.isNotBlank()) Text(rec.title, fontWeight = FontWeight.SemiBold)
                        if (rec.notes.isNotBlank()) Text(rec.notes, style = MaterialTheme.typography.bodyMedium)
                        if (preview.isNotEmpty()) {
                            Text(uiStr(R.string.l_ki_changes), style = MaterialTheme.typography.labelMedium,
                                color = secondary)
                            preview.forEach { change -> ChangeRow(change.label, change.old, change.new) }
                        } else if (shortcut == null && rec.settings.isNotEmpty()) {
                            Text(uiStr(R.string.l_ki_open_game_to_apply), style = MaterialTheme.typography.bodySmall,
                                color = secondary)
                        }
                        if (shortcut != null) {
                            GlassButton(
                                enabled = busy == null && preview.isNotEmpty(),
                                onClick = { confirm = true }
                            ) { Text(uiStr(R.string.l_ki_apply)) }
                        }
                    }
                }
            }

            busy?.let { msg ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(msg, style = MaterialTheme.typography.bodySmall)
                }
            }
            report?.let { lines ->
                GlassSurface(shape = RoundedCornerShape(10.dp), strong = false, fillAlphaOverride = 0.20f) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        lines.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        }
    }

    if (confirm && shortcut != null) {
        GlassDialog(
            onDismissRequest = { confirm = false },
            title = { Text(uiStr(R.string.l_ki_confirm_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    rec?.notes?.takeIf { it.isNotBlank() }?.let { Text(it) }
                    preview.forEach { change -> ChangeRow(change.label, change.old, change.new) }
                }
            },
            confirmButton = {
                GlassButton(onClick = {
                    confirm = false
                    val preset = KnownIssues.buildPreset(shortcut, issue)
                    if (preset == null) {
                        Toast.makeText(context, uiStr(R.string.l_ki_nothing_to_apply), Toast.LENGTH_SHORT).show()
                        return@GlassButton
                    }
                    scope.launch {
                        busy = uiStr(R.string.l_ki_checking)
                        report = runCatching {
                            withContext(Dispatchers.IO) {
                                PresetApply.apply(context, shortcut, preset, withControls = false) { msg ->
                                    scope.launch { busy = msg }
                                }
                            }
                        }.getOrElse { listOf(uiStr(R.string.l_ki_failed, it.message ?: it.javaClass.simpleName)) }
                        busy = null
                        Toast.makeText(context, uiStr(R.string.l_ki_applied, shortcut.name), Toast.LENGTH_SHORT).show()
                        onApplied()
                    }
                }) { Text(uiStr(R.string.l_ki_apply)) }
            },
            dismissButton = {
                GlassButton(onClick = { confirm = false }, style = GlassButtonStyle.Neutral) { Text(uiStr(R.string.l_ki_cancel)) }
            }
        )
    }
}

@Composable
private fun Metadata(issue: KnownIssue, color: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f)) {
    val parts = ArrayList<String>()
    if (issue.gameVersion.isNotBlank() && issue.gameVersion != "any") {
        parts += uiStr(R.string.l_ki_game_version, issue.gameVersion)
    }
    issue.steamAppId?.let { parts += uiStr(R.string.l_ki_appid, it.toString()) }
    if (issue.checked.isNotBlank()) parts += uiStr(R.string.l_ki_checked, issue.checked)
    if (parts.isNotEmpty()) {
        Text(parts.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@Composable
private fun ChangeRow(key: String, old: String, new: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(key, style = MaterialTheme.typography.labelMedium, fontFamily = FontFamily.Monospace,
            color = Color.White.copy(alpha = 0.82f))
        Text(
            (old.ifBlank { "—" }) + "  →  " + new.ifBlank { "—" },
            style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, maxLines = 3, overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StatusBadge(status: String) {
    val base = statusColor(status)
    val bg = Color(0xFF121A28).copy(alpha = 0.92f)
    val tintBg = blendOver(base.copy(alpha = 0.22f), bg)
    val textColor = ensureContrast(base, tintBg, 4.5f)
    val text = when (status) {
        "works" -> uiStr(R.string.l_ki_status_works)
        "broken" -> uiStr(R.string.l_ki_status_broken)
        else -> uiStr(R.string.l_ki_status_partial)
    }
    Surface(shape = RoundedCornerShape(6.dp), color = tintBg, contentColor = textColor,
        border = BorderStroke(1.dp, base.copy(alpha = 0.55f))) {
        Text(text, Modifier.padding(horizontal = 7.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold)
    }
}

private fun blendOver(fg: Color, background: Color): Color {
    val a = fg.alpha + background.alpha * (1f - fg.alpha)
    if (a <= 0f) return Color.Transparent
    return Color(
        red = (fg.red * fg.alpha + background.red * background.alpha * (1f - fg.alpha)) / a,
        green = (fg.green * fg.alpha + background.green * background.alpha * (1f - fg.alpha)) / a,
        blue = (fg.blue * fg.alpha + background.blue * background.alpha * (1f - fg.alpha)) / a,
        alpha = a
    )
}

@Composable
private fun ExampleBadge() {
    Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer) {
        Text(uiStr(R.string.l_ki_example), Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
    }
}

private fun statusIcon(status: String) = when (status) {
    "works" -> Icons.Outlined.CheckCircle
    else -> Icons.Outlined.WarningAmber
}

private fun statusColor(status: String): Color = when (status) {
    "works" -> Color(0xFF5FD97A)
    "broken" -> Color(0xFFFF7B72)
    else -> Color(0xFFFFB84D)
}

private fun ensureContrast(fg: Color, bg: Color, minRatio: Float): Color {
    var c = fg
    repeat(20) {
        if (contrastRatio(c, bg) >= minRatio) return c
        c = Color(
            red = (c.red + (1f - c.red) * 0.12f).coerceIn(0f, 1f),
            green = (c.green + (1f - c.green) * 0.12f).coerceIn(0f, 1f),
            blue = (c.blue + (1f - c.blue) * 0.12f).coerceIn(0f, 1f),
            alpha = c.alpha
        )
    }
    return c
}

private fun contrastRatio(a: Color, b: Color): Float {
    val l1 = luminance(a) + 0.05f
    val l2 = luminance(b) + 0.05f
    return if (l1 > l2) l1 / l2 else l2 / l1
}

private fun luminance(c: Color): Float {
    fun ch(v: Float): Float = if (v <= 0.03928f) v / 12.92f else Math.pow(((v + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
    return 0.2126f * ch(c.red) + 0.7152f * ch(c.green) + 0.0722f * ch(c.blue)
}
