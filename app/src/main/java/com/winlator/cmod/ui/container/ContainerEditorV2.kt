@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.winlator.cmod.ui.container

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import com.winlator.cmod.ui.components.LocalSettingsPaneBounds

import com.winlator.cmod.ui.uiStr
import com.winlator.cmod.ui.components.GlossaryButton
import com.winlator.cmod.ui.components.CollapsibleHudMetricTiles
import com.winlator.cmod.session.MediaDecoder
import com.winlator.cmod.ui.settings.BcnConfigurationSetting
import com.winlator.cmod.ui.settings.VulkanExtensionsUsageHint
import com.winlator.cmod.ui.settings.ColorOrderSetting
import com.winlator.cmod.ui.settings.EditorAdvancedCard
import com.winlator.cmod.ui.settings.EditorCategoryTile
import com.winlator.cmod.ui.settings.WineD3dAdvancedSettings
import com.winlator.cmod.ui.settings.editorCategories
import com.winlator.cmod.ui.settings.rememberEditorLandscape
import com.winlator.cmod.ui.settings.turnipRenderingMode
import com.winlator.cmod.ui.settings.turnipRenderingModes
import com.winlator.cmod.ui.settings.withTurnipRenderingMode
import com.winlator.cmod.ui.settings.SettingHint
import com.winlator.cmod.ui.settings.SettingHints
import com.winlator.cmod.ui.runtime.MissingRuntimeActivity
import com.winlator.cmod.ui.settings.CodecsCard
import com.winlator.cmod.ui.settings.AdrenoUpscalerCard
import com.winlator.cmod.core.Fsr4NpuManager
import com.winlator.cmod.ui.shortcut.ShortcutDriveLettersEditorV2
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import com.winlator.cmod.ui.settings.PresetKind
import com.winlator.cmod.ui.settings.SettingSyncChoice
import com.winlator.cmod.ui.settings.SettingPresetChoice
import com.winlator.cmod.contents.DriverSources
import com.winlator.cmod.contents.ContentFileImport
import com.winlator.cmod.core.GpuProfileManager

import android.content.Context
import android.net.Uri
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import com.winlator.cmod.ui.landscapeRailInset
import com.winlator.cmod.ui.glass.GlassButton
import com.winlator.cmod.ui.glass.GlassButtonStyle
import com.winlator.cmod.ui.glass.GlassDialog
import com.winlator.cmod.ui.glass.GlassScreen
import com.winlator.cmod.ui.glass.GlassSurface
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.winlator.cmod.R
import com.winlator.cmod.box64.Box64Preset
import com.winlator.cmod.box64.Box64PresetManager
import com.winlator.cmod.container.Container
import com.winlator.cmod.container.ContainerManager
import com.winlator.cmod.container.WindowsStyle
import com.winlator.cmod.container.WindowsStyleManager
import com.winlator.cmod.contents.ContentsManager
import com.winlator.cmod.core.DefaultVersion
import com.winlator.cmod.core.FileUtils
import com.winlator.cmod.core.GPUInformation
import com.winlator.cmod.core.ImageUtils
import com.winlator.cmod.core.StringUtils
import com.winlator.cmod.core.WineInfo
import com.winlator.cmod.core.WineRegistryEditor
import com.winlator.cmod.core.WineThemeManager
import com.winlator.cmod.fexcore.FEXCorePreset
import com.winlator.cmod.fexcore.FEXCorePresetManager
import com.winlator.cmod.midi.MidiManager
import com.winlator.cmod.ui.settings.CpuSelectorRow
import com.winlator.cmod.ui.settings.DriverOption
import com.winlator.cmod.ui.settings.DxvkConfigurationSetting
import com.winlator.cmod.ui.settings.EnvironmentVariablesEditor
import com.winlator.cmod.ui.settings.GameFolderDllPreference
import com.winlator.cmod.ui.settings.SettingChoice
import com.winlator.cmod.ui.settings.SettingDriverChoice
import com.winlator.cmod.ui.settings.SettingWrapperChoice
import com.winlator.cmod.ui.settings.SettingInstallChoice
import com.winlator.cmod.ui.settings.SettingMappedChoice
import com.winlator.cmod.ui.settings.SettingText
import com.winlator.cmod.ui.settings.SettingToggle
import com.winlator.cmod.ui.settings.SettingWineRuntimeChoice
import com.winlator.cmod.ui.settings.SettingsCard
import com.winlator.cmod.ui.settings.SettingsCatalog
import com.winlator.cmod.ui.settings.SettingsDivider
import com.winlator.cmod.ui.settings.WineRuntimeOption
import com.winlator.cmod.ui.settings.cleanContainerEnvironment
import com.winlator.cmod.ui.settings.envPut
import com.winlator.cmod.ui.settings.envValue
import com.winlator.cmod.ui.settings.fexDiskCacheDefault
import com.winlator.cmod.ui.settings.installAdrenoDriver
import com.winlator.cmod.ui.settings.installRuntimeComponent
import com.winlator.cmod.ui.settings.installWineRuntimeComponent
import com.winlator.cmod.ui.settings.isTurnipDriver
import com.winlator.cmod.ui.settings.loadSettingsCatalog
import com.winlator.cmod.ui.settings.loadWineRuntimeOptions
import com.winlator.cmod.ui.settings.localeDisplayValue
import com.winlator.cmod.ui.settings.normalizeLocaleValue
import com.winlator.cmod.ui.settings.normalizeResolution
import com.winlator.cmod.ui.settings.readConfig
import com.winlator.cmod.ui.settings.writeConfig
import com.winlator.cmod.winhandler.WinHandler
import com.winlator.cmod.ui.components.SelectionFilterChip
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

private val containerComponentRowsV2 = listOf(
    "direct3d" to "Direct3D",
    "directsound" to "DirectSound",
    "directmusic" to "DirectMusic",
    "directshow" to "DirectShow",
    "directplay" to "DirectPlay",
    "xaudio" to "XAudio",
    "vcrun2010" to "Visual C++ 2010"
)

