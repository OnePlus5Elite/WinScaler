package com.winlator.cmod.ui.theme

import android.R as AndroidR
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.ColorStateList
import android.view.View
import androidx.appcompat.widget.Toolbar
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.graphics.ColorUtils
import androidx.drawerlayout.widget.DrawerLayout
import androidx.preference.PreferenceManager
import com.google.android.material.navigation.NavigationView
import com.winlator.cmod.MainActivity
import com.winlator.cmod.R

enum class WinlatorThemeType(
    val id: String,
    val displayName: String,
    val description: String
) {
    AMOLED("amoled", "AMOLED", "Pure black background for OLED displays");

    companion object {
        /** WinScaler ships a single (AMOLED) look; every old or unknown id maps to it. */
        fun fromId(id: String?): WinlatorThemeType = AMOLED
    }
}

object WinlatorThemeManager {
    private const val PREF_KEY = "winlator_ui_theme"
    private const val PREF_ACCENT = "winlator_ui_accent"
    private const val PREF_ACCENT_CHOSEN = "winlator_ui_accent_chosen"
    private val legacyGreenAccent = 0xFF9DC9A8.toInt()
    private val currentState = mutableStateOf(WinlatorThemeType.AMOLED)
    /** Accent colour (ARGB) for buttons, switches and selection, 0 = the theme's default. */
    private val accentState = androidx.compose.runtime.mutableIntStateOf(0)
    private var initialized = false

    private fun ensureInitialized(context: Context) {
        if (initialized) return
        val prefs = PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
        // Only AMOLED is kept: a theme saved by an older build (or an unknown id) is switched to it.
        currentState.value = WinlatorThemeType.AMOLED
        if (prefs.getString(PREF_KEY, null) != WinlatorThemeType.AMOLED.id) {
            prefs.edit().putString(PREF_KEY, WinlatorThemeType.AMOLED.id).apply()
        }
        accentState.intValue = prefs.getInt(PREF_ACCENT, 0)
        if (!prefs.getBoolean(PREF_ACCENT_CHOSEN, false) && accentState.intValue == legacyGreenAccent) {
            // Older builds shipped the green theme colour as if it were a user choice.
            accentState.intValue = 0
            prefs.edit().remove(PREF_ACCENT).apply()
        }
        initialized = true
    }

    @Composable
    fun currentTheme(): WinlatorThemeType {
        val context = LocalContext.current
        ensureInitialized(context)
        return currentState.value
    }

    fun currentTheme(context: Context): WinlatorThemeType {
        ensureInitialized(context)
        return currentState.value
    }

    /** The accent colour; read in composition, so changing it recolours the UI at once. */
    val accent: Int get() = accentState.intValue

    fun accent(context: Context): Int { ensureInitialized(context); return accentState.intValue }

    fun setAccent(context: Context, argb: Int) {
        ensureInitialized(context)
        PreferenceManager.getDefaultSharedPreferences(context.applicationContext).edit()
            .putInt(PREF_ACCENT, argb)
            .putBoolean(PREF_ACCENT_CHOSEN, true)
            .apply()
        accentState.intValue = argb
    }

    fun setTheme(context: Context, theme: WinlatorThemeType) {
        ensureInitialized(context)
        if (currentState.value == theme) return
        PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
            .edit()
            .putString(PREF_KEY, theme.id)
            .apply()
        currentState.value = theme
    }
}

/**
 * GameHub 7.0.1 palette, exact values from the decompiled `GameHubColors.Dark` (`n0f.q`) and
 * `PublisherPalette` (`dgv.a` / `tmv`): background #000000, surface1 #141416, surface2 #1C1C1E,
 * surface3 #2C2C2E, foreground #FFFFFFFF, foregroundSecondary #A1A1A6, accent #D2FF30,
 * onAccent #0A0A0C, urgent #F5A524, subtleBorder #1CFFFFFF, divider #1FFFFFFF.
 * The visible ambient backdrop keeps WinScaler's #0B0C0E base (see GlassTokens.ambientBase).
 */
