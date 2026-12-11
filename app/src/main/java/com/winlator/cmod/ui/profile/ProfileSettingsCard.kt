package com.winlator.cmod.ui.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.winlator.cmod.R
import com.winlator.cmod.ui.glass.GlassIconPlate
import com.winlator.cmod.ui.glass.GlassPreferenceCard
import com.winlator.cmod.ui.uiStr

@Composable
fun ProfileSettingsCard(profile: UserProfile?, onClick: () -> Unit) {
    GlassPreferenceCard(onClick = onClick) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (profile != null) {
                ProfileAvatar(
                    profile = profile,
                    size = 48.dp,
                    shape = RoundedCornerShape(16.dp)
                )
            } else {
                GlassIconPlate(Modifier.size(48.dp), RoundedCornerShape(16.dp)) {
                    Icon(
                        Icons.Outlined.Person,
                        null,
                        modifier = Modifier.size(26.dp),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    profile?.name ?: uiStr(R.string.l_profile_create),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (profile == null) uiStr(R.string.l_profile_create_hint)
                    else uiStr(
                        R.string.l_profile_meta,
                        profile.nickname,
                        uiStr(
                            when (profile.type) {
                                ProfileType.GOOGLE -> R.string.l_profile_google
                                ProfileType.LOCAL -> R.string.l_profile_local
                            }
                        )
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                Icons.Outlined.Edit,
                uiStr(R.string.l_profile_edit),
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