private class ContainerEditorStateV2(
    context: Context,
    manager: ContainerManager,
    val editing: Container?
) {
    private val preferredDriver = GpuProfileManager.defaultGraphicsDriverVersion(context)

    var runtime by mutableStateOf(editing?.wineVersion.orEmpty())
    var name by mutableStateOf(editing?.name ?: "Container-${manager.nextContainerId}")
    var screen by mutableStateOf(editing?.screenSize ?: Container.DEFAULT_SCREEN_SIZE)
    var audio by mutableStateOf(editing?.audioDriver ?: Container.DEFAULT_AUDIO_DRIVER)
    var oboeProfile by mutableStateOf(editing?.getExtra("oboeProfile", "low") ?: "low")
    var oboeApi by mutableStateOf(editing?.getExtra("oboeApi", "auto") ?: "auto")
    var oboeAdaptive by mutableStateOf((editing?.getExtra("oboeAdaptive", "1") ?: "1") != "0")
    var oboeExclusive by mutableStateOf((editing?.getExtra("oboeExclusive", "0") ?: "0") == "1")
    var hudMode by mutableIntStateOf(
        editing?.getExtra("hudMode", if (editing.isShowFPS) "1" else "0")?.toIntOrNull() ?: 0
    )
    var showFps by mutableStateOf(editing?.getExtra("hud_show_fps", "true") != "false")
    var showCpu by mutableStateOf(editing?.getExtra("hud_show_cpu", "true") != "false")
    var showGpu by mutableStateOf(editing?.getExtra("hud_show_gpu", "true") != "false")
    var showBatt by mutableStateOf(editing?.getExtra("hud_show_batt", "true") != "false")
    var showRam by mutableStateOf(editing?.getExtra("hud_show_ram", "true") != "false")
    var showRenderer by mutableStateOf(editing?.getExtra("hud_show_renderer", "true") != "false")
    var showGpuName by mutableStateOf(editing?.getExtra("hud_show_gpu_name", "true") != "false")
    var showCpuTemp by mutableStateOf(editing?.getExtra("hud_show_cpu_temp", "true") != "false")
    var showBatteryTemp by mutableStateOf(editing?.getExtra("hud_show_battery_temp", "true") != "false")
    var showChargeState by mutableStateOf(editing?.getExtra("hud_show_charge_state", "true") != "false")
    var showCpuClock by mutableStateOf(editing?.getExtra("hud_show_cpu_clock", "true") != "false")
    var showGpuTemp by mutableStateOf(editing?.getExtra("hud_show_gpu_temp", "true") != "false")
    var showGpuClock by mutableStateOf(editing?.getExtra("hud_show_gpu_clock", "true") != "false")
    var showLows by mutableStateOf(editing?.getExtra("hud_show_lows", "true") != "false")
    var locale by mutableStateOf(
        editing?.getLC_ALL().orEmpty().ifBlank {
            if (editing == null) {
                val system = Locale.getDefault()
                normalizeLocaleValue("${system.language}_${system.country}")
            } else ""
        }
    )
    var soundFont by mutableStateOf(editing?.getMIDISoundFont().orEmpty())
    var fullscreen by mutableStateOf(editing?.isFullscreenStretched ?: false)
    var desktopTheme by mutableStateOf(if (editing?.desktopTheme.orEmpty().startsWith("LIGHT", true)) "Light" else "Dark")
    var desktopBackground by mutableStateOf(if (editing?.desktopTheme.orEmpty().contains(",COLOR,", true)) "Solid Color" else "Image")
    var windowsStyle by mutableStateOf(WindowsStyle.normalize(editing?.windowsStyle))
    var windowsWallpaperUri by mutableStateOf<Uri?>(null)
    var windowsWallpaperToken by mutableIntStateOf(0)
    var windowsWallpaperStamp by mutableStateOf(WindowsStyleManager.wallpaperStamp(editing))
    var wallpaperStamp by mutableStateOf(
        WineThemeManager.getUserWallpaperFile(context).takeIf { it.isFile }?.lastModified() ?: 0L
    )
    var mouseWarp by mutableStateOf(editing?.getExtra("mouseWarpOverride", "disable") ?: "disable")
    var decoder by mutableStateOf(editing?.getExtra(MediaDecoder.KEY_BACKEND, MediaDecoder.BACKEND_GSTREAMER)?.ifBlank { MediaDecoder.BACKEND_GSTREAMER } ?: MediaDecoder.BACKEND_GSTREAMER)
    var softwareDecoding by mutableStateOf(editing?.getExtra(MediaDecoder.KEY_SOFTWARE_DECODING, "0") == "1")

    var renderer by mutableStateOf(
        if (editing?.isRendererNative == true) "EGL" else "Vulkan"
    )
    var rendererPresentMode by mutableStateOf(editing?.rendererPresentMode ?: "fifo")
    /** "x11" / "wayland" (experimental, Bannerlator's compositor). */
    var displayBackend by mutableStateOf(editing?.getExtra("displayBackend", "x11")?.ifBlank { "x11" } ?: "x11")
    var rendererDriver by mutableStateOf(editing?.rendererDriverId ?: "system")
    var filterMode by mutableIntStateOf(editing?.rendererFilterMode ?: 0)
    var upscalerPower by mutableStateOf(Fsr4NpuManager.resolvePower(editing, null))
    var upscalerNpuSync by mutableStateOf(Fsr4NpuManager.resolveNpuSync(editing, null))
    var upscalerMode by mutableStateOf(editing?.getExtra("fsr4NpuMode", com.winlator.cmod.core.Fsr4NpuManager.MODE_OFF) ?: com.winlator.cmod.core.Fsr4NpuManager.MODE_OFF)
    var upscalerBackend by mutableStateOf(editing?.getExtra("fsr4NpuEngine", com.winlator.cmod.core.Fsr4NpuManager.BACKEND_FSR4_1_LITE_GPU) ?: com.winlator.cmod.core.Fsr4NpuManager.BACKEND_FSR4_1_LITE_GPU)
    var upscalerSharpness by mutableIntStateOf(editing?.getExtra("fsr4Sharpness", "55")?.toIntOrNull() ?: 55)
    var surfaceFormat by mutableStateOf(editing?.getSurfaceFormat() ?: "auto")
    var trueDisplayX by mutableStateOf(editing?.getTrueDisplayX() ?: false)
    var displayXPerformanceMode by mutableStateOf(editing?.getDisplayXPerformanceMode() ?: true)
    var displayXPresentAtRefreshRate by mutableStateOf(editing?.getDisplayXPresentAtRefreshRate() ?: true)

    var graphicsDriver by mutableStateOf(
        editing?.graphicsDriver ?: if (preferredDriver == DefaultVersion.WRAPPER_ADRENO) {
            "freedreno"
        } else Container.DEFAULT_GRAPHICS_DRIVER
    )
    var graphicsConfig by mutableStateOf(
        (editing?.graphicsDriverConfig ?: GpuProfileManager.defaultGraphicsDriverConfig(context)).let { original ->
            if (readConfig(original, "version", ';').isBlank()) writeConfig(original, "version", preferredDriver, ';') else original
        }
    )
    var driverVersion by mutableStateOf(readConfig(graphicsConfig, "version", ';').ifBlank { preferredDriver })
    var rendererDriverFollowsVulkan by mutableStateOf(
        editing?.getExtra("rendererDriverFollowsVulkan")?.let { it == "1" }
            ?: (editing == null || editing.rendererDriverId == "system" || editing.rendererDriverId.equals(driverVersion, true))
    )
    var blacklistedExtensions by mutableStateOf(readConfig(graphicsConfig, "blacklistedExtensions", ';'))
    var vulkanVersion by mutableStateOf(readConfig(graphicsConfig, "vulkanVersion", ';').ifBlank { "1.3" })
    var gpuName by mutableStateOf(readConfig(graphicsConfig, "gpuName", ';').ifBlank { "Device" })
    var maxMemory by mutableStateOf(readConfig(graphicsConfig, "maxDeviceMemory", ';').ifBlank { "0" })
    var driverPresentMode by mutableStateOf(readConfig(graphicsConfig, "presentMode", ';').ifBlank { "mailbox" })
    var syncFrame by mutableStateOf(readConfig(graphicsConfig, "syncFrame", ';') == "1")
    var disablePresentWait by mutableStateOf(readConfig(graphicsConfig, "disablePresentWait", ';') == "1")
    var resourceType by mutableStateOf(readConfig(graphicsConfig, "resourceType", ';').ifBlank { "auto" })

    var wrapper by mutableStateOf(editing?.dxWrapper ?: Container.DEFAULT_DXWRAPPER)
    var wrapperConfig by mutableStateOf(editing?.dxWrapperConfig ?: Container.DEFAULT_DXWRAPPERCONFIG)
    val dxvkVersion get() = readConfig(wrapperConfig, "version", ',').ifBlank { DefaultVersion.DXVK }
    val vkd3dVersion get() = readConfig(wrapperConfig, "vkd3dVersion", ',').ifBlank { DefaultVersion.VKD3D }
    var ddrawWrapper by mutableStateOf(readConfig(wrapperConfig, "ddrawrapper", ',').ifBlank { "none" })

    var emulator by mutableStateOf(editing?.emulator ?: "FEXCore")
    var fexVersion by mutableStateOf(editing?.fexCoreVersion ?: DefaultVersion.FEXCORE)
    var boxVersion by mutableStateOf(editing?.box64Version ?: DefaultVersion.BOX64)
    var fexPreset by mutableStateOf(editing?.fexCorePreset ?: FEXCorePreset.INTERMEDIATE)
    var boxPreset by mutableStateOf(editing?.box64Preset ?: Box64Preset.COMPATIBILITY)

    var exclusive by mutableStateOf(editing?.isExclusiveXInput ?: true)
    var xinput by mutableStateOf(editing?.let { (it.inputType and WinHandler.FLAG_INPUT_TYPE_XINPUT.toInt()) != 0 } ?: true)
    var dinput by mutableStateOf(editing?.let { (it.inputType and WinHandler.FLAG_INPUT_TYPE_DINPUT.toInt()) != 0 } ?: false)
    /** GamepadApi container choice: "" auto, "xinput", "both" (sets the old switches above). */
    var padApi by mutableStateOf(editing?.let { com.winlator.cmod.session.GamepadApi.containerChoice(it) } ?: "")
    var pcSpeed by mutableStateOf(editing?.let { com.winlator.cmod.inputcontrols.PcInput.containerSpeed(it) }
        ?: com.winlator.cmod.inputcontrols.PcInput.DEFAULT_SPEED)
    fun choosePadApi(v: String) {
        padApi = v
        val both = v == com.winlator.cmod.session.GamepadApi.BOTH
        exclusive = !both; xinput = true; dinput = both
    }
    var syncCpu by mutableStateOf(editing?.isSyncCpuTopology ?: false)
    /** Force SSBS (arm64ec Proton): on unless turned off. */
    var forceSsbs by mutableStateOf(editing?.getExtra("forceSsbs", "1") != "0")
    var mangoPreload by mutableStateOf(editing?.getExtra("mangohudPreload", "0") == "1")

    private val cpuCount = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
    val cpu64 = mutableStateListOf<Boolean>().apply {
        val set = editing?.getCPUList(true)?.split(',')?.map(String::trim)?.filter(String::isNotEmpty)?.toSet()
        repeat(cpuCount) { add(set == null || set.isEmpty() || it.toString() in set) }
    }
    val cpu32 = mutableStateListOf<Boolean>().apply {
        val set = editing?.getCPUListWoW64(true)?.split(',')?.map(String::trim)?.filter(String::isNotEmpty)?.toSet()
        repeat(cpuCount) { add(set == null || set.isEmpty() || it.toString() in set) }
    }

    var runAsAdmin by mutableStateOf(editing?.let { com.winlator.cmod.session.AdminRun.containerOn(it) } ?: true)
    var startup by mutableIntStateOf(editing?.startupSelection?.toInt() ?: Container.STARTUP_SELECTION_ESSENTIAL.toInt())
    var openGlDefaultInitialized by mutableStateOf((editing?.getExtra("openGlDefaultInitialized", "0") ?: "0") == "1")
    private val initialEnvVars = cleanContainerEnvironment(editing?.envVars ?: GpuProfileManager.defaultEnvVars(context), keepTurnipDebug = editing != null)
    private val shouldAddMesaGlOverride = graphicsDriver.equals("freedreno", true) &&
        envValue(initialEnvVars, "MESA_GL_VERSION_OVERRIDE").isNullOrBlank()
    var autoMesaGlVersionOverride by mutableStateOf(
        (editing?.getExtra("autoMesaGlVersionOverride", "0") ?: "0") == "1" || shouldAddMesaGlOverride
    )
    var envVars by mutableStateOf(
        if (shouldAddMesaGlOverride) envPut(initialEnvVars, "MESA_GL_VERSION_OVERRIDE", "3.3") else initialEnvVars
    )
    val components = mutableStateMapOf<String, Int>().apply {
        putAll(parseContainerComponentsV2(editing?.winComponents ?: Container.DEFAULT_WINCOMPONENTS))
    }

    fun graphics(key: String, value: String) {
        graphicsConfig = writeConfig(graphicsConfig, key, value, ';')
        if (key == "blacklistedExtensions") blacklistedExtensions = value
    }

    fun selectVulkanDriver(value: String, rendererDriverIds: Set<String>) {
        if (rendererDriverFollowsVulkan) {
            rendererDriverIds.firstOrNull { it.equals(value, true) }?.let { rendererDriver = it }
        }
        driverVersion = value
        graphics("version", value)
    }

    fun syncRendererDriver(rendererDriverIds: Set<String>) {
        if (rendererDriverFollowsVulkan) {
            rendererDriverIds.firstOrNull { it.equals(driverVersion, true) }?.let { rendererDriver = it }
        }
    }

    fun selectGraphicsDriver(value: String) {
        graphicsDriver = value
        if (value.equals("freedreno", true)) {
            if (envValue(envVars, "MESA_GL_VERSION_OVERRIDE").isNullOrBlank()) {
                envVars = envPut(envVars, "MESA_GL_VERSION_OVERRIDE", "3.3")
                autoMesaGlVersionOverride = true
            }
        } else if (autoMesaGlVersionOverride) {
            if (envValue(envVars, "MESA_GL_VERSION_OVERRIDE") == "3.3") {
                envVars = envPut(envVars, "MESA_GL_VERSION_OVERRIDE", null)
            }
            autoMesaGlVersionOverride = false
        }
    }

    fun setEnvironment(value: String) {
        val cleaned = cleanContainerEnvironment(value, keepTurnipDebug = true)
        if (autoMesaGlVersionOverride && envValue(cleaned, "MESA_GL_VERSION_OVERRIDE") != "3.3") {
            autoMesaGlVersionOverride = false
        }
        envVars = cleaned
    }

    fun wrapperValue(key: String, value: String) {
        wrapperConfig = writeConfig(wrapperConfig, key, value, ',')
    }

    fun fingerprint(): String = listOf(
        name, screen, audio, oboeProfile, oboeApi, oboeAdaptive, oboeExclusive, hudMode, showFps, showCpu, showGpu, showBatt, showRam, showRenderer, showGpuName, showCpuTemp, showBatteryTemp, showChargeState, showCpuClock, showGpuTemp, showGpuClock, showLows, locale, soundFont,
        fullscreen, desktopTheme, desktopBackground, wallpaperStamp, windowsStyle, windowsWallpaperToken, mouseWarp,
        renderer, rendererPresentMode, rendererDriver, rendererDriverFollowsVulkan, filterMode, upscalerMode, upscalerBackend, upscalerSharpness, surfaceFormat, trueDisplayX, displayBackend,
        displayXPerformanceMode, displayXPresentAtRefreshRate, graphicsDriver, graphicsConfig,
        wrapper, wrapperConfig, emulator, fexVersion, boxVersion, fexPreset, boxPreset, exclusive, xinput, dinput, padApi, runAsAdmin,
        syncCpu, forceSsbs, mangoPreload, startup, openGlDefaultInitialized, autoMesaGlVersionOverride, envVars,
        cpu64.joinToString(), cpu32.joinToString(), components.entries.sortedBy { it.key }.joinToString()
    ).joinToString("|")
}

