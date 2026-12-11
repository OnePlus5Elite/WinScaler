package com.winlator.cmod.ui.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.winlator.cmod.R
import com.winlator.cmod.ui.glass.GlassButton
import com.winlator.cmod.ui.glass.GlassCard
import com.winlator.cmod.ui.glass.GlassPrefs
import com.winlator.cmod.ui.uiStr
import kotlinx.coroutines.launch

@Composable
fun ProfileEditorScreen(
    initial: UserProfile?,
    onCancel: () -> Unit,
    onSave: (UserProfile) -> Unit,
    onboarding: Boolean = false,
    onSkip: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val creating = initial == null
    var typeName by remember { mutableStateOf(initial?.type?.name ?: ProfileType.LOCAL.name) }
    val type = ProfileType.valueOf(typeName)
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var nickname by remember { mutableStateOf(initial?.nickname.orEmpty()) }
    var builtinAvatarId by remember { mutableStateOf(initial?.builtinAvatarId ?: BuiltinAvatars.defaultId) }
    var customAvatarPath by remember { mutableStateOf(initial?.customAvatarPath) }
    var nicknameChanged by remember { mutableStateOf(initial?.nicknameChanged ?: false) }
    var error by remember { mutableStateOf<String?>(null) }
    var importing by remember { mutableStateOf(false) }
    val nicknameLocked = !creating && nicknameChanged
    val googleAvailable = GoogleProfileAuth.isAvailable()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        importing = true
        scope.launch {
            val path = ProfileStore.importAvatar(context, uri)
            importing = false
            if (path == null) {
                error = uiStr(R.string.l_profile_image_error)
            } else {
                customAvatarPath = path
                error = null
            }
        }
    }

    fun submit() {
        if (importing) return
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            error = uiStr(R.string.l_profile_name_invalid)
            return
        }
        val clean = nickname.trim()
        if (!NicknameRules.isValid(clean)) {
            error = uiStr(R.string.l_profile_nickname_invalid)
            return
        }
        val changed = if (creating) false else nicknameChanged || clean != initial?.nickname
        onSave(
            UserProfile(
                type = type,
                name = cleanName,
                nickname = clean,
                builtinAvatarId = builtinAvatarId,
                customAvatarPath = customAvatarPath,
                nicknameChanged = changed
            )
        )
    }

    val preview = UserProfile(
        type = type,
        name = name,
        nickname = nickname,
        builtinAvatarId = builtinAvatarId,
        customAvatarPath = customAvatarPath,
        nicknameChanged = nicknameChanged
    )

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    uiStr(if (creating) R.string.l_profile_create else R.string.l_profile_edit),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    uiStr(R.string.l_profile_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!onboarding) {
                IconButton(onClick = onCancel) {
                    Icon(Icons.Outlined.Close, uiStr(R.string.l_profile_cancel))
                }
            }
        }

        if (creating) {
            Text(
                uiStr(R.string.l_profile_choose_type),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            TypeChoice(
                icon = Icons.Outlined.Person,
                title = uiStr(R.string.l_profile_local),
                subtitle = uiStr(R.string.l_profile_local_hint),
                selected = type == ProfileType.LOCAL,
                enabled = true,
                onClick = { typeName = ProfileType.LOCAL.name }
            )
            TypeChoice(
                icon = Icons.Outlined.AccountCircle,
                title = uiStr(R.string.l_profile_google),
                subtitle = uiStr(
                    if (googleAvailable) R.string.l_profile_google_hint
                    else R.string.l_profile_google_unavailable
                ),
                selected = type == ProfileType.GOOGLE,
                enabled = googleAvailable,
                onClick = { typeName = ProfileType.GOOGLE.name }
            )
        } else {
            TypeSummary(type)
        }

        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    uiStr(R.string.l_profile_avatar),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(12.dp))
                ProfileAvatar(
                    profile = preview,
                    size = 84.dp,
                    shape = RoundedCornerShape(24.dp)
                )
                Spacer(Modifier.height(14.dp))
                BuiltinAvatars.all.chunked(5).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { avatar ->
                            AvatarChoice(
                                avatar = avatar,
                                selected = customAvatarPath == null && builtinAvatarId == avatar.id,
                                onClick = {
                                    builtinAvatarId = avatar.id
                                    customAvatarPath = null
                                    error = null
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                OutlinedButton(
                    onClick = {
                        picker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !importing
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, null)
                    Spacer(Modifier.width(8.dp))
                    Text(uiStr(R.string.l_profile_choose_gallery))
                }
            }
        }

        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(uiStr(R.string.l_profile_name)) },
                    supportingText = { Text(uiStr(R.string.l_profile_name_hint)) }
                )
            }
        }

        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = nickname,
                    onValueChange = {
                        if (!nicknameLocked) {
                            nickname = it
                            error = null
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !nicknameLocked,
                    singleLine = true,
                    isError = error == uiStr(R.string.l_profile_nickname_invalid),
                    label = { Text(uiStr(R.string.l_profile_nickname)) },
                    supportingText = {
                        Text(
                            uiStr(
                                if (nicknameLocked) R.string.l_profile_nickname_locked
                                else R.string.l_profile_nickname_hint
                            )
                        )
                    }
                )
            }
        }

        if (error != null) {
            Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
        }

        if (GlassPrefs.enabled()) {
            GlassButton(
                onClick = ::submit,
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(
                    uiStr(if (onboarding) R.string.l_profile_done else R.string.l_profile_save),
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            Button(
                onClick = ::submit,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                enabled = !importing
            ) {
                Text(uiStr(if (onboarding) R.string.l_profile_done else R.string.l_profile_save))
            }
        }

        TextButton(
            onClick = { (onSkip ?: onCancel)() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                uiStr(
                    if (onboarding) R.string.l_profile_skip
                    else R.string.l_profile_cancel
                )
            )
        }
        Spacer(Modifier.height(if (onboarding) 8.dp else 96.dp))
    }
}

@Composable
private fun TypeChoice(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.55f)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant,
                shape = shape
            ),
        shape = shape,
        strong = selected,
        onClick = if (enabled) onClick else null
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, Modifier.size(28.dp), tint = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TypeSummary(type: ProfileType) {
    GlassCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (type == ProfileType.GOOGLE) Icons.Outlined.AccountCircle else Icons.Outlined.Person,
                null,
                Modifier.size(28.dp),
                tint = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    uiStr(R.string.l_profile_type),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    uiStr(
                        if (type == ProfileType.GOOGLE) R.string.l_profile_google
                        else R.string.l_profile_local
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun AvatarChoice(
    avatar: BuiltinAvatar,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier
            .size(44.dp)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant,
                shape = shape
            )
            .padding(2.dp)
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        ProfileAvatar(
            profile = UserProfile(
                type = ProfileType.LOCAL,
                name = "preview",
                nickname = "preview",
                builtinAvatarId = avatar.id,
                customAvatarPath = null,
                nicknameChanged = false
            ),
            size = 40.dp,
            shape = shape
        )
    }
}
