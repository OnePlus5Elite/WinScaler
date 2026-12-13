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
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.winlator.cmod.ui.glass.GlassPrefs
import com.winlator.cmod.ui.glass.GlassScene
import com.winlator.cmod.ui.glass.GlassSurface
import com.winlator.cmod.ui.glass.GlassTokens

@Composable
internal fun OnboardingAccessScreen(back: (() -> Unit)?, next: () -> Unit) {
    if (GlassPrefs.enabled()) {
        GlassScene {
            AccessContent(back, next, glass = true)
        }
    } else {
        AccessContent(back, next, glass = false)
    }
}

@Composable
private fun AccessContent(back: (() -> Unit)?, next: () -> Unit, glass: Boolean) {
    val title = uiStr(R.string.l_ob_permissions)
    val action = uiStr(R.string.l_ob_grant_permissions)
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
                    com.winlator.cmod.ui.glass.GlassIconPlate(
                        modifier = Modifier.size(56.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Outlined.Security, null, modifier = Modifier.size(30.dp), tint = Color.White)
                    }
                } else {
                    Icon(Icons.Outlined.Security, null, modifier = Modifier.size(52.dp))
                }
                Spacer(Modifier.height(14.dp))
                Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    uiStr(R.string.l_ob_winscaler_needs_storage_and_notification_access),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(20.dp))
                GlassButton(onClick = next, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                    Icon(Icons.Outlined.NotificationsNone, null)
                    Spacer(Modifier.size(8.dp))
                    Text(action)
                }
                Spacer(Modifier.height(8.dp))
                if (back != null) {
                    GlassButton(style = GlassButtonStyle.Neutral, onClick = back, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text(uiStr(R.string.l_lib_back))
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
