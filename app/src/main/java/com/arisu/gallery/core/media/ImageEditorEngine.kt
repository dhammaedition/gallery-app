package com.arisu.gallery.core.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.arisu.gallery.data.model.FilterPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class DrawStrokeData(
    val points: List<Pair<Float, Float>>, // normalized 0f..1f in image coords
    val colorArgb: Int,
    val strokeWidthNorm: Float
)

data class TextOverlayData(
    val text: String,
    val xNorm: Float,
    val yNorm: Float,
    val colorArgb: Int,
    val sizeNorm: Float
)

data class CropRectNorm(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f
) {
    val isFull: Boolean
        get() = left <= 0.001f && top <= 0.001f && right >= 0.999f && bottom >= 0.999f
}

data class ImageAdjustments(
    val rotationDegrees: Int = 0,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val brightness: Float = 0f,     // -1f..1f
    val contrast: Float = 0f,       // -1f..1f
    val saturation: Float = 0f,     // -1f..1f
    val exposure: Float = 0f,       // -1f..1f
    val highlights: Float = 0f,     // -1f..1f
    val shadows: Float = 0f,        // -1f..1f
    val temperature: Float = 0f,    // -1f..1f (cool..warm)
    val tint: Float = 0f,           // -1f..1f (green..magenta)
    val hueDegrees: Float = 0f,     // -180f..180f
    val grayscale: Boolean = false,
    val sharpness: Float = 0f,      // 0f..1f
    val blur: Float = 0f,           // 0f..1f
    val vignette: Float = 0f,       // 0f..1f
    val watermarkText: String = "",
    val filter: FilterPreset = FilterPreset.NONE,
    val crop: CropRectNorm = CropRectNorm()
)

data class EditorSnapshot(
    val adjustments: ImageAdjustments,
    val selectedCropLabel: String,
    val strokes: List<DrawStrokeData>,
    val textOverlays: List<TextOverlayData>
)

object ImageEditorEngine {

