package com.arisu.gallery.core.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import com.arisu.gallery.data.model.AppSettings

@Immutable
data class GlassConfig(
    val isDark: Boolean = true,
    val surfaceStyle: String = "glass",
    val gradientEnabled: Boolean = true,
    val glassIntensity: Float = 0.65f,
    val blurIntensityDp: Int = 18,
    val navStyle: String = "floating_glass",
    val gridStyle: String = "rounded",
    val albumStyle: String = "cards",
    val iconStyle: String = "outlined",
    val backgroundStyle: BackgroundStyleOption = BackgroundStyleOption.PURE_BLACK,
    val accentColor: Color = BrandPurplePrimary
)

val LocalAnimationsEnabled = staticCompositionLocalOf { true }
val LocalHapticsEnabled = staticCompositionLocalOf { true }
val LocalIsDarkTheme = staticCompositionLocalOf { true }
val LocalThumbnailRadiusDp = staticCompositionLocalOf { 12 }
val LocalGridSpacingCompact = staticCompositionLocalOf { true }
val LocalGlassConfig = staticCompositionLocalOf { GlassConfig() }

fun galleryDarkColorScheme(
    accentPrimary: Color,
    accentSecondary: Color,
    accentContainer: Color,
    bgStyle: BackgroundStyleOption,
    nonAmoled: Boolean = false
): ColorScheme {
    val bg = if (nonAmoled && bgStyle == BackgroundStyleOption.PURE_BLACK) Color(0xFF0C0D12) else bgStyle.darkBg
    val surface = if (bg == AmoledBlack) DarkSurface else bg.copy(alpha = 1f).blendWith(Color.White, 0.06f)
    val elevated = if (bg == AmoledBlack) DarkSurfaceElevated else bg.blendWith(Color.White, 0.11f)
    val highest = if (bg == AmoledBlack) DarkSurfaceContainerHigh else bg.blendWith(Color.White, 0.15f)
    return darkColorScheme(
        primary = accentPrimary,
        onPrimary = Color(0xFF0D0B18),
        primaryContainer = accentContainer,
        onPrimaryContainer = accentPrimary.blendWith(Color.White, 0.45f),
        secondary = accentSecondary,
        onSecondary = Color(0xFF07131A),
        secondaryContainer = elevated,
        onSecondaryContainer = DarkTextPrimary,
        tertiary = FavouriteRose,
        onTertiary = Color.White,
        background = bg,
        onBackground = DarkTextPrimary,
        surface = surface,
        onSurface = DarkTextPrimary,
        surfaceVariant = elevated,
        onSurfaceVariant = DarkTextSecondary,
        surfaceContainerLowest = bg,
        surfaceContainerLow = bg.blendWith(Color.White, 0.03f),
        surfaceContainer = surface,
        surfaceContainerHigh = elevated,
        surfaceContainerHighest = highest,
        outline = DarkOutline,
        outlineVariant = DarkOutlineVariant,
        error = DestructiveRed,
        onError = Color(0xFF2B0710),
        errorContainer = Color(0xFF39151E),
        onErrorContainer = DestructiveRed
    )
}

fun galleryLightColorScheme(
    accentPrimary: Color,
    accentContainer: Color
): ColorScheme = lightColorScheme(
    primary = accentPrimary,
    onPrimary = Color.White,
    primaryContainer = accentContainer,
    onPrimaryContainer = accentPrimary,
    secondary = accentPrimary.copy(alpha = 0.85f),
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
    error = DestructiveRedLight,
    onError = Color.White,
    errorContainer = Color(0xFFFDE8EC),
    onErrorContainer = DestructiveRedLight
)

private fun Color.blendWith(other: Color, ratio: Float): Color {
    val t = ratio.coerceIn(0f, 1f)
    return Color(
        red = red + (other.red - red) * t,
        green = green + (other.green - green) * t,
        blue = blue + (other.blue - blue) * t,
        alpha = 1f
    )
}

@Composable
fun GalleryTheme(
    settings: AppSettings = AppSettings(),
    forceDarkSystemBars: Boolean = false,
    content: @Composable () -> Unit
) {
    val themeMode = ThemeModeOption.fromKey(settings.themeMode)
    val accentOption = AccentColorOption.fromKey(settings.accentColor)
    val bgStyle = BackgroundStyleOption.fromKey(settings.backgroundStyle)
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeModeOption.AMOLED_DARK, ThemeModeOption.DARK -> true
        ThemeModeOption.LIGHT -> false
        ThemeModeOption.SYSTEM -> systemDark
    }

    val customColor = parseHexColorOrDefault(settings.customAccentHex, BrandPurplePrimary)
    val darkPrimary = if (accentOption == AccentColorOption.CUSTOM) customColor else accentOption.darkPrimary
    val darkSecondary = if (accentOption == AccentColorOption.CUSTOM) customColor.blendWith(Color.White, 0.3f) else accentOption.darkSecondary
    val darkContainer = if (accentOption == AccentColorOption.CUSTOM) customColor.blendWith(Color.Black, 0.72f) else accentOption.darkContainer
    val lightPrimary = if (accentOption == AccentColorOption.CUSTOM) customColor.blendWith(Color.Black, 0.22f) else accentOption.lightPrimary
    val lightContainer = if (accentOption == AccentColorOption.CUSTOM) customColor.blendWith(Color.White, 0.82f) else accentOption.lightContainer

    val colorScheme = if (useDark) {
        galleryDarkColorScheme(
            accentPrimary = darkPrimary,
            accentSecondary = darkSecondary,
            accentContainer = darkContainer,
            bgStyle = bgStyle,
            nonAmoled = themeMode == ThemeModeOption.DARK
        )
    } else {
        galleryLightColorScheme(
            accentPrimary = lightPrimary,
            accentContainer = lightContainer
        )
    }

    val typography = buildGalleryTypography(
        fontFamilyKey = settings.fontFamilyKey,
        fontWeightKey = settings.fontWeightKey,
        textScale = settings.textScale
    )

    val glassConfig = GlassConfig(
        isDark = useDark,
        surfaceStyle = settings.surfaceStyle,
        gradientEnabled = settings.gradientEnabled,
        glassIntensity = settings.glassIntensity,
        blurIntensityDp = settings.blurIntensityDp,
        navStyle = settings.navStyle,
        gridStyle = settings.gridStyle,
        albumStyle = settings.albumStyle,
        iconStyle = settings.iconStyle,
        backgroundStyle = bgStyle,
        accentColor = if (useDark) darkPrimary else lightPrimary
    )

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

    val baseDensity = LocalDensity.current
    val scaledDensity = Density(
        density = baseDensity.density * settings.uiScale.coerceIn(0.90f, 1.15f),
        fontScale = baseDensity.fontScale
    )

    CompositionLocalProvider(
        LocalDensity provides scaledDensity,
        LocalAnimationsEnabled provides settings.animationsEnabled,
        LocalHapticsEnabled provides settings.hapticsEnabled,
        LocalIsDarkTheme provides useDark,
        LocalThumbnailRadiusDp provides settings.thumbnailCornerRadiusDp,
        LocalGridSpacingCompact provides (settings.gridSpacingMode == "compact"),
        LocalGlassConfig provides glassConfig
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = GalleryShapes,
            content = content
        )
    }
}
