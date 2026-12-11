package com.winlator.cmod.ui.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.winlator.cmod.ui.glass.GlassScreen
import com.winlator.cmod.ui.profile.ProfileEditorScreen
import com.winlator.cmod.ui.profile.ProfileStore

@Composable
internal fun OnboardingProfileScreen(onDone: () -> Unit, onSkip: () -> Unit) {
    val context = LocalContext.current
    val existing = remember { ProfileStore.load(context) }
    if (existing != null) {
        LaunchedEffect(Unit) { onDone() }
        return
    }
    GlassScreen {
        ProfileEditorScreen(
            initial = null,
            onboarding = true,
            onCancel = onSkip,
            onSkip = onSkip,
            onSave = { profile ->
                ProfileStore.save(context, profile)
                onDone()
            }
        )
    }
}
