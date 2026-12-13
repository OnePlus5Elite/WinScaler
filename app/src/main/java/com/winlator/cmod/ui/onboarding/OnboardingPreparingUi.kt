package com.winlator.cmod.ui.onboarding

import com.winlator.cmod.ui.uiStr
import com.winlator.cmod.ui.glass.GlassButton
import com.winlator.cmod.ui.glass.GlassButtonStyle
import com.winlator.cmod.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.winlator.cmod.ui.glass.GlassIconPlate
import com.winlator.cmod.ui.glass.GlassPrefs
import com.winlator.cmod.ui.glass.GlassScene
import com.winlator.cmod.ui.glass.GlassSurface
import com.winlator.cmod.ui.glass.GlassTokens

/**
 * The only waiting step of the first launch: the system files are unpacked here.
 * It shows real progress and lets the user retry if the unpacking failed.
 */
@Composable
internal fun OnboardingPreparingScreen(
    progress: Int,
    ready: Boolean,
    onRetry: () -> Unit,
    onContinue: () -> Unit
) {
    if (GlassPrefs.enabled()) {
        GlassScene { PreparingContent(progress, ready, onRetry, onContinue, glass = true) }
    } else {
        PreparingContent(progress, ready, onRetry, onContinue, glass = false)
    }
}

@Composable
private fun PreparingContent(
    progress: Int,
    ready: Boolean,
    onRetry: () -> Unit,
    onContinue: () -> Unit,
    glass: Boolean
) {
    val title = uiStr(if (ready) R.string.l_ob_winscaler_core_is_ready else R.string.l_ob_preparing_environment)
    val message = if (ready) null
    else uiStr(R.string.l_ob_preparing_winscaler_core_in_the_background)
    Box(
        Modifier.fillMaxSize().then(if (glass) Modifier else Modifier.background(MaterialTheme.colorScheme.background)),
        contentAlignment = Alignment.Center
    ) {
        val body: @Composable () -> Unit = {
            Column(
                Modifier.fillMaxWidth().padding(if (glass) 24.dp else 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (glass) {
                    GlassIconPlate(modifier = Modifier.size(56.dp), shape = RoundedCornerShape(16.dp)) {
                        Icon(Icons.Outlined.CloudDownload, null, modifier = Modifier.size(30.dp), tint = Color.White)
                    }
                } else {
                    Icon(Icons.Outlined.CloudDownload, null, modifier = Modifier.size(52.dp))
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                if (message != null) {
                    Text(
                        message,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(20.dp))
                if (ready || progress >= 100) {
                    LinearProgressIndicator(progress = { 1f }, modifier = Modifier.fillMaxWidth())
                } else if (progress > 0) {
                    LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
                } else {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(20.dp))
                if (ready) {
                    GlassButton(onClick = onContinue, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                        Text(uiStr(R.string.l_ob_continue))
                    }
                } else {
                    GlassButton(style = GlassButtonStyle.Neutral, onClick = onRetry, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text(uiStr(R.string.l_ob_retry))
                    }
                }
            }
        }
        if (glass) {
            GlassSurface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(24.dp),
                flat = true,
                tint = GlassTokens.flatCardTint,
                fillAlphaOverride = GlassTokens.flatCardFillAlpha
            ) { body() }
        } else {
            body()
        }
    }
}
