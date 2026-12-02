package com.winlator.cmod.ui.settings

import android.content.Context
import androidx.compose.runtime.Composable
import com.winlator.cmod.core.GPUInformation

@Composable
internal fun AdrenoUpscalerCard(
    context: Context,
    mode: String,
    backend: String,
    power: String,
    npuSync: String,
    sharpness: Int,
    onMode: (String) -> Unit,
    onBackend: (String) -> Unit,
    onPower: (String) -> Unit,
    onNpuSync: (String) -> Unit,
    onSharpness: (Int) -> Unit
) {
    if (!GPUInformation.isAdrenoGPU(context)) return
    Fsr4NpuSettingsCard(
        mode = mode,
        power = power,
        engine = backend,
        npuSync = npuSync,
        sharpnessPct = sharpness,
        onModeChanged = onMode,
        onPowerChanged = onPower,
        onEngineChanged = onBackend,
        onNpuSyncChanged = onNpuSync,
        onSharpnessChanged = onSharpness
    )
}
