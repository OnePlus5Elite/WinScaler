package com.winlator.cmod.ui.profile

import androidx.compose.ui.graphics.Color

enum class AvatarGlyph {
    CIRCLE, TRIANGLE, DIAMOND, STAR, HEXAGON, RING, WAVE, CROSS, BOLT, ORBIT
}

data class BuiltinAvatar(
    val id: String,
    val glyph: AvatarGlyph,
    val background: List<Color>,
    val ink: Color
)

object BuiltinAvatars {
    private val palettes = listOf(
        listOf(Color(0xFF1D4ED8), Color(0xFF60A5FA)),
        listOf(Color(0xFF7C3AED), Color(0xFFF472B6)),
        listOf(Color(0xFF0F766E), Color(0xFF2DD4BF)),
        listOf(Color(0xFFBE123C), Color(0xFFFB7185)),
        listOf(Color(0xFFB45309), Color(0xFFFBBF24)),
        listOf(Color(0xFF166534), Color(0xFF4ADE80))
    )

    val all: List<BuiltinAvatar> = buildList {
        AvatarGlyph.entries.forEachIndexed { glyphIndex, glyph ->
            repeat(3) { paletteIndex ->
                val index = glyphIndex * 3 + paletteIndex + 1
                val palette = palettes[(glyphIndex + paletteIndex * 2) % palettes.size]
                add(
                    BuiltinAvatar(
                        id = "avatar_%02d".format(index),
                        glyph = glyph,
                        background = palette,
                        ink = Color.White.copy(alpha = 0.94f)
                    )
                )
            }
        }
    }

    val defaultId: String = all.first().id

    fun byId(id: String?): BuiltinAvatar =
        all.firstOrNull { it.id == id } ?: all.first()
}
