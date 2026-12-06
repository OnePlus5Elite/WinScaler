package com.winlator.cmod.ui.shortcut

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.winlator.cmod.OptiScalerManager
import com.winlator.cmod.R
import com.winlator.cmod.container.Shortcut
import com.winlator.cmod.ui.settings.SettingsCard
import com.winlator.cmod.ui.settings.SettingsDivider
import com.winlator.cmod.ui.settings.SettingToggle
import com.winlator.cmod.ui.uiStr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun OptiScalerCard(shortcut: Shortcut) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var enabled by remember(shortcut.file.path) { mutableStateOf(OptiScalerManager.isEnabled(shortcut)) }
    val supported by produceState<Boolean?>(null, shortcut.file.path) {
        value = withContext(Dispatchers.IO) { OptiScalerManager.isOfficiallySupported(context, shortcut) }
    }

    SettingsCard {
        SettingToggle(uiStr(R.string.l_os_use), enabled) { on ->
            if (on && OptiScalerManager.getPackageUri(context) == null) {
                Toast.makeText(context, R.string.l_os_no_archive, Toast.LENGTH_LONG).show()
                return@SettingToggle
            }
            enabled = on
            OptiScalerManager.setEnabled(shortcut, on)
            if (!on) {
                scope.launch(Dispatchers.IO) {
                    val folder = OptiScalerManager.resolveTarget(shortcut)?.folder ?: return@launch
                    if (OptiScalerManager.backupFolder(folder).isDirectory &&
                        !OptiScalerManager.restoreForShortcut(shortcut)
                    ) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, R.string.l_os_restore_failed, Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        }
        Text(
            uiStr(R.string.l_os_use_hint),
            Modifier.padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SettingsDivider()
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (supported) {
                null -> Text(
                    uiStr(R.string.l_os_checking),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                true -> {
                    Icon(Icons.Outlined.CheckCircle, null, Modifier.size(20.dp), tint = Color(0xFF4CAF50))
                    Text(
                        uiStr(R.string.l_os_supported),
                        Modifier.padding(start = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF4CAF50)
                    )
                }
                false -> Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.WarningAmber, null, Modifier.size(20.dp), tint = Color(0xFFFFB300))
                        Text(
                            uiStr(R.string.l_os_not_supported),
                            Modifier.padding(start = 8.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFFFB300)
                        )
                    }
                }
            }
        }
    }
}