    suspend fun loadOrientedBitmap(
        context: Context,
        uri: Uri,
        maxDimension: Int = 2048
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / sample > maxDimension) {
                sample *= 2
            }

            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return@runCatching null

            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.postRotate(90f)
                    matrix.postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.postRotate(270f)
                    matrix.postScale(-1f, 1f)
                }
            }

            if (matrix.isIdentity) raw else {
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
                    if (it !== raw) raw.recycle()
                }
            }
        }.getOrNull()
    }

    fun buildColorMatrix(adjustments: ImageAdjustments): ColorMatrix {
        val result = ColorMatrix()

        // Preset filter matrix
        result.postConcat(filterColorMatrix(adjustments.filter))

        // Exposure (multiplicative gain)
        if (adjustments.exposure != 0f) {
            val gain = (1f + adjustments.exposure * 0.65f).coerceIn(0.35f, 1.85f)
            result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        gain, 0f, 0f, 0f, 0f,
                        0f, gain, 0f, 0f, 0f,
                        0f, 0f, gain, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }

        // Highlights & Shadows tonal curve approximation
        if (adjustments.highlights != 0f || adjustments.shadows != 0f) {
            val hiScale = (1f + adjustments.highlights * 0.22f).coerceIn(0.7f, 1.3f)
            val shOffset = adjustments.shadows * 38f
            result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        hiScale, 0f, 0f, 0f, shOffset,
                        0f, hiScale, 0f, 0f, shOffset,
                        0f, 0f, hiScale, 0f, shOffset,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }

        // Temperature (blue <-> amber) & Tint (green <-> magenta)
        if (adjustments.temperature != 0f || adjustments.tint != 0f) {
            val rShift = adjustments.temperature * 26f + adjustments.tint * 12f
            val gShift = -adjustments.tint * 20f
            val bShift = -adjustments.temperature * 26f + adjustments.tint * 12f
            result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1f, 0f, 0f, 0f, rShift,
                        0f, 1f, 0f, 0f, gShift,
                        0f, 0f, 1f, 0f, bShift,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }

        // Hue rotation
        if (adjustments.hueDegrees != 0f) {
            val rad = Math.toRadians(adjustments.hueDegrees.toDouble())
            val cosV = cos(rad).toFloat()
            val sinV = sin(rad).toFloat()
            val lumR = 0.213f
            val lumG = 0.715f
            val lumB = 0.072f
            result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        lumR + cosV * (1 - lumR) + sinV * (-lumR),
                        lumG + cosV * (-lumG) + sinV * (-lumG),
                        lumB + cosV * (-lumB) + sinV * (1 - lumB), 0f, 0f,
                        lumR + cosV * (-lumR) + sinV * 0.143f,
                        lumG + cosV * (1 - lumG) + sinV * 0.140f,
                        lumB + cosV * (-lumB) + sinV * (-0.283f), 0f, 0f,
                        lumR + cosV * (-lumR) + sinV * (-(1 - lumR)),
                        lumG + cosV * (-lumG) + sinV * lumG,
                        lumB + cosV * (1 - lumB) + sinV * lumB, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }

        // Saturation & Grayscale
        if (adjustments.grayscale) {
            result.postConcat(ColorMatrix().apply { setSaturation(0f) })
        } else if (adjustments.saturation != 0f) {
            result.postConcat(ColorMatrix().apply {
                setSaturation((1f + adjustments.saturation).coerceIn(0f, 2f))
            })
        }

        // Contrast + Brightness combined
        val contrastScale = (1f + adjustments.contrast * 0.85f).coerceIn(0.2f, 2.0f)
        val translate = (-0.5f * contrastScale + 0.5f) * 255f + adjustments.brightness * 90f
        if (adjustments.contrast != 0f || adjustments.brightness != 0f) {
            result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        contrastScale, 0f, 0f, 0f, translate,
                        0f, contrastScale, 0f, 0f, translate,
                        0f, 0f, contrastScale, 0f, translate,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }

        return result
    }

    fun filterColorMatrix(preset: FilterPreset): ColorMatrix = when (preset) {
        FilterPreset.NONE -> ColorMatrix()
        FilterPreset.VIVID -> ColorMatrix().apply {
            setSaturation(1.38f)
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.08f, 0f, 0f, 0f, 6f,
                        0f, 1.06f, 0f, 0f, 4f,
                        0f, 0f, 1.08f, 0f, 6f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        FilterPreset.WARM -> ColorMatrix(
            floatArrayOf(
                1.14f, 0f, 0f, 0f, 12f,
                0f, 1.04f, 0f, 0f, 4f,
                0f, 0f, 0.88f, 0f, -6f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        FilterPreset.COOL -> ColorMatrix(
            floatArrayOf(
                0.90f, 0f, 0f, 0f, -4f,
                0f, 1.02f, 0f, 0f, 2f,
                0f, 0f, 1.16f, 0f, 12f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        FilterPreset.NOIR -> ColorMatrix().apply {
            setSaturation(0f)
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.25f, 0f, 0f, 0f, -24f,
                        0f, 1.25f, 0f, 0f, -24f,
                        0f, 0f, 1.25f, 0f, -24f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        FilterPreset.FADE -> ColorMatrix(
            floatArrayOf(
                0.86f, 0.05f, 0.05f, 0f, 22f,
                0.04f, 0.88f, 0.04f, 0f, 20f,
                0.04f, 0.05f, 0.90f, 0f, 24f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        FilterPreset.DRAMATIC -> ColorMatrix().apply {
            setSaturation(0.75f)
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.32f, 0f, 0f, 0f, -28f,
                        0f, 1.28f, 0f, 0f, -24f,
                        0f, 0f, 1.32f, 0f, -22f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        FilterPreset.SEPIA -> ColorMatrix(
            floatArrayOf(
                0.393f, 0.769f, 0.189f, 0f, 0f,
                0.349f, 0.686f, 0.168f, 0f, 0f,
                0.272f, 0.534f, 0.131f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        FilterPreset.EMERALD -> ColorMatrix(
            floatArrayOf(
                0.92f, 0f, 0f, 0f, -4f,
                0f, 1.12f, 0.04f, 0f, 8f,
                0f, 0.04f, 1.04f, 0f, 6f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }

    suspend fun renderEditedBitmap(
        source: Bitmap,
        adjustments: ImageAdjustments,
        strokes: List<DrawStrokeData>,
        textOverlays: List<TextOverlayData>
    ): Bitmap = withContext(Dispatchers.Default) {
        // 1. Rotate & Flip
        val transformMatrix = Matrix().apply {
            if (adjustments.flipHorizontal || adjustments.flipVertical) {
                postScale(
                    if (adjustments.flipHorizontal) -1f else 1f,
                    if (adjustments.flipVertical) -1f else 1f
                )
            }
            if (adjustments.rotationDegrees % 360 != 0) {
                postRotate((adjustments.rotationDegrees % 360).toFloat())
            }
        }
        val transformed = if (transformMatrix.isIdentity) {
            source.copy(Bitmap.Config.ARGB_8888, true)
        } else {
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, transformMatrix, true)
        }

        // 2. Crop
        val crop = adjustments.crop
        val cropped = if (!crop.isFull) {
            val l = (crop.left.coerceIn(0f, 0.95f) * transformed.width).toInt()
            val t = (crop.top.coerceIn(0f, 0.95f) * transformed.height).toInt()
            val r = (crop.right.coerceIn(crop.left + 0.05f, 1f) * transformed.width).toInt()
            val b = (crop.bottom.coerceIn(crop.top + 0.05f, 1f) * transformed.height).toInt()
            val cw = (r - l).coerceAtLeast(1)
            val ch = (b - t).coerceAtLeast(1)
            Bitmap.createBitmap(transformed, l, t, cw, ch).also {
                if (it !== transformed) transformed.recycle()
            }
        } else {
            transformed
        }

        // 3. Apply color adjustments & filter
        val colored = Bitmap.createBitmap(cropped.width, cropped.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(colored)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(buildColorMatrix(adjustments))
        }
        canvas.drawBitmap(cropped, 0f, 0f, paint)
        if (cropped !== colored) cropped.recycle()

        // 4. Optional soft blur (fast downsample-upsample pass, works on all API 26–37)
        val blurred = if (adjustments.blur > 0.02f) {
            applySoftBlur(colored, adjustments.blur).also {
                if (it !== colored) colored.recycle()
            }
        } else {
            colored
        }

        // 5. Optional unsharp-mask style sharpening
        val finalBitmap = if (adjustments.sharpness > 0.02f) {
            applySharpen(blurred, adjustments.sharpness).also {
                if (it !== blurred) blurred.recycle()
            }
        } else {
            blurred
        }

        val overlayCanvas = Canvas(finalBitmap)
        val w = finalBitmap.width.toFloat()
        val h = finalBitmap.height.toFloat()
        val ref = min(w, h)

        // 6. Optional vignette
        if (adjustments.vignette > 0.02f) {
            val radius = max(w, h) * 0.72f
            val alpha = (adjustments.vignette * 200f).toInt().coerceIn(0, 210)
            val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    w / 2f,
                    h / 2f,
                    radius,
                    intArrayOf(Color.TRANSPARENT, Color.argb(alpha / 3, 0, 0, 0), Color.argb(alpha, 0, 0, 0)),
                    floatArrayOf(0.45f, 0.78f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            overlayCanvas.drawRect(0f, 0f, w, h, vignettePaint)
        }

        // 7. Render drawing strokes
        strokes.forEach { stroke ->
            if (stroke.points.size < 2) return@forEach
            val path = Path().apply {
                moveTo(stroke.points.first().first * w, stroke.points.first().second * h)
                for (i in 1 until stroke.points.size) {
                    lineTo(stroke.points[i].first * w, stroke.points[i].second * h)
                }
            }
            val drawPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = stroke.colorArgb
                style = Paint.Style.STROKE
                strokeWidth = (stroke.strokeWidthNorm * ref).coerceAtLeast(3f)
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            overlayCanvas.drawPath(path, drawPaint)
        }

        // 8. Render text overlays
        textOverlays.forEach { overlay ->
            if (overlay.text.isBlank()) return@forEach
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = overlay.colorArgb
                textSize = (overlay.sizeNorm * ref).coerceAtLeast(24f)
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
                setShadowLayer(8f, 0f, 2f, Color.argb(170, 0, 0, 0))
            }
            overlayCanvas.drawText(
                overlay.text,
                overlay.xNorm * w,
                overlay.yNorm * h,
                textPaint
            )
        }

        // 9. Optional watermark
        if (adjustments.watermarkText.isNotBlank()) {
            val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(175, 255, 255, 255)
                textSize = (ref * 0.036f).coerceAtLeast(18f)
                textAlign = Paint.Align.RIGHT
                isFakeBoldText = true
                setShadowLayer(6f, 0f, 2f, Color.argb(180, 0, 0, 0))
            }
            overlayCanvas.drawText(
                adjustments.watermarkText.trim(),
                w - ref * 0.035f,
                h - ref * 0.035f,
                wmPaint
            )
        }

        finalBitmap
    }

    /** Fast API-universal blur via filtered downsample and upsample passes. */
    private fun applySoftBlur(src: Bitmap, amount: Float): Bitmap {
        val factor = (1f + amount * 14f).coerceIn(1.5f, 16f)
        val sw = (src.width / factor).toInt().coerceAtLeast(8)
        val sh = (src.height / factor).toInt().coerceAtLeast(8)
        val small = Bitmap.createScaledBitmap(src, sw, sh, true)
        val up = Bitmap.createScaledBitmap(small, src.width, src.height, true)
        if (small !== up) small.recycle()
        return up
    }

    /** Lightweight 3x3 sharpening pass for local image editing. */
    private fun applySharpen(src: Bitmap, amount: Float): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        val out = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val k = (amount * 0.85f).coerceIn(0f, 1.0f)
        val centerWeight = 1f + 4f * k

        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                if (x == 0 || y == 0 || x == w - 1 || y == h - 1) {
                    out[idx] = pixels[idx]
                    continue
                }
                val c = pixels[idx]
                val t = pixels[(y - 1) * w + x]
                val b = pixels[(y + 1) * w + x]
                val l = pixels[y * w + (x - 1)]
                val r = pixels[y * w + (x + 1)]

                val nr = (Color.red(c) * centerWeight - k * (Color.red(t) + Color.red(b) + Color.red(l) + Color.red(r))).toInt().coerceIn(0, 255)
                val ng = (Color.green(c) * centerWeight - k * (Color.green(t) + Color.green(b) + Color.green(l) + Color.green(r))).toInt().coerceIn(0, 255)
                val nb = (Color.blue(c) * centerWeight - k * (Color.blue(t) + Color.blue(b) + Color.blue(l) + Color.blue(r))).toInt().coerceIn(0, 255)
                out[idx] = Color.argb(Color.alpha(c), nr, ng, nb)
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    fun buildRotatedCropRect(rect: RectF): CropRectNorm = CropRectNorm(
        left = rect.left.coerceIn(0f, 0.9f),
        top = rect.top.coerceIn(0f, 0.9f),
        right = rect.right.coerceIn(0.1f, 1f),
        bottom = rect.bottom.coerceIn(0.1f, 1f)
    )
}
