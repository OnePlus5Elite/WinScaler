package com.winlator.cmod.ui.onboarding

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.winlator.cmod.ui.applyAppFullscreen
import com.winlator.cmod.ui.glass.GlassBackground
import com.winlator.cmod.ui.AppWindowMode
import com.winlator.cmod.ui.greeting.GreetingPrefs
import com.winlator.cmod.ui.greeting.GreetingScreen
import com.winlator.cmod.ui.profile.ProfileStore
import com.winlator.cmod.ui.theme.WinZTheme

@Immutable
data class OnboardingComponent @JvmOverloads constructor(
    val id: String,
    val type: String,
    val name: String,
    val installed: Boolean,
    val recommended: Boolean,
    val removable: Boolean,
    val runtimeIdentifier: String? = null,
    val inUse: Boolean = false,
    val bundled: Boolean = false,
    /** Publisher shown in the download screen's author selector (driver author / content source). */
    val author: String? = null
)

interface OnboardingCallbacks {
    fun onInstall(componentId: String)
    fun onRemove(componentId: String)
    fun onInstallBundledRuntime()
    fun onRemoveBundledRuntime()
    fun onBrowseLocal()
    fun onBrowseDriver()
    fun onRuntimeSelected(runtimeIdentifier: String)
    fun onRequestPermissions()
    fun onRetryCore()
    fun onCloseComponents()
}

class OnboardingComposeController internal constructor(
    private val coreReady: MutableState<Boolean>,
    private val coreProgress: MutableState<Int>,
    private val bundledWineInstalled: MutableState<Boolean>,
    private val bundledWineInUse: MutableState<Boolean>,
    private val components: MutableState<List<OnboardingComponent>>,
    private val installingId: MutableState<String?>,
    private val installingLabel: MutableState<String?>,
    private val installingProgress: MutableState<Int>
) {
    fun updateCore(ready: Boolean, progress: Int) {
        coreReady.value = ready
        coreProgress.value = progress.coerceIn(0, 100)
    }

    fun updateBundledRuntime(installed: Boolean, inUse: Boolean) {
        bundledWineInstalled.value = installed
        bundledWineInUse.value = inUse
    }

    fun setComponents(value: List<OnboardingComponent>) {
        components.value = value.toList()
    }

    fun setInstallBusy(componentId: String?, busy: Boolean) {
        installingId.value = if (busy) componentId else null
        if (busy) {
            installingLabel.value = null
            installingProgress.value = -1
        } else {
            installingLabel.value = null
            installingProgress.value = -1
        }
    }

    fun updateInstallProgress(label: String?, progress: Int) {
        installingLabel.value = label
        installingProgress.value = progress.coerceIn(-1, 100)
    }
}

object OnboardingComposeHost {
    @JvmStatic
    fun attach(
        activity: ComponentActivity,
        initialCoreReady: Boolean,
        initialCoreProgress: Int,
        initialBundledWineInstalled: Boolean,
        initialBundledWineInUse: Boolean,
        componentManagerMode: Boolean,
        callbacks: OnboardingCallbacks
    ): OnboardingComposeController {
        val ready = mutableStateOf(initialCoreReady)
        val progress = mutableStateOf(initialCoreProgress)
        val bundledInstalled = mutableStateOf(initialBundledWineInstalled)
        val bundledInUse = mutableStateOf(initialBundledWineInUse)
        val components = mutableStateOf<List<OnboardingComponent>>(emptyList())
        val installing = mutableStateOf<String?>(null)
        val installLabel = mutableStateOf<String?>(null)
        val installProgress = mutableStateOf(-1)
        val controller = OnboardingComposeController(
            ready,
            progress,
            bundledInstalled,
            bundledInUse,
            components,
            installing,
            installLabel,
            installProgress
        )
        val needsGreeting = !componentManagerMode && !GreetingPrefs.isShown(activity)

        applyAppFullscreen(activity)
        activity.setContent {
            WinZTheme {
                OnboardingFlow(
                    ready,
                    progress,
                    bundledInstalled,
                    bundledInUse,
                    components,
                    installing,
                    installLabel,
                    installProgress,
                    componentManagerMode,
                    needsGreeting,
                    callbacks
                )
            }
        }
        AppWindowMode.installContentInsets(activity.findViewById(android.R.id.content), true)
        return controller
    }
}

private enum class OnboardingPage { Greeting, Preparing, Profile, Components, Access }

@Composable
private fun OnboardingFlow(
    ready: State<Boolean>,
    progress: State<Int>,
    bundledInstalled: State<Boolean>,
    bundledInUse: State<Boolean>,
    components: State<List<OnboardingComponent>>,
    installing: State<String?>,
    installingLabel: State<String?>,
    installingProgress: State<Int>,
    managerMode: Boolean,
    needsGreeting: Boolean,
    cb: OnboardingCallbacks
) {
    val context = LocalContext.current
    // The first launch is short: one handwritten hello, detect the GPU silently, wait for the
    // core files, then ask for the permissions the app needs. The component manager form of
    // this screen is still reachable from Settings.
    var page by rememberSaveable(managerMode) {
        mutableStateOf(
            when {
                managerMode -> OnboardingPage.Components
                needsGreeting -> OnboardingPage.Greeting
                !ready.value -> OnboardingPage.Preparing
                !ProfileStore.hasProfile(context) -> OnboardingPage.Profile
                else -> OnboardingPage.Access
            }
        )
    }

    LaunchedEffect(ready.value, page) {
        if (!managerMode && page == OnboardingPage.Preparing && ready.value) {
            page = if (ProfileStore.hasProfile(context)) OnboardingPage.Access
            else OnboardingPage.Profile
        }
    }

    Box(Modifier.fillMaxSize()) {
        GlassBackground()
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout)) {
            AnimatedContent(
                targetState = page,
                transitionSpec = {
            fadeIn(tween(420, easing = FastOutSlowInEasing)) togetherWith
                fadeOut(tween(280, easing = FastOutSlowInEasing))
        },
        label = "onboardingPage"
    ) { current ->
        when (current) {
            OnboardingPage.Greeting -> GreetingScreen(
                onContinue = {
                    GreetingPrefs.markShown(context)
                    page = when {
                        !ready.value -> OnboardingPage.Preparing
                        ProfileStore.hasProfile(context) -> OnboardingPage.Access
                        else -> OnboardingPage.Profile
                    }
                }
            )

            OnboardingPage.Preparing -> OnboardingPreparingScreen(
                progress = progress.value,
                ready = ready.value,
                onRetry = { cb.onRetryCore() },
                onContinue = {
                    page = if (ProfileStore.hasProfile(context)) OnboardingPage.Access
                    else OnboardingPage.Profile
                }
            )

            OnboardingPage.Profile -> OnboardingProfileScreen(
                onDone = { page = OnboardingPage.Access },
                onSkip = { page = OnboardingPage.Access }
            )

            OnboardingPage.Components -> OnboardingComponentsScreen(
                ready = ready,
                progress = progress,
                bundledInstalled = bundledInstalled,
                bundledInUse = bundledInUse,
                all = components.value,
                installing = installing.value,
                installingLabel = installingLabel.value,
                installingProgress = installingProgress.value,
                managerMode = managerMode,
                onBack = { cb.onCloseComponents() },
                onContinue = { cb.onCloseComponents() },
                cb = cb
            )

            OnboardingPage.Access -> OnboardingAccessScreen(
                back = null,
                next = { cb.onRequestPermissions() }
            )
        }
            }
        }
    }
}