@Composable
internal fun ContainerEditorV2(editId: Int?, onBack: () -> Unit, onCreated: () -> Unit) {
    val context = LocalContext.current
    val manager = remember { ContainerManager(context) }
    val contents = remember { ContentsManager(context).apply { syncContents() } }
    val editing = remember(editId) { editId?.let(manager::getContainerById) }
    val state = remember(editing?.id) { ContainerEditorStateV2(context, manager, editing) }
    val scope = rememberCoroutineScope()
    var appliedWindowsStyle by remember(editing?.id) {
        mutableStateOf(WindowsStyle.normalize(editing?.windowsStyle))
    }

    var category by remember { mutableStateOf("General") }
    val categories = editorCategories
    val landscape = rememberEditorLandscape()
    var settingsPaneBounds by remember(landscape) { mutableStateOf<Rect?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    var installing by remember { mutableStateOf<Set<String>>(emptySet()) }
    var creating by remember { mutableStateOf(false) }

    val runtimeOptions by produceState<List<WineRuntimeOption>>(emptyList(), revision) {
        // Saved data first (instant, offline), then refresh from the network in the background.
        value = loadWineRuntimeOptions(context, allowNetwork = false)
        value = loadWineRuntimeOptions(context)
    }
    LaunchedEffect(editing?.id, state.driverVersion) {
        if (!state.openGlDefaultInitialized) {
            if (isTurnipDriver(state.driverVersion)) state.selectGraphicsDriver("freedreno")
            state.openGlDefaultInitialized = true
        }
    }

    val selectedRuntimeLabel = runtimeOptions.firstOrNull { it.id == state.runtime }?.label.orEmpty()
    val arm64 = selectedRuntimeLabel.contains("arm64ec", true) || runCatching {
        state.runtime.isNotBlank() && WineInfo.fromIdentifier(context, contents, state.runtime).isArm64EC
    }.getOrDefault(false)

    LaunchedEffect(arm64, editing?.id) {
        if (editing == null) {
            if (arm64) {
                if (state.emulator != "FEXCore" && state.emulator != "WOWBox64") state.emulator = "FEXCore"
                if (state.boxVersion == DefaultVersion.BOX64) state.boxVersion = DefaultVersion.WOWBOX64
            } else {
                state.emulator = "Box64"
                if (state.boxVersion == DefaultVersion.WOWBOX64) state.boxVersion = DefaultVersion.BOX64
            }
        }
    }

    val screenEntries = remember { context.resources.getStringArray(R.array.screen_size_entries).toList() }
    val graphicsEntries = remember { context.resources.getStringArray(R.array.graphics_driver_entries).toList() }
    val wrapperEntries = remember { context.resources.getStringArray(R.array.dxwrapper_entries).toList() }
    val audioEntries = remember { context.resources.getStringArray(R.array.audio_driver_entries).toList() }
    val localeEntries = remember { listOf("Default") + context.resources.getStringArray(R.array.some_lc_all).toList() }
    val soundFonts = remember(revision) { loadContainerSoundFontsV2(context) }
    val gpuNames = remember { loadContainerGpuNamesV2(context) }
    val fexPresets = remember { FEXCorePresetManager.getPresets(context).associate { it.id to it.name } }
    val boxPresets = remember { Box64PresetManager.getPresets("box64", context).associate { it.id to it.name } }

    val catalog by produceState<SettingsCatalog?>(null, arm64, revision, state.dxvkVersion, state.vkd3dVersion, state.driverVersion, DriverSources.revision.intValue, ContentFileImport.revision.intValue) {
        // Saved data first (instant, offline), then refresh from the network in the background.
        value = loadSettingsCatalog(
            context, arm64, state.dxvkVersion, state.vkd3dVersion,
            state.fexVersion, state.boxVersion, state.driverVersion,
            allowNetwork = false
        )
        value = loadSettingsCatalog(
            context, arm64, state.dxvkVersion, state.vkd3dVersion,
            state.fexVersion, state.boxVersion, state.driverVersion
        )
    }
    LaunchedEffect(catalog?.rendererDrivers, state.driverVersion) {
        state.syncRendererDriver(catalog?.rendererDrivers?.keys.orEmpty())
    }

    fun installRuntime(type: String, version: String, done: (String) -> Unit) {
        val key = "$type:$version"
        if (key in installing) return
        installing = installing + key
        scope.launch {
            val installed = installRuntimeComponent(context, type, version)
            installing = installing - key
            if (installed == null) Toast.makeText(context, uiStr(R.string.l_ed_unable_to_install_1_s, version), Toast.LENGTH_SHORT).show()
            else {
                done(installed)
                revision++
            }
        }
    }

    fun installWine(option: WineRuntimeOption) {
        val key = "wine:${option.id}"
        if (key in installing) return
        installing = installing + key
        scope.launch {
            val installedId = installWineRuntimeComponent(context, option)
            installing = installing - key
            if (installedId == null) Toast.makeText(context, uiStr(R.string.l_ed_unable_to_install_1_s, option.label), Toast.LENGTH_LONG).show()
            else {
                state.runtime = installedId
                contents.syncContents()
                revision++
            }
        }
    }

    // New container templates: "setup" = a container for installing games from setup / repacks.
    var template by remember { mutableStateOf("normal") }
    fun applySetupTemplate() {
        template = "setup"
        if (state.name.isBlank() || state.name.startsWith("Container-")) state.name = uiStr(R.string.l_tpl_setup_name)
        // FEXCore with its Compatibility translation preset.
        state.emulator = "FEXCore"
        state.fexPreset = com.winlator.cmod.fexcore.FEXCorePreset.COMPATIBILITY
    }

    fun installDriver(option: DriverOption) {
        val key = "driver:${option.remoteUrl ?: option.id}"
        if (key in installing) return
        installing = installing + key
        scope.launch {
            val installed = installAdrenoDriver(context, option)
            installing = installing - key
            if (installed == null) Toast.makeText(context, uiStr(R.string.l_ed_unable_to_install_1_s, option.label), Toast.LENGTH_SHORT).show()
            else {
                state.selectVulkanDriver(installed, catalog?.rendererDrivers?.keys.orEmpty())
                revision++
            }
        }
    }

    fun applyMouseWarp(container: Container) {
        runCatching {
            WineRegistryEditor(File(container.rootDir, ".wine/user.reg")).use { registry ->
                registry.setStringValue("Software\\Wine\\DirectInput", "MouseWarpOverride", state.mouseWarp)
            }
        }
    }

    fun saveExisting(container: Container) {
        container.setName(state.name.trim().ifBlank { container.name })
        container.setScreenSize(normalizeResolution(state.screen))
        container.setEnvVars(cleanContainerEnvironment(state.envVars, keepTurnipDebug = true))
        container.setCPUList(state.cpu64.indices.filter { state.cpu64[it] }.joinToString(","))
        container.setCPUListWoW64(state.cpu32.indices.filter { state.cpu32[it] }.joinToString(","))
        container.setSyncCpuTopology(state.syncCpu)
        container.putExtra("forceSsbs", if (state.forceSsbs) "1" else "0")
        container.putExtra("mangohudPreload", if (state.mangoPreload) "1" else "0")
        container.setGraphicsDriver(state.graphicsDriver)
        container.setGraphicsDriverConfig(state.graphicsConfig)
        container.setRendererNative(state.renderer == "EGL")
        container.setRendererPresentMode(state.rendererPresentMode)
        container.setRendererDriverId(state.rendererDriver)
        container.putExtra("rendererDriverFollowsVulkan", if (state.rendererDriverFollowsVulkan) "1" else "0")
        container.setRendererFilterMode(state.filterMode)
        container.putExtra("fsr4NpuPower", state.upscalerPower)
        container.putExtra("fsr4NpuSync", state.upscalerNpuSync)
        container.putExtra("fsr4NpuMode", state.upscalerMode)
        container.putExtra("fsr4NpuEngine", state.upscalerBackend)
        container.putExtra("fsr4Sharpness", state.upscalerSharpness.toString())
        container.setUseDisplayX(false)
        container.setSurfaceFormat(state.surfaceFormat)
        container.setTrueDisplayX(state.trueDisplayX)
        container.setDisplayXPerformanceMode(state.displayXPerformanceMode)
        container.setDisplayXPresentAtRefreshRate(state.displayXPresentAtRefreshRate)
        container.setDXWrapper(state.wrapper)
        container.setDXWrapperConfig(state.wrapperConfig)
        container.setAudioDriver(state.audio)
        container.putExtra("oboeProfile", state.oboeProfile)
        container.putExtra("displayBackend", state.displayBackend)
        container.putExtra("oboeApi", state.oboeApi)
        container.putExtra("oboeAdaptive", if (state.oboeAdaptive) "1" else "0")
        container.putExtra("oboeExclusive", if (state.oboeExclusive) "1" else "0")
        container.setEmulator(if (arm64) if (state.emulator == "FEXCore") "FEXCore" else "Box64" else "Box64")
        container.setWinComponents(serializeContainerComponentsV2(state.components))
        container.setShowFPS(state.hudMode != 0)
        container.setFullscreenStretched(state.fullscreen)
        container.setExclusiveXInput(state.exclusive)
        var inputType = 0
        if (state.xinput) inputType = inputType or WinHandler.FLAG_INPUT_TYPE_XINPUT.toInt()
        if (state.dinput) inputType = inputType or WinHandler.FLAG_INPUT_TYPE_DINPUT.toInt()
        container.setInputType(inputType)
        container.putExtra(com.winlator.cmod.session.GamepadApi.KEY, state.padApi.ifEmpty { null })
        if (state.pcSpeed != com.winlator.cmod.inputcontrols.PcInput.DEFAULT_SPEED || container.getExtra(com.winlator.cmod.inputcontrols.PcInput.SPEED_KEY, "").isNotEmpty())
            container.putExtra(com.winlator.cmod.inputcontrols.PcInput.SPEED_KEY, String.format(java.util.Locale.ROOT, "%.1f", state.pcSpeed))
        container.setStartupSelection(state.startup.toByte())
        com.winlator.cmod.session.AdminRun.setContainer(container, state.runAsAdmin)
        container.setBox64Version(state.boxVersion)
        container.setBox64Preset(state.boxPreset)
        container.setFEXCoreVersion(state.fexVersion)
        container.setFEXCorePreset(state.fexPreset)
        container.setDesktopTheme(containerDesktopThemeValueV2(state.desktopTheme, state.desktopBackground, state.wallpaperStamp))
        container.setWindowsStyle(state.windowsStyle)
        container.setMidiSoundFont(state.soundFont)
        container.setLC_ALL(state.locale)
        container.putExtra("hudMode", state.hudMode.toString())
        container.putExtra("hud_show_fps", state.showFps.toString())
        container.putExtra("hud_show_cpu", state.showCpu.toString())
        container.putExtra("hud_show_gpu", state.showGpu.toString())
        container.putExtra("hud_show_batt", state.showBatt.toString())
        container.putExtra("hud_show_ram", state.showRam.toString())
        container.putExtra("hud_show_renderer", state.showRenderer.toString())
        container.putExtra("hud_show_gpu_name", state.showGpuName.toString())
        container.putExtra("hud_show_cpu_temp", state.showCpuTemp.toString())
        container.putExtra("hud_show_battery_temp", state.showBatteryTemp.toString())
        container.putExtra("hud_show_charge_state", state.showChargeState.toString())
        container.putExtra("hud_show_cpu_clock", state.showCpuClock.toString())
        container.putExtra("hud_show_gpu_temp", state.showGpuTemp.toString())
        container.putExtra("hud_show_gpu_clock", state.showGpuClock.toString())
        container.putExtra("hud_show_lows", state.showLows.toString())
        container.putExtra("mouseWarpOverride", state.mouseWarp)
        container.putExtra(MediaDecoder.KEY_BACKEND, state.decoder)
        container.putExtra(MediaDecoder.KEY_SOFTWARE_DECODING, if (state.softwareDecoding) "1" else "0")
        container.putExtra("openGlDefaultInitialized", if (state.openGlDefaultInitialized) "1" else "0")
        container.putExtra("autoMesaGlVersionOverride", if (state.autoMesaGlVersionOverride) "1" else "0")
        container.saveData()
        applyMouseWarp(container)
    }

    val fingerprint = state.fingerprint()
    LaunchedEffect(editing?.id, fingerprint, arm64) {
        if (editing != null) {
            withContext(Dispatchers.IO) { runCatching { saveExisting(editing) } }
            if (state.windowsStyle != appliedWindowsStyle) {
                val applied = withContext(Dispatchers.IO) {
                    WindowsStyleManager.apply(context, editing, state.windowsStyle, state.windowsWallpaperUri)
                }
                if (applied) {
                    appliedWindowsStyle = state.windowsStyle
                    state.windowsWallpaperStamp = WindowsStyleManager.wallpaperStamp(editing)
                } else {
                    editing.setWindowsStyle(WindowsStyle.CLASSIC)
                    runCatching { editing.saveData() }
                    state.windowsStyle = WindowsStyle.CLASSIC
                    appliedWindowsStyle = WindowsStyle.CLASSIC
                    Toast.makeText(context, uiStr(R.string.l_ws_apply_failed_saved), Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    fun createContainer() {
        if (creating) return
        if (state.runtime.isBlank()) {
            MissingRuntimeActivity.show(context)
            return
        }
        val wineInfo = WineInfo.fromIdentifier(context, contents, state.runtime)
        if (wineInfo.path.isNullOrBlank()) {
            MissingRuntimeActivity.show(context)
            return
        }
        creating = true
        try {
            val data = JSONObject().apply {
                put("name", state.name.trim().ifBlank { "Container-${manager.nextContainerId}" })
                put("screenSize", normalizeResolution(state.screen))
                put("envVars", cleanContainerEnvironment(state.envVars, keepTurnipDebug = true))
                put("cpuList", state.cpu64.indices.filter { state.cpu64[it] }.joinToString(","))
                put("cpuListWoW64", state.cpu32.indices.filter { state.cpu32[it] }.joinToString(","))
                if (state.syncCpu) put("syncCpuTopology", true)
                put("graphicsDriver", state.graphicsDriver)
                put("graphicsDriverConfig", state.graphicsConfig)
                put("rendererNative", state.renderer == "EGL")
                put("rendererPresentMode", state.rendererPresentMode)
                if (state.rendererDriver.isNotBlank()) put("rendererDriverId", state.rendererDriver)
                put("rendererDriverFollowsVulkan", if (state.rendererDriverFollowsVulkan) "1" else "0")
                if (state.filterMode != 0) put("rendererFilterMode", state.filterMode)
                put("dxwrapper", state.wrapper)
                put("dxwrapperConfig", state.wrapperConfig)
                put("audioDriver", state.audio)
                put("emulator", if (arm64) if (state.emulator == "FEXCore") "FEXCore" else "Box64" else "Box64")
                put("wincomponents", serializeContainerComponentsV2(state.components))
                put("drives", Container.DEFAULT_DRIVES)
                put("showFPS", state.hudMode != 0)
                put("fullscreenStretched", state.fullscreen)
                put("exclusiveXInput", state.exclusive)
                var inputType = 0
                if (state.xinput) inputType = inputType or WinHandler.FLAG_INPUT_TYPE_XINPUT.toInt()
                if (state.dinput) inputType = inputType or WinHandler.FLAG_INPUT_TYPE_DINPUT.toInt()
                put("inputType", inputType)
                put("startupSelection", state.startup)
                put("box64Version", state.boxVersion)
                put("box64Preset", state.boxPreset)
                put("fexcoreVersion", state.fexVersion)
                put("fexcorePreset", state.fexPreset)
                put("desktopTheme", containerDesktopThemeValueV2(state.desktopTheme, state.desktopBackground, state.wallpaperStamp))
                put("windowsStyle", state.windowsStyle)
                put("wineVersion", state.runtime)
                put("midiSoundFont", state.soundFont)
                put("lc_all", state.locale)
                put("extraData", JSONObject()
                    .put("hudMode", state.hudMode.toString())
                    .put("hud_show_fps", state.showFps.toString())
                    .put("hud_show_cpu", state.showCpu.toString())
                    .put("hud_show_gpu", state.showGpu.toString())
                    .put("hud_show_batt", state.showBatt.toString())
                    .put("hud_show_ram", state.showRam.toString())
                    .put("hud_show_renderer", state.showRenderer.toString())
                    .put("hud_show_gpu_name", state.showGpuName.toString())
                    .put("hud_show_cpu_temp", state.showCpuTemp.toString())
                    .put("hud_show_battery_temp", state.showBatteryTemp.toString())
                    .put("hud_show_charge_state", state.showChargeState.toString())
                    .put("hud_show_cpu_clock", state.showCpuClock.toString())
                    .put("hud_show_gpu_temp", state.showGpuTemp.toString())
                    .put("hud_show_gpu_clock", state.showGpuClock.toString())
                    .put("hud_show_lows", state.showLows.toString())
                    .put("forceSsbs", if (state.forceSsbs) "1" else "0")
                    .put("mangohudPreload", if (state.mangoPreload) "1" else "0")
                    .put("fsr4NpuPower", state.upscalerPower)
                    .put("fsr4NpuSync", state.upscalerNpuSync)
                    .put("fsr4NpuMode", state.upscalerMode)
                    .put("fsr4NpuEngine", state.upscalerBackend)
                    .put("fsr4Sharpness", state.upscalerSharpness.toString())
                    .put("mouseWarpOverride", state.mouseWarp)
                    .put("useDisplayX", "0")
                    .put("surfaceFormat", state.surfaceFormat)
                    .put("trueDisplayX", if (state.trueDisplayX) "1" else "0")
                    .put("displayXPerformanceMode", if (state.displayXPerformanceMode) "1" else "0")
                    .put("displayXPresentAtRefreshRate", if (state.displayXPresentAtRefreshRate) "1" else "0")
                    .put("oboeProfile", state.oboeProfile)
                    .put("displayBackend", state.displayBackend)
                    .put("oboeApi", state.oboeApi)
                    .put("oboeAdaptive", if (state.oboeAdaptive) "1" else "0")
                    .put("oboeExclusive", if (state.oboeExclusive) "1" else "0")
                    .apply { if (state.padApi.isNotEmpty()) put(com.winlator.cmod.session.GamepadApi.KEY, state.padApi) }
                    .put(com.winlator.cmod.session.AdminRun.KEY, if (state.runAsAdmin) "1" else "0")
                    .put("openGlDefaultInitialized", if (state.openGlDefaultInitialized) "1" else "0")
                    .put("autoMesaGlVersionOverride", if (state.autoMesaGlVersionOverride) "1" else "0"))
            }
            manager.createContainerAsync(data, contents) { created ->
                creating = false
                if (created == null) Toast.makeText(context, uiStr(R.string.l_ed_unable_to_create_container), Toast.LENGTH_LONG).show()
                else {
                    applyMouseWarp(created)
                    if (state.windowsStyle == WindowsStyle.CLASSIC) {
                        onCreated()
                    } else {
                        scope.launch {
                            val applied = withContext(Dispatchers.IO) {
                                WindowsStyleManager.apply(context, created, state.windowsStyle, state.windowsWallpaperUri)
                            }
                            if (!applied) {
                                created.setWindowsStyle(WindowsStyle.CLASSIC)
                                runCatching { created.saveData() }
                                Toast.makeText(context, uiStr(R.string.l_ws_apply_failed_created), Toast.LENGTH_LONG).show()
                            }
                            onCreated()
                        }
                    }
                }
            }
        } catch (_: Exception) {
            creating = false
            Toast.makeText(context, uiStr(R.string.l_ed_unable_to_create_container), Toast.LENGTH_LONG).show()
        }
    }

    // WinScaler: an existing container can switch Wine / Proton too (asks first).
    val runtimeChoices = runtimeOptions
    var pendingRuntime by remember { mutableStateOf<String?>(null) }
    var switchingRuntime by remember { mutableStateOf(false) }
    LaunchedEffect(state.runtime, editing?.id) {
        val current = editing?.wineVersion
        if (editing != null && !switchingRuntime && state.runtime.isNotBlank() && current != null && state.runtime != current) {
            pendingRuntime = state.runtime
        }
    }
    pendingRuntime?.let { target ->
        val from = editing?.wineVersion.orEmpty()
        val labelOf = { id: String -> runtimeOptions.firstOrNull { it.id == id }?.label ?: id }
        val familyChange = runCatching {
            WineInfo.fromIdentifier(context, contents, from).isArm64EC != WineInfo.fromIdentifier(context, contents, target).isArm64EC
        }.getOrDefault(false)
        GlassDialog(
            onDismissRequest = { },
            title = { Text(uiStr(R.string.l_ed_switch_to_1_s, labelOf(target))) },
            text = {
                Text(
                    uiStr(R.string.l_ed_games_saves_settings_and_the_registry, labelOf(target)) + if (familyChange) uiStr(R.string.l_ed_switch_family_change) else ""
                )
            },
            confirmButton = {
                GlassButton(enabled = !switchingRuntime, onClick = {
                    val container = editing ?: return@GlassButton
                    switchingRuntime = true
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { manager.switchWineVersion(container, target, contents) }
                        if (ok) {
                            if (familyChange) {
                                val toArm = runCatching { WineInfo.fromIdentifier(context, contents, target).isArm64EC }.getOrDefault(false)
                                state.emulator = if (toArm) "FEXCore" else "Box64"
                                state.boxVersion = if (toArm) DefaultVersion.WOWBOX64 else DefaultVersion.BOX64
                            }
                            if (state.windowsStyle != WindowsStyle.CLASSIC) {
                                val styleApplied = withContext(Dispatchers.IO) {
                                    WindowsStyleManager.apply(context, container, state.windowsStyle, state.windowsWallpaperUri)
                                }
                                if (!styleApplied) {
                                    container.setWindowsStyle(WindowsStyle.CLASSIC)
                                    state.windowsStyle = WindowsStyle.CLASSIC
                                    appliedWindowsStyle = WindowsStyle.CLASSIC
                                    withContext(Dispatchers.IO) { runCatching { container.saveData() } }
                                    Toast.makeText(context, uiStr(R.string.l_ws_apply_failed_saved), Toast.LENGTH_LONG).show()
                                }
                            }
                            Toast.makeText(context, uiStr(R.string.l_ed_now_using_1_s, labelOf(target)), Toast.LENGTH_SHORT).show()
                        } else {
                            state.runtime = from
                            Toast.makeText(context, uiStr(R.string.l_ed_couldn_t_switch_1_s_isn, labelOf(target)), Toast.LENGTH_LONG).show()
                        }
                        switchingRuntime = false
                        pendingRuntime = null
                    }
                }) { Text(if (switchingRuntime) uiStr(R.string.l_ed_switching) else uiStr(R.string.l_ed_switch)) }
            },
            dismissButton = {
                GlassButton(style = GlassButtonStyle.Neutral, enabled = !switchingRuntime, onClick = { state.runtime = from; pendingRuntime = null }) { Text(uiStr(R.string.l_qm_cancel)) }
            }
        )
    }

    GlassScreen(Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = { Text(if (editing == null) uiStr(R.string.l_ed_new_container) else state.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Outlined.ArrowBack, null) } },
                actions = {
                    CompositionLocalProvider(LocalSettingsPaneBounds provides settingsPaneBounds) {
                        GlossaryButton()
                    }
                }
            )
        },
        bottomBar = {
            if (editing == null) {
                GlassSurface(strong = true) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        GlassButton(
                            onClick = ::createContainer,
                            enabled = state.runtime.isNotBlank() && !creating,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (creating) uiStr(R.string.l_ed_creating) else uiStr(R.string.l_ed_create_container), fontWeight = FontWeight.SemiBold)
                        }
                        if (state.runtime.isBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                uiStr(R.string.l_ed_choose_wine_proton_version),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        if (landscape) {
            Row(
                Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp).padding(end = landscapeRailInset()),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GlassSurface(
                    Modifier.width(220.dp).fillMaxHeight().padding(vertical = 10.dp),
                    shape = RoundedCornerShape(15.dp),
                    strong = false
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        item {
                            Text(
                                uiStr(R.string.l_ed_container_settings),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                        items(categories) { item -> EditorCategoryTile(item, category == item) { category = item } }
                    }
                }
                LazyColumn(
                    Modifier.weight(1f).fillMaxHeight()
                        .onGloballyPositioned { settingsPaneBounds = it.boundsInWindow() },
                    contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (editing == null && category == "General") item("template") {
                        ContainerTemplateCard(template, onNormal = { template = "normal" }, onSetup = ::applySetupTemplate)
                    }
                    item(category) {
                        CompositionLocalProvider(LocalSettingsPaneBounds provides settingsPaneBounds) {
                            ContainerCategoryV2(
                                category, state, runtimeChoices, arm64, screenEntries, graphicsEntries,
                                wrapperEntries, audioEntries, localeEntries, soundFonts, gpuNames, fexPresets,
                                boxPresets, catalog, installing, ::installWine, ::installDriver, ::installRuntime
                            )
                        }
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(padding).padding(end = landscapeRailInset())) {
                LazyRow(
                    Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(categories) { item -> EditorCategoryTile(item, category == item) { category = item } }
                }
                LazyColumn(
                    Modifier.fillMaxSize().padding(horizontal = 14.dp),
                    contentPadding = PaddingValues(bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (editing == null && category == "General") item("template") {
                        ContainerTemplateCard(template, onNormal = { template = "normal" }, onSetup = ::applySetupTemplate)
                    }
                    item(category) {
                        ContainerCategoryV2(
                            category, state, runtimeChoices, arm64, screenEntries, graphicsEntries,
                            wrapperEntries, audioEntries, localeEntries, soundFonts, gpuNames, fexPresets,
                            boxPresets, catalog, installing, ::installWine, ::installDriver, ::installRuntime
                        )
                    }
                }
            }
        }
    }
    }
}

@Suppress("LongParameterList")
@Composable
private fun ContainerCategoryV2(
    category: String,
    s: ContainerEditorStateV2,
    runtimes: List<WineRuntimeOption>,
    arm64: Boolean,
    screenEntries: List<String>,
    graphicsEntries: List<String>,
    wrapperEntries: List<String>,
    audioEntries: List<String>,
    localeEntries: List<String>,
    soundFonts: List<String>,
    gpuNames: List<String>,
    fexPresets: Map<String, String>,
    boxPresets: Map<String, String>,
    catalog: SettingsCatalog?,
    installing: Set<String>,
    installWine: (WineRuntimeOption) -> Unit,
    installDriver: (DriverOption) -> Unit,
    installRuntime: (String, String, (String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val wallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            runCatching {
                val bitmap = ImageUtils.getBitmapFromUri(context, uri, 1280) ?: error("Unable to decode image")
                val target = WineThemeManager.getUserWallpaperFile(context)
                target.parentFile?.mkdirs()
                if (!ImageUtils.save(bitmap, target, Bitmap.CompressFormat.PNG, 100)) error("Unable to save image")
                val stamp = target.lastModified().takeIf { it > 0L } ?: System.currentTimeMillis()
                s.desktopBackground = "Image"
                s.wallpaperStamp = stamp
            }.onFailure {
                Toast.makeText(context, uiStr(R.string.l_ed_unable_to_set_wallpaper_image), Toast.LENGTH_SHORT).show()
            }
        }
    }
    val windowsWallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            s.windowsWallpaperUri = uri
            s.windowsWallpaperToken++
        }
    }

    when (category) {
        "General" -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsCard {
                SettingText("Name", s.name) { s.name = it }
                SettingsDivider()
                SettingWineRuntimeChoice("Wine / Proton", s.runtime, runtimes, installing, installWine) { s.runtime = it }
            }
            SettingsCard {
                // 0 off, 2 WinScaler HUD, 3 MangoHud, 4 Bannerlator styles (the classic HUD, 1, opens the WinScaler one).
                val hudOff = uiStr(R.string.l_hud_mode_off)
                val hudWinScaler = uiStr(R.string.l_hud_mode_winscaler)
                val hudBannerlator = uiStr(R.string.l_hud_mode_bannerlator)
                val hudMangoHud = uiStr(R.string.l_hud_mode_mangohud)
                val hudEntries = listOf(hudOff, hudWinScaler, hudBannerlator, hudMangoHud)
                val hudLabel = when (s.hudMode) { 0 -> hudOff; 3 -> hudMangoHud; 4 -> hudBannerlator; else -> hudWinScaler }
                SettingChoice("Performance HUD", hudLabel, hudEntries) {
                    s.hudMode = when (it) { hudMangoHud -> 3; hudBannerlator -> 4; hudWinScaler -> 2; else -> 0 }
                }
                if (s.hudMode == 2) {
                    SettingsDivider()
                    CollapsibleHudMetricTiles(
                        isOn = { index -> when (index) {
                            0 -> s.showFps
                            13 -> s.showLows
                            6 -> s.showRenderer
                            2 -> s.showGpu
                            8 -> s.showGpuClock
                            9 -> s.showGpuTemp
                            3 -> s.showCpu
                            10 -> s.showCpuClock
                            11 -> s.showCpuTemp
                            7 -> s.showRam
                            4 -> s.showBatt || s.showChargeState
                            12 -> s.showBatteryTemp
                            14 -> s.showGpuName
                            else -> false
                        } },
                        onToggle = { index, enabled -> when (index) {
                            0 -> s.showFps = enabled
                            13 -> s.showLows = enabled
                            6 -> s.showRenderer = enabled
                            2 -> s.showGpu = enabled
                            8 -> s.showGpuClock = enabled
                            9 -> s.showGpuTemp = enabled
                            3 -> s.showCpu = enabled
                            10 -> s.showCpuClock = enabled
                            11 -> s.showCpuTemp = enabled
                            7 -> s.showRam = enabled
                            4 -> { s.showBatt = enabled; s.showChargeState = enabled }
                            12 -> s.showBatteryTemp = enabled
                            14 -> s.showGpuName = enabled
                        } }
                    )
                }
                SettingsDivider()
                // Loaded hidden with the games, so the quick menu can switch MangoHud on any time (a small cost).
                SettingToggle("Keep MangoHud ready", s.mangoPreload) { s.mangoPreload = it }
            }
            SettingsCard {
                SettingChoice("Locale (LC_ALL)", localeDisplayValue(s.locale), localeEntries) {
                    s.locale = normalizeLocaleValue(it)
                }
                SettingsDivider()
                SettingChoice(
                    "Audio Driver",
                    audioEntries.firstOrNull { StringUtils.parseIdentifier(it).equals(s.audio, true) } ?: s.audio,
                    audioEntries
                ) { s.audio = StringUtils.parseIdentifier(it) }
                if (s.audio == "oboe") {
                    SettingsDivider()
                    val latencyLabel = when (s.oboeProfile) {
                        "ultra" -> "Low Latency"
                        "stable" -> "Stable"
                        else -> "Automatic"
                    }
                    SettingChoice("Oboe latency", latencyLabel, listOf("Automatic", "Low Latency", "Stable")) {
                        s.oboeProfile = when (it) {
                            "Low Latency" -> "ultra"
                            "Stable" -> "stable"
                            else -> "low"
                        }
                    }
                    SettingsDivider()
                    val apiLabel = when (s.oboeApi) {
                        "aaudio" -> "AAudio"
                        "opensles" -> "OpenSL ES"
                        else -> "Automatic"
                    }
                    SettingChoice("Oboe backend", apiLabel, listOf("Automatic", "AAudio", "OpenSL ES")) {
                        s.oboeApi = when (it) {
                            "AAudio" -> "aaudio"
                            "OpenSL ES" -> "opensles"
                            else -> "auto"
                        }
                    }
                }
                SettingsDivider()
                SettingChoice("MIDI SoundFont", s.soundFont.ifBlank { "Disabled" }, soundFonts) {
                    s.soundFont = if (it == "Disabled") "" else it
                }
                SettingsDivider()
            }
            SettingsCard {
                SettingChoice("Desktop Background", s.desktopBackground, listOf("Image", "Solid Color")) { s.desktopBackground = it }
                if (s.desktopBackground == "Image") {
                    SettingsDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                uiStr(R.string.l_ed_wallpaper_image),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                if (s.wallpaperStamp > 0L) uiStr(R.string.l_ed_custom_image) else uiStr(R.string.l_ed_default_wallpaper),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        GlassButton(style = GlassButtonStyle.Neutral, onClick = { wallpaperPicker.launch("image/*") }) {
                            Text(if (s.wallpaperStamp > 0L) uiStr(R.string.l_qm_change) else uiStr(R.string.l_ed_choose))
                        }
                    }
                }
                SettingsDivider()
                SettingChoice("Desktop Theme", s.desktopTheme, listOf("Dark", "Light")) { s.desktopTheme = it }
                SettingsDivider()
                SettingToggle("Fullscreen Stretched", s.fullscreen) { s.fullscreen = it }
                SettingsDivider()
                SettingChoice("Mouse Warp Override", s.mouseWarp, listOf("disable", "enable", "force")) { s.mouseWarp = it }
            }
            SettingsCard {
                val styleLabels = linkedMapOf(
                    WindowsStyle.CLASSIC to uiStr(R.string.l_ws_classic),
                    WindowsStyle.DARK to uiStr(R.string.l_ws_dark),
                    WindowsStyle.WINDOWS11 to uiStr(R.string.l_ws_win11)
                )
                SettingMappedChoice(
                    uiStr(R.string.l_ws_title),
                    styleLabels.getValue(s.windowsStyle),
                    styleLabels
                ) { s.windowsStyle = it }
                if (s.windowsStyle == WindowsStyle.WINDOWS11) {
                    SettingsDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                uiStr(R.string.l_ws_wallpaper),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                if (s.windowsWallpaperUri != null || s.windowsWallpaperStamp > 0L)
                                    uiStr(R.string.l_ws_wallpaper_custom)
                                else uiStr(R.string.l_ws_wallpaper_none),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        GlassButton(style = GlassButtonStyle.Neutral, onClick = { windowsWallpaperPicker.launch("image/*") }) {
                            Text(uiStr(R.string.l_ws_wallpaper_choose))
                        }
                    }
                    SettingsDivider()
                    Text(
                        uiStr(R.string.l_ws_win11_hint),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                } else if (s.windowsStyle == WindowsStyle.DARK) {
                    SettingsDivider()
                    Text(
                        uiStr(R.string.l_ws_dark_hint),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                }
            }
            // Drive letters (D:–Z: → phone folders); for a new container they can be set once it exists.
            s.editing?.let { ShortcutDriveLettersEditorV2(it) }
        }

        "Video" -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsCard {
                ScreenSizeSetting(
                    entries = screenEntries,
                    selected = s.screen,
                    onSelected = { s.screen = it }
                )
                SettingsDivider()
                SettingMappedChoice("Display backend", s.displayBackend,
                    linkedMapOf("x11" to "X11", "wayland" to "Wayland (experimental)")) { s.displayBackend = it }
                if (s.displayBackend == "wayland") Text(
                    uiStr(R.string.l_ed_needs_a_bannerlator_proton_layer_with),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp))
                SettingsDivider()
                SettingChoice("Renderer", s.renderer, listOf("Vulkan", "EGL")) {
                    s.renderer = it
                    if (it == "EGL" && s.filterMode > 1) s.filterMode = 0
                }
                SettingsDivider()
                SettingChoice("GPU Name", s.gpuName, gpuNames) { s.gpuName = it; s.graphics("gpuName", it) }
                SettingsDivider()
                SettingChoice("Max Device Memory", s.maxMemory, listOf("0", "512", "1024", "2048", "4096", "8192", "12288", "16384")) {
                    s.maxMemory = it; s.graphics("maxDeviceMemory", it)
                }
                BcnConfigurationSetting(context, s.graphicsConfig) { s.graphicsConfig = it }
            }
            EditorAdvancedCard {
                ColorOrderSetting(s.surfaceFormat) { s.surfaceFormat = it }
                if (s.renderer != "DisplayX") {
                    SettingsDivider()
                    val filters = if (s.renderer == "EGL") listOf("Bilinear", "Nearest neighbor")
                    else listOf(
                        "Bilinear",
                        "Nearest neighbor",
                        "Snapdragon Super Resolution",
                        "AMD FidelityFX Super Resolution",
                        "Lanczos 2 (16-tap)"
                    )
                    SettingChoice("Texture Filter", filters.getOrElse(s.filterMode) { filters.first() }, filters) {
                        s.filterMode = filters.indexOf(it).coerceAtLeast(0)
                    }
                }
                catalog?.let { c ->
                    SettingsDivider()
                    SettingMappedChoice("Renderer Driver", s.rendererDriver, c.rendererDrivers) {
                        s.rendererDriver = it
                        s.rendererDriverFollowsVulkan = it.equals(s.driverVersion, true)
                    }
                }
                when (s.renderer) {
                    "Vulkan" -> {
                        SettingsDivider()
                        SettingChoice("Vulkan Version", s.vulkanVersion, listOf("1.1", "1.2", "1.3")) {
                            s.vulkanVersion = it; s.graphics("vulkanVersion", it)
                        }
                    }
                    "EGL" -> if (GPUInformation.isAdrenoGPU(context)) {
                        SettingsDivider()
                        SettingChoice(
                            "Graphics Driver",
                            graphicsEntries.firstOrNull { StringUtils.parseIdentifier(it).equals(s.graphicsDriver, true) } ?: s.graphicsDriver,
                            graphicsEntries
                        ) { s.selectGraphicsDriver(StringUtils.parseIdentifier(it)) }
                    }
                }
                SettingsDivider()
                ContainerVulkanExtensionsV2(context, s.driverVersion, s.blacklistedExtensions) {
                    s.graphics("blacklistedExtensions", it)
                }
                VulkanExtensionsUsageHint()
                SettingsDivider()
                SettingChoice("Driver Present Mode", s.driverPresentMode, listOf("mailbox", "fifo", "immediate", "relaxed")) {
                    s.driverPresentMode = it; s.graphics("presentMode", it)
                }
                SettingsDivider()
                SettingToggle("Sync Frame", s.syncFrame) { s.syncFrame = it; s.graphics("syncFrame", if (it) "1" else "0") }
                SettingsDivider()
                SettingToggle("Disable Present Wait", s.disablePresentWait) {
                    s.disablePresentWait = it; s.graphics("disablePresentWait", if (it) "1" else "0")
                }
                SettingsDivider()
                SettingChoice("Resource Type", s.resourceType, listOf("auto", "dmabuf", "ahb", "opaque")) {
                    s.resourceType = it; s.graphics("resourceType", it)
                }
                if (s.renderer != "EGL") {
                    SettingsDivider()
                    SettingChoice("Present Mode", s.rendererPresentMode, listOf("fifo", "mailbox")) {
                        s.rendererPresentMode = it
                    }
                }
                if (isTurnipDriver(s.driverVersion)) {
                    SettingsDivider()
                    SettingChoice("Rendering Mode", turnipRenderingMode(s.envVars), turnipRenderingModes) {
                        s.setEnvironment(withTurnipRenderingMode(s.envVars, it))
                    }
                }
                if (s.renderer == "DisplayX") {
                    SettingsDivider()
                    SettingToggle("Bypass X11", s.trueDisplayX) { s.trueDisplayX = it }
                    SettingsDivider()
                    SettingToggle("Performance mode", s.displayXPerformanceMode) { s.displayXPerformanceMode = it }
                    SettingsDivider()
                    SettingToggle("Present at refresh rate", s.displayXPresentAtRefreshRate) { s.displayXPresentAtRefreshRate = it }
                }
            }
            AdrenoUpscalerCard(
                context = context,
                mode = s.upscalerMode,
                backend = s.upscalerBackend,
                power = s.upscalerPower,
                npuSync = s.upscalerNpuSync,
                sharpness = s.upscalerSharpness,
                onPower = { s.upscalerPower = it },
                onNpuSync = { s.upscalerNpuSync = it },
                onMode = { s.upscalerMode = it },
                onBackend = { s.upscalerBackend = it },
                onSharpness = { s.upscalerSharpness = it }
            )
        }

        "Compatibility" -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsCard {
                val shownWrapper = wrapperEntries.firstOrNull { StringUtils.parseIdentifier(it).equals(s.wrapper, true) } ?: s.wrapper
                SettingChoice("DX Wrapper", shownWrapper, wrapperEntries) { s.wrapper = StringUtils.parseIdentifier(it) }
                catalog?.let { c ->
                    SettingsDivider()
                    SettingDriverChoice("Driver Version", s.driverVersion, c.drivers, installing, installDriver) {
                        s.selectVulkanDriver(it, c.rendererDrivers.keys)
                    }
                }
                if (s.wrapper.contains("dxvk", true)) {
                    SettingsDivider()
                    DxvkConfigurationSetting(
                        s.wrapperConfig, s.dxvkVersion, s.vkd3dVersion, catalog, installing, installRuntime,
                        onApply = { s.wrapperConfig = it }
                    )
                }
                SettingsDivider()
                SettingWrapperChoice(readConfig(s.graphicsConfig, "wrapper", ';')) { s.graphics("wrapper", it) }
                if (s.wrapper.contains("dxvk", true)) {
                    SettingsDivider()
                    SettingChoice("DDraw Wrapper", s.ddrawWrapper, listOf("none", "wined3d", "cnc-ddraw", "dd7to9", "d7vk")) {
                        s.ddrawWrapper = it; s.wrapperValue("ddrawrapper", it)
                    }
                } else {
                    WineD3dAdvancedSettings(s.wrapperConfig, s::wrapperValue)
                }
            }
            SettingsCard {
                if (arm64) {
                    SettingChoice("32-bit Emulator", s.emulator, listOf("FEXCore", "WOWBox64")) { s.emulator = it }
                    catalog?.let { c ->
                        SettingsDivider()
                        SettingInstallChoice("FEXCore Version", s.fexVersion, c.fex, installing, "FEXCore", { v ->
                            installRuntime("FEXCore", v) { installed -> s.fexVersion = installed }
                        }) { s.fexVersion = it }
                    }
                    SettingsDivider()
                    SettingPresetChoice("FEXCore Preset", PresetKind.FEXCORE, s.fexPreset, "container-${s.editing?.id ?: "new"}") { s.fexPreset = it }
                }
                if (!arm64 || s.emulator == "WOWBox64") {
                    catalog?.let { c ->
                        val type = if (arm64) "WOWBox64" else "Box64"
                        val versions = if (arm64) c.wow else c.box
                        if (arm64) SettingsDivider()
                        SettingInstallChoice("$type Version", s.boxVersion, versions, installing, type, { v ->
                            installRuntime(type, v) { installed -> s.boxVersion = installed }
                        }) { s.boxVersion = it }
                    }
                    SettingsDivider()
                    SettingPresetChoice(if (arm64) "WOWBox64 Preset" else "Box64 Preset", PresetKind.BOX64, s.boxPreset, "container-${s.editing?.id ?: "new"}") { s.boxPreset = it }
                }
            }
            SettingsCard {
                SettingToggle("Sync CPU Topology", s.syncCpu) { s.syncCpu = it }
                SettingsDivider()
                CpuSelectorRow("Processor Affinity", s.cpu64) { values -> values.forEachIndexed { index, checked -> s.cpu64[index] = checked } }
                SettingsDivider()
                CpuSelectorRow("Processor Affinity (32-bit apps)", s.cpu32) { values -> values.forEachIndexed { index, checked -> s.cpu32[index] = checked } }
            }
            GameFolderDllPreference(s.envVars, onChanged = s::setEnvironment)
        }

        "Input" -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsCard {
                SettingMappedChoice("Gamepad API", s.padApi, linkedMapOf("" to "Auto", "xinput" to "XInput", "both" to "XInput + DirectInput", "pc" to "PC (keyboard + mouse)")) { s.choosePadApi(it) }
                if (s.padApi == com.winlator.cmod.session.GamepadApi.PC)
                    com.winlator.cmod.ui.settings.PcStickSpeedSetting(s.pcSpeed) { s.pcSpeed = it }
            }
            if (GPUInformation.isAdrenoGPU(context)) {
                SettingsCard {
                    SettingToggle("Force SSBS (CPU speed fix, arm64ec)", s.forceSsbs) { s.forceSsbs = it }
                }
            }
        }

        else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsCard {
                val startupEntries = listOf(
                    "Normal (Load all services)",
                    "Essential (Load only essential services)",
                    "Aggressive (Stop services on startup)"
                )
                SettingChoice("Startup Selection", startupEntries[s.startup.coerceIn(0, 2)], startupEntries) {
                    s.startup = startupEntries.indexOf(it).coerceAtLeast(0)
                }
                SettingsDivider()
                SettingToggle("Run programs as administrator", s.runAsAdmin) { s.runAsAdmin = it }
                SettingsDivider()
                SettingSyncChoice(s.envVars) { s.setEnvironment(it) }
            }
            EnvironmentVariablesEditor(
                cleanContainerEnvironment(s.envVars, keepTurnipDebug = true),
                onChanged = s::setEnvironment,
                fexDiskCacheDefault = fexDiskCacheDefault(context, s.fexVersion.takeIf { arm64 }, s.fexPreset)
            )
            SettingsCard {
                containerComponentRowsV2.forEachIndexed { index, (key, label) ->
                    val entries = listOf("Builtin (Wine)", "Native (Windows)")
                    val selected = entries[(s.components[key] ?: 0).coerceIn(0, 1)]
                    SettingChoice(label, selected, entries) { s.components[key] = entries.indexOf(it).coerceAtLeast(0) }
                    if (index != containerComponentRowsV2.lastIndex) SettingsDivider()
                }
            }
            CodecsCard(s.decoder, s.softwareDecoding, { s.decoder = it }, { s.softwareDecoding = it })
            s.editing?.let { editing ->
                val paneBounds = LocalSettingsPaneBounds.current
                SettingsCard {
                    GlassButton(
                        style = GlassButtonStyle.Neutral,
                        onClick = { com.winlator.cmod.ui.components.WindowsComponentsDialog.show(context, editing, paneBounds) },
                        modifier = Modifier.fillMaxWidth().padding(4.dp)
                    ) { Text(uiStr(R.string.l_ed_download_windows_components_visual_c_net)) }
                }
            }
        }
    }
}