private val GameHubColors = darkColorScheme(
    primary = Color(0xFFD2FF30), onPrimary = Color(0xFF0A0A0C),
    primaryContainer = Color(0xFF1C1C1E), onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFD2FF30), onSecondary = Color(0xFF0A0A0C),
    secondaryContainer = Color(0xFF141416), onSecondaryContainer = Color(0xFFFFFFFF),
    background = Color(0xFF000000), onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF141416), onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF1C1C1E), onSurfaceVariant = Color(0xFFA1A1A6),
    outline = Color(0x1CFFFFFF), outlineVariant = Color(0x1FFFFFFF),
    error = Color(0xFFF5A524), onError = Color(0xFF0A0A0C)
)

private val AmoledColors = GameHubColors


/** The theme's colours with the accent colour (Settings > Appearance) over them. */
internal fun winlatorColorScheme(theme: WinlatorThemeType): ColorScheme =
    baseColorScheme(theme).withAccent(WinlatorThemeManager.accent, false)

/** Accent swatches of the palette; 0 picks the theme's default accent. */
val WINLATOR_ACCENTS: List<Int> = listOf(
    0xFFD2FF30, 0xFF8FE310, 0xFF82B8FF, 0xFF7FD3F5, 0xFF6FD6C4, 0xFF9DC9A8,
    0xFFF2D06B, 0xFFFFB074, 0xFFFF7A1A, 0xFFFF8A8F, 0xFFF48FB1, 0xFFD0BCFF
).map { it.toInt() }

internal fun accentFor(argb: Int, light: Boolean): Color =
    if (light) androidx.compose.ui.graphics.lerp(Color(argb), Color.Black, 0.45f) else Color(argb)

internal fun accentOutlineColor(outline: Int, accent: Int): Int =
    ColorUtils.blendARGB(outline, accent, 0.25f)

private fun ColorScheme.withAccent(argb: Int, light: Boolean): ColorScheme {
    if (argb == 0) return this
    val a = accentFor(argb, light)
    val onA = if (a.luminance() > 0.45f) Color(0xFF0A0A0C) else Color.White
    val container = androidx.compose.ui.graphics.lerp(a, if (light) Color.White else Color.Black, 0.6f)
    return copy(
        primary = a, onPrimary = onA,
        primaryContainer = container, onPrimaryContainer = if (light) Color(0xFF15161A) else Color(0xFFFFFFFF),
        secondary = androidx.compose.ui.graphics.lerp(secondary, a, 0.35f)
    )
}

private fun baseColorScheme(theme: WinlatorThemeType): ColorScheme = AmoledColors

/**
 * MiSans VF (`misans_vf.ttf`) with GameHub's exact variable-font weight axes (`z930.b`):
 * Normal 330, SemiBold 520, Bold 630.
 */
private val GameHubFontFamily = FontFamily(
    Font(R.font.misans_vf, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(330f))),
    Font(R.font.misans_vf, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(520f))),
    Font(R.font.misans_vf, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(630f)))
)

/** Exact GameHub 7.0.1 type scale (`wr20.a`): sp sizes and line heights. */
private val WinlatorTypography = Typography(
    displayLarge = TextStyle(fontFamily = GameHubFontFamily, fontWeight = FontWeight.Bold, fontSize = 57.sp, lineHeight = 64.sp),
    displayMedium = TextStyle(fontFamily = GameHubFontFamily, fontWeight = FontWeight.Bold, fontSize = 45.sp, lineHeight = 52.sp),
    displaySmall = TextStyle(fontFamily = GameHubFontFamily, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 44.sp),
    headlineLarge = TextStyle(fontFamily = GameHubFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 32.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontFamily = GameHubFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 36.sp),
    headlineSmall = TextStyle(fontFamily = GameHubFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontFamily = GameHubFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = GameHubFontFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    titleSmall = TextStyle(fontFamily = GameHubFontFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = GameHubFontFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = GameHubFontFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = GameHubFontFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = GameHubFontFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = GameHubFontFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = GameHubFontFamily, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 16.sp)
)

/** GameHub 7.0.1 radii: default card 18 dp (`kjv.b`, `n1w.a`), dialogs 24 dp, panels 28 dp. */
private val WinlatorShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp), small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun WinlatorTheme(content: @Composable () -> Unit) {
    val theme = WinlatorThemeManager.currentTheme()
    val colors = winlatorColorScheme(theme)
    ApplySystemBarAppearance(theme)
    ApplyLegacyChrome(colors)
    MaterialTheme(colorScheme = colors, typography = WinlatorTypography, shapes = WinlatorShapes) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground
        ) {
            content()
        }
    }
}

