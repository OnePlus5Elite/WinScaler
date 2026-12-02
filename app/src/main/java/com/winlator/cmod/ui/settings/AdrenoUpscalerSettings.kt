package com.winlator.cmod.ui.settings

import android.content.Context
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.winlator.cmod.core.Fsr4NpuManager
import com.winlator.cmod.core.GPUInformation
import androidx.compose.ui.Modifier

private val adrenoUpscalerModes = linkedMapOf(
    Fsr4NpuManager.MODE_OFF to "Off",
    Fsr4NpuManager.MODE_DLSS to "DLSS compatibility (RTX 2060 profile)",
    Fsr4NpuManager.MODE_XESS_FSR to "FSR 2 / FSR 3 (no GPU profile spoof)"
)

private val adrenoUpscalerBackends = linkedMapOf(
    Fsr4NpuManager.BACKEND_FSR3_GPU to "FSR 3.1 (Adreno GPU)",
    Fsr4NpuManager.BACKEND_FSR4_1_LITE_GPU to "FSR 4.1.2 Lite (Adreno GPU)",
    Fsr4NpuManager.BACKEND_FSR4_1_FULL_GPU to "FSR 4.1.1 Full (Adreno GPU)"
)

@Composable
internal fun AdrenoUpscalerCard(
    context: Context,
    mode: String,
    backend: String,
    sharpness: Int,
    onMode: (String) -> Unit,
    onBackend: (String) -> Unit,
    onSharpness: (Int) -> Unit
) {
    if (!GPUInformation.isAdrenoGPU(context)) return
    SettingsCard {
        SettingMappedChoice("DLSS / FSR game upscaler", mode, adrenoUpscalerModes, onMode)
        if (mode != Fsr4NpuManager.MODE_OFF) {
            SettingsDivider()
            SettingMappedChoice("Upscaling backend", backend, adrenoUpscalerBackends, onBackend)
            SettingsDivider()
            SettingChoice("Upscaler sharpness", "${Fsr4NpuManager.normalizeSharpnessPct(sharpness)}%", listOf("0%", "25%", "50%", "75%", "100%")) {
                onSharpness(it.removeSuffix("%").toIntOrNull() ?: Fsr4NpuManager.DEFAULT_SHARPNESS_PCT)
            }
            Text(
                "DLSS calls are routed to the selected FSR backend. Vulkan games need a compatible Adreno driver.",
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
