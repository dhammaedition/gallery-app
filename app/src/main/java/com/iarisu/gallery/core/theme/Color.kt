package com.iarisu.gallery.core.theme

import androidx.compose.ui.graphics.Color

// Pure AMOLED palette
val AmoledBlack = Color(0xFF000000)
val DarkSurface = Color(0xFF171717)
val DarkSurfaceVariant = Color(0xFF212124)
val DarkSurfaceContainerHigh = Color(0xFF2A2A2E)
val DarkOutline = Color(0xFF333338)
val DarkOutlineVariant = Color(0xFF232327)
val DarkTextPrimary = Color(0xFFFFFFFF)
val DarkTextSecondary = Color(0xFFA1A1AA)
val DarkTextTertiary = Color(0xFF71717A)

// Light palette
val LightBackground = Color(0xFFF6F6F9)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFECECF1)
val LightSurfaceContainerHigh = Color(0xFFE3E3EA)
val LightOutline = Color(0xFFD0D0DA)
val LightOutlineVariant = Color(0xFFE5E5EC)
val LightTextPrimary = Color(0xFF0D0D10)
val LightTextSecondary = Color(0xFF52525B)

// Semantic colors
val DestructiveRed = Color(0xFFEF4444)
val DestructiveRedDark = Color(0xFFF87171)
val SuccessGreen = Color(0xFF22C55E)
val WarningAmber = Color(0xFFF59E0B)
val FavouriteRose = Color(0xFFF43F5E)

enum class AccentColorOption(
    val key: String,
    val label: String,
    val darkPrimary: Color,
    val darkContainer: Color,
    val lightPrimary: Color,
    val lightContainer: Color
) {
    PURPLE(
        key = "purple",
        label = "Lavender",
        darkPrimary = Color(0xFFA78BFA),
        darkContainer = Color(0xFF2E2252),
        lightPrimary = Color(0xFF6D28D9),
        lightContainer = Color(0xFFEDE9FE)
    ),
    BLUE(
        key = "blue",
        label = "Ocean",
        darkPrimary = Color(0xFF60A5FA),
        darkContainer = Color(0xFF172D4D),
        lightPrimary = Color(0xFF1D4ED8),
        lightContainer = Color(0xFFDBEAFE)
    ),
    EMERALD(
        key = "emerald",
        label = "Emerald",
        darkPrimary = Color(0xFF34D399),
        darkContainer = Color(0xFF11352B),
        lightPrimary = Color(0xFF047857),
        lightContainer = Color(0xFFD1FAE5)
    ),
    AMBER(
        key = "amber",
        label = "Amber",
        darkPrimary = Color(0xFFFBBF24),
        darkContainer = Color(0xFF3D2E0E),
        lightPrimary = Color(0xFFB45309),
        lightContainer = Color(0xFFFEF3C7)
    ),
    ROSE(
        key = "rose",
        label = "Coral",
        darkPrimary = Color(0xFFFB7185),
        darkContainer = Color(0xFF3F1620),
        lightPrimary = Color(0xFFBE123C),
        lightContainer = Color(0xFFFFE4E6)
    ),
    SILVER(
        key = "silver",
        label = "Monochrome",
        darkPrimary = Color(0xFFE4E4E7),
        darkContainer = Color(0xFF2B2B30),
        lightPrimary = Color(0xFF18181B),
        lightContainer = Color(0xFFE4E4E7)
    );

    companion object {
        fun fromKey(key: String): AccentColorOption =
            entries.firstOrNull { it.key == key } ?: PURPLE
    }
}

enum class ThemeModeOption(val key: String, val label: String) {
    AMOLED_DARK("amoled_dark", "AMOLED Dark"),
    LIGHT("light", "Light"),
    SYSTEM("system", "System Default");

    companion object {
        fun fromKey(key: String): ThemeModeOption =
            entries.firstOrNull { it.key == key } ?: AMOLED_DARK
    }
}