@Composable
fun WinZTheme(content: @Composable () -> Unit) = WinlatorTheme(content)

/**
 * The app's colours and type for something drawn over a screen (a banner, a toast): no background
 * of its own. [WinlatorTheme] fills its whole area with the screen colour, which put an opaque
 * rectangle behind a see-through card.
 */
@Composable
fun WinZOverlayTheme(content: @Composable () -> Unit) {
    val colors = winlatorColorScheme(WinlatorThemeManager.currentTheme())
    MaterialTheme(colorScheme = colors, typography = WinlatorTypography, shapes = WinlatorShapes) {
        CompositionLocalProvider(LocalContentColor provides colors.onSurface) { content() }
    }
}

@Composable
private fun ApplySystemBarAppearance(theme: WinlatorThemeType) {
    val activity = LocalContext.current.findActivity() ?: return
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window ?: activity.window
    DisposableEffect(window, theme) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
        onDispose { }
    }
}

@Composable
private fun ApplyLegacyChrome(colors: ColorScheme) {
    val activity = LocalContext.current.findActivity()
    DisposableEffect(activity, colors) {
        activity?.let { host ->
            val background = colors.background.toArgb()
            val surface = colors.surface.toArgb()
            val onSurface = colors.onSurface.toArgb()

            host.window.decorView.setBackgroundColor(background)
            host.findViewById<DrawerLayout>(R.id.DrawerLayout)?.let { drawerLayout ->
                drawerLayout.setBackgroundColor(background)
                if (drawerLayout.childCount > 0) {
                    drawerLayout.getChildAt(0)?.setBackgroundColor(background)
                }
            }
            host.findViewById<View>(R.id.FLFragmentContainer)?.setBackgroundColor(background)

            val toolbar = host.findViewById<Toolbar>(R.id.Toolbar)
            val glassHeader = host is MainActivity && host.isLibraryGlassHeader
            if (glassHeader) {
                toolbar?.setBackgroundResource(R.drawable.ui_glass_header)
                toolbar?.setTitleTextColor(android.graphics.Color.WHITE)
                toolbar?.navigationIcon = toolbar?.navigationIcon?.mutate()?.apply { setTint(android.graphics.Color.WHITE) }
                toolbar?.menu?.let { menu ->
                    for (i in 0 until menu.size()) {
                        menu.getItem(i).icon?.mutate()?.setTint(android.graphics.Color.WHITE)
                    }
                }
            } else {
                toolbar?.setBackgroundColor(surface)
                toolbar?.setTitleTextColor(onSurface)
                toolbar?.navigationIcon = toolbar?.navigationIcon?.mutate()?.apply { setTint(onSurface) }
                toolbar?.menu?.let { menu ->
                    for (i in 0 until menu.size()) {
                        menu.getItem(i).icon?.mutate()?.setTint(onSurface)
                    }
                }
            }

            val selectedStates = arrayOf(
                intArrayOf(AndroidR.attr.state_checked),
                intArrayOf()
            )
            val navColors = intArrayOf(colors.primary.toArgb(), colors.onSurfaceVariant.toArgb())
            val tint = ColorStateList(selectedStates, navColors)

            host.findViewById<NavigationView>(R.id.NavigationView)?.let { drawer ->
                drawer.setBackgroundColor(surface)
                drawer.itemIconTintList = tint
                drawer.itemTextColor = ColorStateList.valueOf(onSurface)
            }
        }
        onDispose { }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Theme colours for the View-based parts (toolbar menus) that Compose doesn't draw. */
object ThemeColors {
    /** Icons and text on the top bar: dark in the white theme, light in the dark ones. */
    @JvmStatic
    fun onSurface(context: Context): Int =
        winlatorColorScheme(WinlatorThemeManager.currentTheme(context)).onSurface.toArgb()
}