@Composable
private fun ContainerVulkanExtensionsV2(
    context: Context,
    driver: String,
    blacklisted: String,
    onChanged: (String) -> Unit
) {
    val extensions = remember(driver) {
        runCatching { GPUInformation.enumerateExtensions(driver, context).toList().sorted() }.getOrDefault(emptyList())
    }
    if (extensions.isEmpty()) {
        SettingText("Disabled Vulkan Extensions", blacklisted, 2) { onChanged(it.replace(" ", "")) }
        return
    }
    val disabled = blacklisted.split(',').map(String::trim).filter(String::isNotBlank).toSet()
    val enabledCount = extensions.count { it !in disabled }
    var open by remember { mutableStateOf(false) }
    Surface(onClick = { open = true }, color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp)) {
            Text(uiStr(R.string.l_ed_vulkan_extensions), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(uiStr(R.string.l_ed_1_d_of_2_d_enabled, enabledCount, extensions.size), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
        }
    }
    if (open) {
        val selected = remember(blacklisted, open, extensions) {
            mutableStateListOf<String>().apply { addAll(extensions.filter { it !in disabled }) }
        }
        GlassDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                GlassButton(onClick = {
                    onChanged(extensions.filterNot { it in selected }.joinToString(",")); open = false
                }) { Text(uiStr(R.string.l_ed_done)) }
            },
            dismissButton = { GlassButton(style = GlassButtonStyle.Neutral, onClick = { open = false }) { Text(uiStr(R.string.l_qm_cancel)) } },
            title = { Text(uiStr(R.string.l_ed_vulkan_extensions)) },
            text = {
                LazyColumn(Modifier.heightIn(max = 460.dp)) {
                    items(extensions) { extension ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = extension in selected,
                                onCheckedChange = { checked ->
                                    if (checked) { if (extension !in selected) selected.add(extension) } else selected.remove(extension)
                                }
                            )
                            Text(extension, modifier = Modifier.weight(1f).padding(vertical = 10.dp))
                        }
                    }
                }
            }
        )
    }
}

