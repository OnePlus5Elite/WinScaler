package com.winlator.cmod.ui.theme

import com.winlator.cmod.ui.components.MotionSheet

import com.winlator.cmod.ui.L10nDict
import com.winlator.cmod.ui.uiStr
import com.winlator.cmod.R
import com.winlator.cmod.ui.components.selectionTileBorder
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun WinlatorThemeChoices(
    selected: WinlatorThemeType,
    onSelected: (WinlatorThemeType) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(9.dp)) {
        WinlatorThemeType.values().forEach { theme ->
            ThemeChoiceRow(
                theme = theme,
                selected = theme == selected,
                onClick = { onSelected(theme) }
            )
        }
    }
}

@Composable
private fun ThemeChoiceRow(
    theme: WinlatorThemeType,
    selected: Boolean,
    onClick: () -> Unit
) {
    val preview = themeBadge(theme)
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = MaterialTheme.colorScheme.selectionTileBorder(selected),
        tonalElevation = 0.dp
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ThemePreview(preview)
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(L10nDict.t(theme.displayName), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    L10nDict.t(theme.description),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun ThemePreview(colors: ThemePreviewColors) {
    Surface(
        modifier = Modifier.size(48.dp),
        shape = RoundedCornerShape(12.dp),
        color = colors.background,
        border = BorderStroke(1.dp, colors.outline)
    ) {
        Box(Modifier.padding(8.dp)) {
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .size(18.dp)
                    .background(colors.surface, RoundedCornerShape(5.dp))
            )
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(15.dp)
                    .background(colors.accent, CircleShape)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WinlatorThemePreferenceCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val current = WinlatorThemeManager.currentTheme()
    var expanded by remember { mutableStateOf(false) }

    com.winlator.cmod.ui.glass.GlassPreferenceCard(modifier = modifier, onClick = { expanded = true }) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Palette, contentDescription = null, modifier = Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(uiStr(R.string.l_lbl_theme), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                Text(L10nDict.t(current.displayName), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
        }
    }

    if (expanded) {
        MotionSheet(onDismissRequest = { expanded = false }, containerColor = MaterialTheme.colorScheme.background) { _ ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(uiStr(R.string.l_thm_appearance), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    L10nDict.t(current.description),
                    modifier = Modifier.padding(top = 4.dp, bottom = 14.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.size(12.dp))
                WinlatorThemeSummary(current)
                Spacer(Modifier.size(16.dp))
                AccentPalette(current)
                Spacer(Modifier.size(16.dp))
                GlassPalette(context)
            }
        }
    }
}

/** The single, fixed look of WinScaler: shown without any choice. */
@Composable
private fun WinlatorThemeSummary(theme: WinlatorThemeType) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ThemePreview(themeBadge(theme))
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(L10nDict.t(theme.displayName), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    L10nDict.t(theme.description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun GlassPalette(context: android.content.Context) {
    var glassEnabled by remember { mutableStateOf(com.winlator.cmod.ui.glass.GlassPrefs.isEnabled(context)) }
    var glassSimple by remember { mutableStateOf(com.winlator.cmod.ui.glass.GlassPrefs.isSimple(context)) }
    Text(uiStr(R.string.l_thm_liquid_glass), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    Text(
        uiStr(R.string.l_thm_liquid_glass_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
    )
    GlassToggleRow(
        title = uiStr(R.string.l_thm_liquid_glass),
        subtitle = null,
        checked = glassEnabled,
        onCheckedChange = {
            glassEnabled = it
            com.winlator.cmod.ui.glass.GlassPrefs.setEnabled(context, it)
            (context as? com.winlator.cmod.MainActivity)?.refreshGlassHeader()
        }
    )
    Spacer(Modifier.size(8.dp))
    GlassToggleRow(
        title = uiStr(R.string.l_thm_glass_simple),
        subtitle = uiStr(R.string.l_thm_glass_simple_hint),
        checked = glassSimple,
        enabled = glassEnabled,
        onCheckedChange = {
            glassSimple = it
            com.winlator.cmod.ui.glass.GlassPrefs.setSimple(context, it)
        }
    )
}

@Composable
private fun GlassToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val alpha = if (enabled) 1f else 0.45f
    Surface(
        onClick = { if (enabled) onCheckedChange(!checked) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f))
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha))
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha), modifier = Modifier.padding(top = 2.dp))
                }
            }
            androidx.compose.material3.Switch(checked = checked, onCheckedChange = { if (enabled) onCheckedChange(it) }, enabled = enabled)
        }
    }
}

