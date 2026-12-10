package com.winlator.cmod.ui.greeting

import android.content.Context
import java.util.Locale

/**
 * One greeting per language, in the order they are shown. The locale of the device goes first,
 * then English and the rest. Languages whose script the handwritten font does not cover are
 * rendered with the system font instead so the message never turns into tofu.
 */
data class GreetingWord(
    val language: String,
    val text: String,
    val rtl: Boolean = false,
    val handwriting: Boolean = true
)

object GreetingLanguages {
    private val ALL = listOf(
        GreetingWord("en", "Hello"),
        GreetingWord("ru", "Привет"),
        GreetingWord("es", "Hola"),
        GreetingWord("fr", "Bonjour"),
        GreetingWord("de", "Hallo"),
        GreetingWord("pt", "Olá"),
        GreetingWord("it", "Ciao"),
        GreetingWord("uk", "Привіт"),
        GreetingWord("tr", "Merhaba"),
        GreetingWord("pl", "Cześć"),
        GreetingWord("ja", "こんにちは", handwriting = false),
        GreetingWord("ko", "안녕하세요", handwriting = false),
        GreetingWord("zh", "你好", handwriting = false),
        GreetingWord("ar", "مرحبا", rtl = true, handwriting = false),
        GreetingWord("hi", "नमस्ते", handwriting = false)
    )

    /** The system language first (if supported), then the remaining languages in display order. */
    fun orderedForSystem(context: Context): List<GreetingWord> {
        val language = systemLanguage(context)
        val primary = ALL.firstOrNull { it.language == language } ?: return ALL
        return buildList(ALL.size) {
            add(primary)
            ALL.forEach { if (it !== primary) add(it) }
        }
    }

    private fun systemLanguage(context: Context): String {
        val locales = context.resources.configuration.locales
        val locale = if (locales.isEmpty) Locale.getDefault() else locales[0]
        val language = locale.language.lowercase(Locale.ROOT)
        return language
    }
}
