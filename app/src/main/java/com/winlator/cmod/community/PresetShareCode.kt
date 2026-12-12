package com.winlator.cmod.community

import android.graphics.Bitmap
import android.util.Base64
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import org.json.JSONObject

/**
 * A preset or an on-screen controls profile packed for sharing as text or a QR code.
 *
 * The envelope is JSON with an explicit [SCHEMA_VERSION], packed as base64url. Importing goes
 * through [CommunityPreset.parse] and [CommunityPreset.cleanControls], so only known keys and
 * element fields are kept, and env vars that would override the system are dropped.
 */
object PresetShareCode {
    const val SCHEMA_VERSION = 1
    const val MAX_TEXT = 64 * 1024

    enum class Error { EMPTY, TOO_LARGE, BAD_BASE64, BAD_JSON, VERSION, NO_DATA, QR }

    data class Package(
        val kind: String,
        val name: String,
        val game: String,
        val author: String,
        val preset: CommunityPreset?,
        val controls: JSONObject?,
    ) {
        val hasSettings: Boolean get() = preset?.settings?.isNotEmpty() == true
        val hasControls: Boolean get() = controls != null || preset?.controls != null

        /** The package as a preset [PresetApply] can apply. */
        fun toPreset(): CommunityPreset? = preset ?: controls?.let { c ->
            CommunityPreset(
                id = "share-${CommunityPreset.newId()}",
                game = game,
                exe = "",
                title = name.ifBlank { c.optString("name") },
                notes = "",
                author = author,
                created = System.currentTimeMillis() / 1000,
                deviceModel = "", soc = "", gpu = "", android = 0, appVersion = "",
                requires = CommunityPreset.Requires(),
                settings = emptyMap(),
                ownerHash = "",
                controls = c,
            )
        }
    }

    sealed interface Decoded {
        data class Ok(val pkg: Package) : Decoded
        data class Fail(val error: Error) : Decoded
    }

    /** The whole preset (settings and, when present, controls). The author is only kept on request. */
    fun encode(preset: CommunityPreset, includeAuthor: Boolean): String {
        val copy = preset.copy(
            author = if (includeAuthor) preset.author else "",
            ownerHash = "",
        )
        return encodeEnvelope(
            kind = if (copy.settings.isEmpty() && copy.controls != null) "controls" else "preset",
            name = copy.title.ifBlank { copy.controlsName },
            game = copy.game,
            author = copy.author,
            preset = copy,
            controls = null,
        )
    }

    /** A controls layout without any settings. */
    fun encodeControls(controls: JSONObject, game: String, author: String, includeAuthor: Boolean): String {
        val clean = CommunityPreset.cleanControls(controls) ?: controls
        return encodeEnvelope(
            kind = "controls",
            name = clean.optString("name"),
            game = game,
            author = if (includeAuthor) author else "",
            preset = null,
            controls = clean,
        )
    }

    private fun encodeEnvelope(
        kind: String,
        name: String,
        game: String,
        author: String,
        preset: CommunityPreset?,
        controls: JSONObject?,
    ): String {
        val root = JSONObject()
        root.put("schemaVersion", SCHEMA_VERSION)
        root.put("kind", kind)
        root.put("name", name.take(80))
        root.put("game", game.take(120))
        if (author.isNotBlank()) root.put("author", author.take(40))
        root.put("created", System.currentTimeMillis() / 1000)
        preset?.let { root.put("preset", it.toJson()) }
        controls?.let { root.put("controls", it) }
        val bytes = root.toString().toByteArray(Charsets.UTF_8)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    fun decode(text: String): Decoded {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return Decoded.Fail(Error.EMPTY)
        if (trimmed.length > MAX_TEXT) return Decoded.Fail(Error.TOO_LARGE)
        val clean = trimmed.filterNot { it.isWhitespace() }
        if (clean.isEmpty()) return Decoded.Fail(Error.EMPTY)
        val bytes = decodeBase64(clean) ?: return Decoded.Fail(Error.BAD_BASE64)
        val root = runCatching { JSONObject(String(bytes, Charsets.UTF_8)) }.getOrNull()
            ?: return Decoded.Fail(Error.BAD_JSON)
        if (root.optInt("schemaVersion", -1) != SCHEMA_VERSION) return Decoded.Fail(Error.VERSION)
        val kind = root.optString("kind", "preset").ifBlank { "preset" }
        val preset = root.optJSONObject("preset")?.let { CommunityPreset.parse(it) }?.copy(ownerHash = "")
        val controls = CommunityPreset.cleanControls(root.optJSONObject("controls"))
        val pkg = Package(
            kind = kind,
            name = root.optString("name").ifBlank { preset?.title.orEmpty().ifBlank { controls?.optString("name").orEmpty() } }.take(80),
            game = root.optString("game").ifBlank { preset?.game.orEmpty() }.take(120),
            author = root.optString("author").take(40),
            preset = preset,
            controls = controls,
        )
        val ok = when (kind) {
            "controls" -> pkg.controls != null || pkg.preset?.controls != null
            else -> pkg.preset != null
        }
        return if (ok) Decoded.Ok(pkg) else Decoded.Fail(Error.NO_DATA)
    }

    private fun decodeBase64(clean: String): ByteArray? {
        val urlFlags = Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        runCatching { Base64.decode(clean, urlFlags) }.getOrNull()?.let { return it }
        return runCatching { Base64.decode(clean, Base64.DEFAULT) }.getOrNull()
    }

    /** A black-and-white QR bitmap, or null when the text is too large for a QR code. */
    fun qr(text: String, size: Int = 720): Bitmap? = runCatching {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.L,
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to 1,
        )
        val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints)
        val pixels = IntArray(matrix.width * matrix.height)
        for (y in 0 until matrix.height) {
            val row = y * matrix.width
            for (x in 0 until matrix.width) {
                pixels[row + x] = if (matrix.get(x, y)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
            }
        }
        Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888).also {
            it.setPixels(pixels, 0, matrix.width, 0, 0, matrix.width, matrix.height)
        }
    }.getOrNull()

    /** Reads the first QR code from a picture. */
    fun decodeQr(bitmap: Bitmap): String? = runCatching {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val source = RGBLuminanceSource(width, height, pixels)
        val binary = BinaryBitmap(HybridBinarizer(source))
        val hints = mapOf(
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
        )
        MultiFormatReader().apply { setHints(hints) }.decode(binary).text
    }.getOrNull()
}
