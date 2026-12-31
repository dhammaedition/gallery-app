package com.arisu.gallery.core.theme

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Reusable Liquid Glass styling helpers tuned for AMOLED contrast, readability,
 * and smooth scrolling on mid-range & flagship Android devices.
 */
object LiquidGlass {

    @Composable
    fun ambientBackdropBrush(): Brush {
        val cfg = LocalGlassConfig.current
        val base = MaterialTheme.colorScheme.background
        if (!cfg.gradientEnabled) {
            return Brush.verticalGradient(listOf(base, base))
        }
        return if (cfg.isDark) {
            val topGlow = cfg.backgroundStyle.glowTop.copy(alpha = (0.34f * cfg.glassIntensity).coerceIn(0.08f, 0.42f))
            val accentWash = cfg.accentColor.copy(alpha = (0.12f * cfg.glassIntensity).coerceIn(0.03f, 0.18f))
            val bottomGlow = cfg.backgroundStyle.glowBottom.copy(alpha = (0.20f * cfg.glassIntensity).coerceIn(0.05f, 0.28f))
            Brush.linearGradient(
                colors = listOf(topGlow, accentWash, base, bottomGlow),
                start = Offset(0f, 0f),
                end = Offset(1080f, 2400f)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    cfg.accentColor.copy(alpha = 0.08f * cfg.glassIntensity),
                    base,
                    Color(0xFFE7EFFA).copy(alpha = 0.65f * cfg.glassIntensity)
                ),
                start = Offset(0f, 0f),
                end = Offset(1080f, 2400f)
            )
        }
    }

    @Composable
    fun surfaceColor(elevated: Boolean = false): Color {
        val cfg = LocalGlassConfig.current
        return when (cfg.surfaceStyle) {
            "minimal" -> if (elevated) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent
            "elevated" -> if (elevated) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface
            else -> {
                val baseAlpha = if (cfg.isDark) {
                    (if (elevated) 0.78f else 0.66f) * (0.65f + 0.35f * cfg.glassIntensity)
                } else {
                    (if (elevated) 0.88f else 0.78f) * (0.72f + 0.28f * cfg.glassIntensity)
                }
                val baseColor = if (elevated) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface
                baseColor.copy(alpha = baseAlpha.coerceIn(0.40f, 0.94f))
            }
        }
    }

    @Composable
    fun borderStroke(width: Dp = 0.85.dp): BorderStroke {
        val cfg = LocalGlassConfig.current
        val isMinimal = cfg.surfaceStyle == "minimal"
        val topHighlight = if (cfg.isDark) {
            Color.White.copy(alpha = if (isMinimal) 0.06f else (0.19f * cfg.glassIntensity).coerceIn(0.06f, 0.26f))
        } else {
            Color.White.copy(alpha = 0.82f)
        }
        val bottomEdge = if (cfg.isDark) {
            cfg.accentColor.copy(alpha = if (isMinimal) 0.04f else (0.14f * cfg.glassIntensity).coerceIn(0.04f, 0.20f))
        } else {
            Color(0xFF10121A).copy(alpha = 0.08f)
        }
        return BorderStroke(
            width = width,
            brush = Brush.verticalGradient(listOf(topHighlight, bottomEdge))
        )
    }

    /** Optional Android 12+ RenderEffect blur for ambient decorative backdrop layers only (never blurs foreground text). */
    fun Modifier.ambientBlurIfSupported(blurDp: Int): Modifier =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurDp > 0) {
            this.blur(blurDp.coerceIn(0, 32).dp)
        } else {
            this
        }

    @Composable
    fun Modifier.glassPanel(
        shape: Shape = RoundedCornerShape(22.dp),
        elevated: Boolean = false
    ): Modifier = this
        .clip(shape)
        .background(surfaceColor(elevated), shape)
        .border(borderStroke(), shape)
}

@Composable
fun GlassBackdropBox(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val cfg = LocalGlassConfig.current
    val base = MaterialTheme.colorScheme.background
    val onBg = MaterialTheme.colorScheme.onBackground
    CompositionLocalProvider(LocalContentColor provides onBg) {
        Box(
            modifier = modifier
                .background(base)
        ) {
            if (cfg.gradientEnabled) {
                with(LiquidGlass) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .ambientBlurIfSupported(cfg.blurIntensityDp)
                            .background(ambientBackdropBrush())
                    )
                }
            }
            content()
        }
    }
}