private fun loadContainerGpuNamesV2(context: Context): List<String> {
    val result = linkedSetOf("Device")
    runCatching {
        val array = JSONArray(FileUtils.readString(context, "gpu_cards.json"))
        for (index in 0 until array.length()) {
            val name = array.optJSONObject(index)?.optString("name").orEmpty()
            if (name.isNotBlank()) result.add(name)
        }
    }
    return result.toList()
}

private fun loadContainerSoundFontsV2(context: Context): List<String> {
    val result = linkedSetOf("Disabled", MidiManager.DEFAULT_SF2_FILE)
    MidiManager.getSoundFontDir(context).listFiles()?.filter(File::isFile)?.sortedBy { it.name.lowercase() }?.forEach { result.add(it.name) }
    return result.toList()
}

private fun parseContainerComponentsV2(raw: String): Map<String, Int> {
    val result = mutableMapOf<String, Int>()
    raw.split(',').forEach { token ->
        val split = token.indexOf('=')
        if (split > 0) result[token.substring(0, split)] = token.substring(split + 1).toIntOrNull()?.coerceIn(0, 1) ?: 0
    }
    containerComponentRowsV2.forEach { (key, _) -> result.putIfAbsent(key, 0) }
    return result
}

private fun serializeContainerComponentsV2(values: Map<String, Int>): String = containerComponentRowsV2.joinToString(",") { (key, _) ->
    "$key=${values[key] ?: 0}"
}

