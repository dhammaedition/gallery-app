package com.iarisu.gallery.core.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val LocalAnimationsEnabled = staticCompositionLocalOf { true }
val LocalHapticsEnabled = staticCompositionLocalOf { true }
val LocalIsDarkTheme = staticCompositionLocalOf { true }

fun galleryDarkColorScheme(accent: AccentColorOption): ColorScheme = darkColorScheme(
    primary = accent.darkPrimary,
    onPrimary = if (accent == AccentColorOption.SILVER) AmoledBlack else Color(0xFF140E24),
    primaryContainer = accent.darkContainer,
    onPrimaryContainer = accent.darkPrimary,
    secondary = accent.darkPrimary.copy(alpha = 0.85f),
    onSecondary = AmoledBlack,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = FavouriteRose,
    onTertiary = Color.White,
    background = AmoledBlack,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = AmoledBlack,
    surfaceContainerLow = Color(0xFF0E0E10),
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceVariant,
    surfaceContainerHighest = DarkSurfaceContainerHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DestructiveRedDark,
    onError = Color(0xFF2B0606),
    errorContainer = Color(0xFF3E1212),
    onErrorContainer = DestructiveRedDark
)

fun galleryLightColorScheme(accent: AccentColorOption): ColorScheme = lightColorScheme(
    primary = accent.lightPrimary,
    onPrimary = Color.White,
    primaryContainer = accent.lightContainer,
    onPrimaryContainer = accent.lightPrimary,
    secondary = accent.lightPrimary.copy(alpha = 0.82f),
    onSecondary = Color.White,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = LightTextPrimary,
    tertiary = FavouriteRose,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightBackground,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceVariant,
    surfaceContainerHighest = LightSurfaceContainerHigh,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = DestructiveRed,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = DestructiveRed
)

@Composable
fun GalleryTheme(
    themeMode: ThemeModeOption = ThemeModeOption.AMOLED_DARK,
    accentOption: AccentColorOption = AccentColorOption.PURPLE,
    animationsEnabled: Boolean = true,
    hapticsEnabled: Boolean = true,
    forceDarkSystemBars: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeModeOption.AMOLED_DARK -> true
        ThemeModeOption.LIGHT -> false
        ThemeModeOption.SYSTEM -> systemDark
    }

    val colorScheme = if (useDark) {
        galleryDarkColorScheme(accentOption)
    } else {
        galleryLightColorScheme(accentOption)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            val lightIcons = if (forceDarkSystemBars) false else !useDark
            insetsController.isAppearanceLightStatusBars = lightIcons
            insetsController.isAppearanceLightNavigationBars = lightIcons
        }
    }

    CompositionLocalProvider(
        LocalAnimationsEnabled provides animationsEnabled,
        LocalHapticsEnabled provides hapticsEnabled,
        LocalIsDarkTheme provides useDark
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GalleryTypography,
            shapes = GalleryShapes,
            content = content
        )
    }
}
