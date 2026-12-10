package com.winlator.cmod.ui.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Language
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.winlator.cmod.R
import com.winlator.cmod.ui.UiStrings
import com.winlator.cmod.ui.components.ChoiceOption
import com.winlator.cmod.ui.components.ChoiceSheet

/** The app's own language (Android 13+ per-app language; AppCompat stores it on older phones). */
object AppLanguageSettings {
    /** "" follows the phone's language. */
    val supportedTags: List<String> = listOf(
        "", "en", "ru", "de", "es", "fr", "it", "pt", "pt-BR", "ro", "pl", "uk",
        "tr", "da", "sv", "no", "fi", "hi", "th", "ja", "ko", "zh-CN", "zh-TW"
    )

    fun current(): String {
        val tag = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore(',')
        return supportedTags.asSequence()
            .filter { it.isNotEmpty() }
            .sortedByDescending { it.length }
            .firstOrNull { tag.equals(it, ignoreCase = true) || tag.startsWith("$it-", ignoreCase = true) }
            ?: ""
    }

    fun select(tag: String) {
        require(tag in supportedTags)
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
        UiStrings.invalidate()
    }
}

@Composable
fun AppLanguagePreferenceCard() {
    val configuration = LocalConfiguration.current
    var selected by remember(configuration) { mutableStateOf(AppLanguageSettings.current()) }
    var open by remember { mutableStateOf(false) }
    val labels = AppLanguageSettings.supportedTags.associateWith { tag ->
        stringResource(
            when (tag) {
                "" -> R.string.app_language_system
                "en" -> R.string.app_language_english
                "ru" -> R.string.app_language_russian
                "de" -> R.string.app_language_german
                "es" -> R.string.app_language_spanish
                "fr" -> R.string.app_language_french
                "it" -> R.string.app_language_italian
                "pt" -> R.string.app_language_portuguese
                "pt-BR" -> R.string.app_language_brazilian_portuguese
                "ro" -> R.string.app_language_romanian
                "pl" -> R.string.app_language_polish
                "uk" -> R.string.app_language_ukrainian
                "tr" -> R.string.app_language_turkish
                "da" -> R.string.app_language_danish
                "sv" -> R.string.app_language_swedish
                "no" -> R.string.app_language_norwegian
                "fi" -> R.string.app_language_finnish
                "hi" -> R.string.app_language_hindi
                "th" -> R.string.app_language_thai
                "ja" -> R.string.app_language_japanese
                "ko" -> R.string.app_language_korean
                "zh-CN" -> R.string.app_language_chinese_simplified
                "zh-TW" -> R.string.app_language_chinese_traditional
                else -> R.string.app_language_system
            }
        )
    }
    com.winlator.cmod.ui.glass.GlassPreferenceCard(onClick = { open = true }) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            com.winlator.cmod.ui.glass.GlassIconPlate(Modifier.size(40.dp), RoundedCornerShape(14.dp)) {
                Icon(Icons.Outlined.Language, contentDescription = null, modifier = Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.app_language), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(labels[selected] ?: labels.getValue(""), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurface)
        }
    }
    if (open) {
        ChoiceSheet(
            title = stringResource(R.string.app_language),
            options = AppLanguageSettings.supportedTags.map { ChoiceOption(it, labels.getValue(it)) },
            selected = selected,
            onPick = {
                open = false
                if (it.value != selected) {
                    selected = it.value
                    AppLanguageSettings.select(it.value)
                }
            },
            onDismiss = { open = false }
        )
    }
}