private fun containerDesktopThemeValueV2(theme: String, background: String, wallpaperStamp: Long): String {
    val themeId = if (theme.equals("Light", true)) WineThemeManager.Theme.LIGHT else WineThemeManager.Theme.DARK
    val backgroundId = if (background.equals("Solid Color", true)) WineThemeManager.BackgroundType.COLOR else WineThemeManager.BackgroundType.IMAGE
    return if (backgroundId == WineThemeManager.BackgroundType.IMAGE)
        "$themeId,$backgroundId,#0277bd,$wallpaperStamp"
    else
        "$themeId,$backgroundId,#0277bd"
}

@Composable
private fun ScreenSizeSetting(
    entries: List<String>,
    selected: String,
    onSelected: (String) -> Unit
) {
    val context = LocalContext.current
    val nativeRes = remember(context) {
        val dm = context.resources.displayMetrics
        "${dm.widthPixels}x${dm.heightPixels}"
    }
    val nativeLabel = uiStr(R.string.l_screen_native)
    val customLabel = "Custom"

    data class ResItem(val raw: String, val res: String, val ratio: String, val width: Int, val height: Int)

    fun parse(raw: String): ResItem? {
        val m = Regex("""^\s*(\d{2,5})x(\d{2,5})\s*(?:\(([^)]+)\))?\s*$""").matchEntire(raw.trim()) ?: return null
        val w = m.groupValues[1].toIntOrNull() ?: return null
        val h = m.groupValues[2].toIntOrNull() ?: return null
        val ratio = m.groupValues[3].ifBlank { aspectRatioLabel(w, h) }
        return ResItem(raw, "${w}x${h}", ratio, w, h)
    }

    val parsed = remember(entries) { entries.mapNotNull { parse(it) } }
    val groups = remember(parsed) {
        val order = linkedMapOf<String, MutableList<ResItem>>()
        parsed.forEach { item ->
            order.getOrPut(item.ratio) { mutableListOf() }.add(item)
        }
        order.map { (ratio, items) ->
            ratio to items.sortedWith(compareBy<ResItem> { it.height }.thenBy { it.width }).distinctBy { it.res }
        }
    }

    val selectedNorm = normalizeResolution(selected)
    val isNative = selectedNorm.equals(nativeRes, true)
    val selectedGroup = if (isNative) null else groups.firstOrNull { (_, items) -> items.any { it.res.equals(selectedNorm, true) } }?.first
    val isCustom = !isNative && selectedGroup == null

    var expandedGroup by remember { mutableStateOf<String?>(selectedGroup) }
    var showCustom by remember(selectedNorm, isCustom) { mutableStateOf(isCustom) }

    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(uiStr(R.string.l_lbl_screen_size), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            when {
                isNative -> "$nativeLabel — $nativeRes"
                selectedGroup != null -> "$selectedGroup — $selectedNorm"
                selectedNorm.isNotBlank() -> selectedNorm
                else -> nativeLabel
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        SettingHint(SettingHints.of("Screen Size"))

        Spacer(Modifier.height(8.dp))

        groups.forEach { (ratio, items) ->
            val groupSelected = selectedGroup == ratio
            val expanded = expandedGroup == ratio
            Surface(
                onClick = { expandedGroup = if (expanded) null else ratio },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = if (groupSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else Color.Transparent
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(ratio, style = MaterialTheme.typography.bodyLarge, fontWeight = if (groupSelected) FontWeight.SemiBold else FontWeight.Medium)
                        Text(
                            if (groupSelected) selectedNorm else uiStr(R.string.l_lbl_screen_size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (groupSelected) Text("✓", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        if (expanded) Icons.Outlined.KeyboardArrowDown else Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            androidx.compose.animation.AnimatedVisibility(visible = expanded) {
                Column(Modifier.fillMaxWidth().padding(start = 12.dp, top = 2.dp, bottom = 4.dp)) {
                    items.forEach { item ->
                        val itemSelected = selectedNorm.equals(item.res, true)
                        Surface(
                            onClick = { onSelected(item.res); showCustom = false },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = if (itemSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    item.res,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (itemSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                                if (itemSelected) Text("✓", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .45f))
        Spacer(Modifier.height(4.dp))

        Surface(
            onClick = { showCustom = !showCustom; if (showCustom) expandedGroup = null },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = if (isCustom || showCustom) MaterialTheme.colorScheme.primary.copy(alpha = 0.06f) else Color.Transparent
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(customLabel, style = MaterialTheme.typography.bodyLarge, fontWeight = if (isCustom || showCustom) FontWeight.SemiBold else FontWeight.Medium)
                    if (isCustom && selectedNorm.isNotBlank()) {
                        Text(selectedNorm, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Icon(
                    if (showCustom) Icons.Outlined.KeyboardArrowDown else Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        androidx.compose.animation.AnimatedVisibility(visible = showCustom) {
            Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                SettingText("Custom resolution", selectedNorm) { onSelected(it) }
            }
        }

        Surface(
            onClick = { onSelected(nativeRes); showCustom = false; expandedGroup = null },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = if (isNative) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else Color.Transparent
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(nativeLabel, style = MaterialTheme.typography.bodyLarge, fontWeight = if (isNative) FontWeight.SemiBold else FontWeight.Medium)
                    Text(nativeRes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (isNative) Text("✓", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

private fun aspectRatioLabel(width: Int, height: Int): String {
    fun gcd(a: Int, b: Int): Int { var x = kotlin.math.abs(a); var y = kotlin.math.abs(b); while (y != 0) { val t = x % y; x = y; y = t }; return if (x == 0) 1 else x }
    val g = gcd(width, height)
    val w = width / g
    val h = height / g
    val known = mapOf(
        16 to 9 to "16:9", 4 to 3 to "4:3", 5 to 4 to "5:4", 16 to 10 to "16:10",
        20 to 9 to "20:9", 19 to 9 to "19:9", 21 to 9 to "21:9", 18 to 9 to "18:9",
        39 to 18 to "19.5:9"
    )
    known[w to h]?.let { return it }
    val ratio = width.toDouble() / height.toDouble()
    return when {
        kotlin.math.abs(ratio - 16.0 / 9.0) < 0.03 -> "16:9"
        kotlin.math.abs(ratio - 20.0 / 9.0) < 0.03 -> "20:9"
        kotlin.math.abs(ratio - 19.5 / 9.0) < 0.04 -> "19.5:9"
        kotlin.math.abs(ratio - 4.0 / 3.0) < 0.03 -> "4:3"
        kotlin.math.abs(ratio - 5.0 / 4.0) < 0.03 -> "5:4"
        kotlin.math.abs(ratio - 16.0 / 10.0) < 0.03 -> "16:10"
        else -> "$w:$h"
    }
}

/** New container: a normal one, or one for installing games from setup files / repacks. */
@Composable
private fun ContainerTemplateCard(selected: String, onNormal: () -> Unit, onSetup: () -> Unit) {
    SettingsCard {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(uiStr(R.string.l_tpl_title), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectionFilterChip(selected = selected == "normal", onClick = onNormal,
                    label = { Text(uiStr(R.string.l_tpl_normal)) })
                SelectionFilterChip(selected = selected == "setup", onClick = onSetup,
                    label = { Text(uiStr(R.string.l_tpl_setup)) })
            }
            if (selected == "setup") {
                Text(uiStr(R.string.l_tpl_setup_summary), style = MaterialTheme.typography.bodySmall)
                Text(uiStr(R.string.l_tpl_setup_warning), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
