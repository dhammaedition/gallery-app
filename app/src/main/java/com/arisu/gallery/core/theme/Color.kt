package com.arisu.gallery.core.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min

// Liquid Glass & AMOLED Palette Tokens
val AmoledBlack = Color(0xFF000000)
val DarkBackgroundSecondary = Color(0xFF08090F)
val DarkSurface = Color(0xFF12131B)
val DarkSurfaceElevated = Color(0xFF1A1C27)
val DarkSurfaceContainerHigh = Color(0xFF222534)
val DarkTextPrimary = Color(0xFFF6F7FB)
val DarkTextSecondary = Color(0xFFA0A4B8)
val DarkOutline = Color(0xFF313548)
val DarkOutlineVariant = Color(0xFF232635)

// Brand Iris / Violet Accent (default)
val BrandPurplePrimary = Color(0xFF8B7CFF)
val BrandPurpleSecondary = Color(0xFFB39DFF)
val BrandPurpleLight = Color(0xFFDCD3FF)
val BrandPurpleContainer = Color(0xFF221D42)
val BrandCyanHighlight = Color(0xFF67E8F9)
val BrandWarmCoral = Color(0xFFFB7185)

// Refined Light Mode Tokens
val LightBackground = Color(0xFFF4F5FA)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEBEDF5)
val LightSurfaceContainerHigh = Color(0xFFE2E5F0)
val LightTextPrimary = Color(0xFF10121A)
val LightTextSecondary = Color(0xFF5A5F75)
val LightOutline = Color(0xFFC5CAD9)
val LightOutlineVariant = Color(0xFFDDE1EC)

// Semantic
val FavouriteRose = Color(0xFFFF5C8A)
val DestructiveRed = Color(0xFFFF6B7A)
val DestructiveRedLight = Color(0xFFD92D47)
val SuccessMint = Color(0xFF34D399)

enum class ThemeModeOption(val key: String, val label: String) {
    AMOLED_DARK("amoled_dark", "AMOLED"),
    DARK("dark", "Dark"),
    LIGHT("light", "Light"),
    SYSTEM("system", "System");

    companion object {
        fun fromKey(key: String): ThemeModeOption =
            entries.firstOrNull { it.key == key } ?: AMOLED_DARK
    }
}

enum class BackgroundStyleOption(
    val key: String,
    val label: String,
    val darkBg: Color,
    val glowTop: Color,
    val glowBottom: Color
) {
    PURE_BLACK("pure_black", "Pure Black", Color(0xFF000000), Color(0xFF201A45), Color(0xFF0A1D2A)),
    OBSIDIAN("obsidian", "Obsidian", Color(0xFF090B11), Color(0xFF1F2347), Color(0xFF0F2433)),
    MIDNIGHT("midnight", "Midnight", Color(0xFF060B18), Color(0xFF16325C), Color(0xFF1D1B4B)),
    PLUM("plum", "Plum Dusk", Color(0xFF0D0712), Color(0xFF3B1A4D), Color(0xFF1F1638)),
    SLATE("slate", "Cool Slate", Color(0xFF0C1014), Color(0xFF1E323D), Color(0xFF1F2436));

    companion object {
        fun fromKey(key: String): BackgroundStyleOption =
            entries.firstOrNull { it.key == key } ?: PURE_BLACK
    }
}

enum class AccentColorOption(
    val key: String,
    val label: String,
    val darkPrimary: Color,
    val darkSecondary: Color,
    val darkContainer: Color,
    val lightPrimary: Color,
    val lightContainer: Color
) {
    PURPLE("purple", "Iris", Color(0xFF8B7CFF), Color(0xFF67E8F9), Color(0xFF221D42), Color(0xFF5B4BDB), Color(0xFFECE9FF)),
    BLUE("blue", "Ocean", Color(0xFF5AA9FF), Color(0xFF7DD3FC), Color(0xFF132945), Color(0xFF1D6CE0), Color(0xFFE3F0FF)),
    EMERALD("emerald", "Mint", Color(0xFF34D399), Color(0xFF5EEAD4), Color(0xFF103329), Color(0xFF0E8F63), Color(0xFFDEF7EE)),
    AMBER("amber", "Solar", Color(0xFFFBBF24), Color(0xFFFDBA74), Color(0xFF38270D), Color(0xFFC27803), Color(0xFFFEF1D6)),
    ROSE("rose", "Coral", Color(0xFFFB7185), Color(0xFFFDA4AF), Color(0xFF3D1721), Color(0xFFD63254), Color(0xFFFFE5EB)),
    SILVER("silver", "Pearl", Color(0xFFE4E7F0), Color(0xFFB4B9CC), Color(0xFF272A36), Color(0xFF3E4459), Color(0xFFEAECEF)),
    CUSTOM("custom", "Custom", Color(0xFF8B7CFF), Color(0xFFB39DFF), Color(0xFF221D42), Color(0xFF5B4BDB), Color(0xFFECE9FF));

    companion object {
        fun fromKey(key: String): AccentColorOption = when (key.lowercase()) {
            "iris", "purple" -> PURPLE
            "ocean", "blue" -> BLUE
            "mint", "emerald" -> EMERALD
            "solar", "amber" -> AMBER
            "coral", "rose" -> ROSE
            "pearl", "silver" -> SILVER
            "custom" -> CUSTOM
            else -> PURPLE
        }
    }
}

fun parseHexColorOrDefault(hex: String, fallback: Color = BrandPurplePrimary): Color {
    return runCatching {
        val cleaned = hex.trim().removePrefix("#")
        val value = when (cleaned.length) {
            6 -> cleaned.toLong(16) or 0xFF000000L
            8 -> cleaned.toLong(16)
            else -> return fallback
        }
        Color(value)
    }.getOrDefault(fallback)
}

fun Color.blendWith(other: Color, ratio: Float): Color {
    val t = ratio.coerceIn(0f, 1f)
    return Color(
        red = red + (other.red - red) * t,
        green = green + (other.green - green) * t,
        blue = blue + (other.blue - blue) * t,
        alpha = 1f
    )
}

/** WCAG 2.1 contrast ratio between two opaque colours (1.0 .. 21.0). */
fun contrastRatio(foreground: Color, background: Color): Float {
    val l1 = foreground.luminance()
    val l2 = background.luminance()
    return (max(l1, l2) + 0.05f) / (min(l1, l2) + 0.05f)
}

/** Picks the higher-contrast foreground colour (dark ink or white) for any background swatch/button. */
fun readableContentColorFor(
    background: Color,
    darkInk: Color = Color(0xFF10121A),
    lightInk: Color = Color(0xFFFFFFFF)
): Color = if (contrastRatio(darkInk, background) >= contrastRatio(lightInk, background)) darkInk else lightInk

/**
 * Ensures an accent colour used for text/icons stays readable against [surface] by gently
 * lightening it on dark surfaces or darkening it on light surfaces until [minRatio] is met.
 */
fun ensureReadableAccentOn(
    accent: Color,
    surface: Color,
    minRatio: Float = 4.5f
): Color {
    if (contrastRatio(accent, surface) >= minRatio) return accent
    val target = if (surface.luminance() < 0.5f) Color.White else Color(0xFF10121A)
    var candidate = accent
    for (step in 1..10) {
        candidate = accent.blendWith(target, step * 0.1f)
        if (contrastRatio(candidate, surface) >= minRatio) return candidate
    }
    return target
}
