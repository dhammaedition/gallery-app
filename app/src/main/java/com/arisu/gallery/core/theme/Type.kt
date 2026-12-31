package com.arisu.gallery.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun resolveLocalFontFamily(key: String): FontFamily = when (key) {
    "sans" -> FontFamily.SansSerif
    "serif" -> FontFamily.Serif
    "mono" -> FontFamily.Monospace
    else -> FontFamily.Default
}

fun resolveWeightBoost(key: String): Int = when (key) {
    "medium" -> 100
    "bold" -> 200
    else -> 0
}

private fun boosted(base: FontWeight, boost: Int): FontWeight {
    val w = (base.weight + boost).coerceIn(300, 900)
    return FontWeight(w)
}

fun buildGalleryTypography(
    fontFamilyKey: String = "system",
    fontWeightKey: String = "normal",
    textScale: Float = 1.0f
): Typography {
    val family = resolveLocalFontFamily(fontFamilyKey)
    val boost = resolveWeightBoost(fontWeightKey)
    val s = textScale.coerceIn(0.85f, 1.30f)

    return Typography(
        displaySmall = TextStyle(
            fontFamily = family,
            fontWeight = boosted(FontWeight.SemiBold, boost),
            fontSize = (31f * s).sp,
            lineHeight = (37f * s).sp,
            letterSpacing = (-0.6).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = family,
            fontWeight = boosted(FontWeight.Bold, boost),
            fontSize = (27f * s).sp,
            lineHeight = (33f * s).sp,
            letterSpacing = (-0.5).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = family,
            fontWeight = boosted(FontWeight.SemiBold, boost),
            fontSize = (22f * s).sp,
            lineHeight = (28f * s).sp,
            letterSpacing = (-0.3).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = family,
            fontWeight = boosted(FontWeight.SemiBold, boost),
            fontSize = (19f * s).sp,
            lineHeight = (24f * s).sp,
            letterSpacing = (-0.2).sp
        ),
        titleLarge = TextStyle(
            fontFamily = family,
            fontWeight = boosted(FontWeight.SemiBold, boost),
            fontSize = (18f * s).sp,
            lineHeight = (24f * s).sp
        ),
        titleMedium = TextStyle(
            fontFamily = family,
            fontWeight = boosted(FontWeight.Medium, boost),
            fontSize = (15f * s).sp,
            lineHeight = (21f * s).sp
        ),
        titleSmall = TextStyle(
            fontFamily = family,
            fontWeight = boosted(FontWeight.Medium, boost),
            fontSize = (13f * s).sp,
            lineHeight = (18f * s).sp,
            letterSpacing = 0.08.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = family,
            fontWeight = boosted(FontWeight.Normal, boost),
            fontSize = (15f * s).sp,
            lineHeight = (22f * s).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = family,
            fontWeight = boosted(FontWeight.Normal, boost),
            fontSize = (14f * s).sp,
            lineHeight = (20f * s).sp
        ),
        bodySmall = TextStyle(
            fontFamily = family,
            fontWeight = boosted(FontWeight.Normal, boost),
            fontSize = (12f * s).sp,
            lineHeight = (16f * s).sp
        ),
        labelLarge = TextStyle(
            fontFamily = family,
            fontWeight = boosted(FontWeight.SemiBold, boost),
            fontSize = (13f * s).sp,
            lineHeight = (18f * s).sp
        ),
        labelMedium = TextStyle(
            fontFamily = family,
            fontWeight = boosted(FontWeight.Medium, boost),
            fontSize = (12f * s).sp,
            lineHeight = (16f * s).sp,
            letterSpacing = 0.15.sp
        ),
        labelSmall = TextStyle(
            fontFamily = family,
            fontWeight = boosted(FontWeight.Medium, boost),
            fontSize = (10.5f * s).sp,
            lineHeight = (14f * s).sp,
            letterSpacing = 0.35.sp
        )
    )
}

val GalleryTypography = buildGalleryTypography()

val GalleryShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)