/**
 * The tile next to a theme's name: not the theme's exact colours (the dark ones are all near-black
 * and looked alike, worst on the white theme) but a clear colour for each, so they tell apart at a
 * glance: white, charcoal, pure black, and a strong blue / red / purple / green.
 */
private fun themeBadge(theme: WinlatorThemeType): ThemePreviewColors =
    ThemePreviewColors(Color(0xFF000000), Color(0xFF1C1C1C), Color(0xFFFFFFFF), Color(0xFF3A3A3A))

internal data class ThemePreviewColors(
    val background: Color,
    val surface: Color,
    val accent: Color,
    val outline: Color
)

internal fun winlatorThemePreview(theme: WinlatorThemeType): ThemePreviewColors =
    ThemePreviewColors(
        background = Color.Black, surface = Color(0xFF080808),
        accent = Color.White, outline = Color(0xFF2A2A2A)
    )

/** Accent colour palette: buttons, switches and selection. 0 is the theme's default. */
@Composable
private fun AccentPalette(theme: WinlatorThemeType) {
    val context = LocalContext.current
    Text(uiStr(R.string.l_thm_accent), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    Text(uiStr(R.string.l_thm_accent_hint), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp, bottom = 10.dp))
    Swatches(
        values = listOf(0) + WINLATOR_ACCENTS,
        selected = WinlatorThemeManager.accent,
        colorOf = { if (it == 0) winlatorThemePreview(theme).accent else accentFor(it, false) },
        onPick = { WinlatorThemeManager.setAccent(context, it) },
        wheelTitle = uiStr(R.string.l_thm_accent)
    )
}

/**
 * Round colour swatches, 7 per row; 0 is the "A" (automatic) swatch. A colour picked on the
 * wheel shows as its own swatch; the rainbow swatch at the end opens the wheel.
 */
@Composable
private fun Swatches(
    values: List<Int>, selected: Int, colorOf: (Int) -> Color, onPick: (Int) -> Unit,
    wheelTitle: String = uiStr(R.string.l_thm_wheel)
) {
    var wheel by remember { mutableStateOf(false) }
    val custom = selected != 0 && selected !in values
    val items: List<Int?> = values + (if (custom) listOf(selected) else emptyList()) + listOf(null)
    val ring = MaterialTheme.colorScheme.onBackground
    val idle = MaterialTheme.colorScheme.outlineVariant
    items.chunked(7).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { argb ->
                if (argb == null) {
                    Box(Modifier.size(38.dp).swatchFrame(false, ring, idle).clickable { wheel = true },
                        contentAlignment = Alignment.Center) {
                        RainbowSwatch(Modifier.size(36.dp))
                    }
                } else {
                val color = if (argb == selected && custom) Color(argb) else colorOf(argb)
                val isOn = selected == argb
                val ink = if (color.luminance() > 0.45f) Color.Black else Color.White
                Box(
                    Modifier.size(38.dp)
                        .background(color, CircleShape)
                        .swatchFrame(isOn, ring, idle)
                        .clickable { onPick(argb) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isOn) Icon(Icons.Outlined.Check, null, tint = ink, modifier = Modifier.size(18.dp))
                }
                }
            }
        }
    }
    if (wheel) ColorWheelDialog(wheelTitle, selected, onDismiss = { wheel = false }, onPick = onPick)
}
