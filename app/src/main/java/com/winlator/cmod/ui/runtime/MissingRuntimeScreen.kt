package com.winlator.cmod.ui.runtime

import com.winlator.cmod.ui.uiStr
import com.winlator.cmod.R
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.winlator.cmod.ui.glass.GlassButton
import com.winlator.cmod.ui.glass.GlassButtonStyle
import com.winlator.cmod.ui.glass.GlassIconPlate
import com.winlator.cmod.ui.glass.GlassScene
import com.winlator.cmod.ui.glass.GlassSurface
import com.winlator.cmod.ui.glass.GlassTokens

@Composable
internal fun MissingRuntimeScreen(
    onOpenComponents: () -> Unit,
    onDismiss: () -> Unit
) {
    GlassScene {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            GlassSurface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                shape = RoundedCornerShape(24.dp),
                flat = true,
                tint = GlassTokens.flatCardTint,
                fillAlphaOverride = GlassTokens.flatCardFillAlpha
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassIconPlate(modifier = Modifier.size(56.dp), shape = RoundedCornerShape(16.dp)) {
                        Icon(Icons.Outlined.Build, null, modifier = Modifier.size(30.dp), tint = Color.White)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        uiStr(R.string.l_runtime_missing_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        uiStr(R.string.l_runtime_missing_message),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    GlassButton(onClick = onOpenComponents, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            uiStr(R.string.l_runtime_missing_open_components),
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    GlassButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth(), style = GlassButtonStyle.Neutral) {
                        Text(uiStr(R.string.l_qm_cancel))
                    }
                }
            }
        }
    }
}
