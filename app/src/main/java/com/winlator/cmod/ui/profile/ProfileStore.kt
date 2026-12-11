package com.winlator.cmod.ui.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class ProfileType { LOCAL, GOOGLE }

data class UserProfile(
    val type: ProfileType,
    val name: String,
    val nickname: String,
    val builtinAvatarId: String,
    val customAvatarPath: String?,
    val nicknameChanged: Boolean
)

object NicknameRules {
    private val allowed = Regex("^[\\p{L}\\p{N}_ ]{3,20}$")

    fun isValid(value: String): Boolean = allowed.matches(value)
}

object ProfileStore {
    private const val PREFS = "winz_profile"
    private const val KEY_TYPE = "type"
    private const val KEY_NAME = "name"
    private const val KEY_NICKNAME = "nickname"
    private const val KEY_AVATAR_ID = "avatar_id"
    private const val KEY_AVATAR_PATH = "avatar_path"
    private const val KEY_NICKNAME_CHANGED = "nickname_changed"
    private const val AVATAR_FILE = "profile_avatar.jpg"
    private const val AVATAR_SIZE = 512

    fun load(context: Context): UserProfile? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val nickname = prefs.getString(KEY_NICKNAME, null)?.trim().orEmpty()
        if (nickname.isEmpty()) return null
        val name = prefs.getString(KEY_NAME, null)?.trim().orEmpty().ifEmpty { nickname }
        val type = runCatching {
            ProfileType.valueOf(prefs.getString(KEY_TYPE, ProfileType.LOCAL.name).orEmpty())
        }.getOrDefault(ProfileType.LOCAL)
        val avatarId = prefs.getString(KEY_AVATAR_ID, null) ?: BuiltinAvatars.defaultId
        val avatarPath = prefs.getString(KEY_AVATAR_PATH, null)?.takeIf { File(it).isFile }
        return UserProfile(
            type = type,
            name = name,
            nickname = nickname,
            builtinAvatarId = avatarId,
            customAvatarPath = avatarPath,
            nicknameChanged = prefs.getBoolean(KEY_NICKNAME_CHANGED, false)
        )
    }

    fun save(context: Context, profile: UserProfile) {
        if (profile.customAvatarPath == null) customAvatarFile(context).delete()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TYPE, profile.type.name)
            .putString(KEY_NAME, profile.name.trim())
            .putString(KEY_NICKNAME, profile.nickname.trim())
            .putString(KEY_AVATAR_ID, profile.builtinAvatarId)
            .putString(KEY_AVATAR_PATH, profile.customAvatarPath)
            .putBoolean(KEY_NICKNAME_CHANGED, profile.nicknameChanged)
            .apply()
    }

    fun hasProfile(context: Context): Boolean = load(context) != null

    fun customAvatarFile(context: Context): File = File(context.filesDir, AVATAR_FILE)

    suspend fun importAvatar(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return@withContext null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
        var sampleSize = 1
        while (bounds.outWidth / (sampleSize * 2) >= AVATAR_SIZE &&
            bounds.outHeight / (sampleSize * 2) >= AVATAR_SIZE
        ) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val source = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            ?: return@withContext null
        val side = minOf(source.width, source.height)
        if (side <= 0) {
            source.recycle()
            return@withContext null
        }
        val left = (source.width - side) / 2
        val top = (source.height - side) / 2
        val square = Bitmap.createBitmap(source, left, top, side, side)
        val scaled = Bitmap.createScaledBitmap(square, AVATAR_SIZE, AVATAR_SIZE, true)
        val file = customAvatarFile(context)
        FileOutputStream(file).use { output ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 90, output)
        }
        if (scaled !== square) scaled.recycle()
        if (square !== source) square.recycle()
        source.recycle()
        file.absolutePath
    }
}
