package com.arisu.gallery.core.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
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
    val readablePrimary = ensureReadableAccentOn(accentPrimary, surface, minRatio = 4.5f)
    val readableSecondary = ensureReadableAccentOn(accentSecondary, surface, minRatio = 4.5f)
    val readableOnPrimary = readableContentColorFor(readablePrimary, darkInk = Color(0xFF0D0B18), lightInk = Color.White)
    val readableOnSecondary = readableContentColorFor(readableSecondary, darkInk = Color(0xFF07131A), lightInk = Color.White)
    val readableOnContainer = ensureReadableAccentOn(
        accentPrimary.blendWith(Color.White, 0.48f),
        accentContainer,
        minRatio = 4.5f
    )
    return darkColorScheme(
        primary = readablePrimary,
        onPrimary = readableOnPrimary,
        primaryContainer = accentContainer,
        onPrimaryContainer = readableOnContainer,
        secondary = readableSecondary,
        onSecondary = readableOnSecondary,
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
        onError = readableContentColorFor(DestructiveRed, darkInk = Color(0xFF2B0710), lightInk = Color.White),
        errorContainer = Color(0xFF39151E),
        onErrorContainer = ensureReadableAccentOn(DestructiveRed, Color(0xFF39151E), minRatio = 4.5f)
    )
}

fun galleryLightColorScheme(
    accentPrimary: Color,
    accentContainer: Color
): ColorScheme {
    val readablePrimary = ensureReadableAccentOn(accentPrimary, LightSurface, minRatio = 4.5f)
    val readableOnPrimary = readableContentColorFor(readablePrimary, darkInk = LightTextPrimary, lightInk = Color.White)
    val readableOnContainer = ensureReadableAccentOn(readablePrimary, accentContainer, minRatio = 4.5f)
    return lightColorScheme(
        primary = readablePrimary,
        onPrimary = readableOnPrimary,
        primaryContainer = accentContainer,
        onPrimaryContainer = readableOnContainer,
        secondary = readablePrimary.copy(alpha = 0.88f),
        onSecondary = readableOnPrimary,
        secondaryContainer = LightSurfaceVariant,
        onSecondaryContainer = LightTextPrimary,
        tertiary = FavouriteRose,
        onTertiary = readableContentColorFor(FavouriteRose, darkInk = LightTextPrimary, lightInk = Color.White),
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
        onErrorContainer = ensureReadableAccentOn(DestructiveRedLight, Color(0xFFFDE8EC), minRatio = 4.5f)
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
        accentColor = colorScheme.primary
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
            shapes = GalleryShapes
        ) {
            CompositionLocalProvider(
                LocalContentColor provides colorScheme.onBackground,
                content = content
            )
        }
    }
}
