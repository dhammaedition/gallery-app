package com.iarisu.gallery.core.media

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
import android.graphics.RectF
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.iarisu.gallery.data.model.FilterPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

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
    val sharpness: Float = 0f,      // 0f..1f
    val filter: FilterPreset = FilterPreset.NONE,
    val crop: CropRectNorm = CropRectNorm()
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

        // Saturation
        if (adjustments.saturation != 0f) {
            val satMatrix = ColorMatrix().apply {
                setSaturation((1f + adjustments.saturation).coerceIn(0f, 2f))
            }
            result.postConcat(satMatrix)
        }

        // Contrast + Brightness combined
        val contrastScale = (1f + adjustments.contrast * 0.85f).coerceIn(0.2f, 2.0f)
        val translate = (-0.5f * contrastScale + 0.5f) * 255f + adjustments.brightness * 90f
        if (adjustments.contrast != 0f || adjustments.brightness != 0f) {
            val cbMatrix = ColorMatrix(
                floatArrayOf(
                    contrastScale, 0f, 0f, 0f, translate,
                    0f, contrastScale, 0f, 0f, translate,
                    0f, 0f, contrastScale, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            result.postConcat(cbMatrix)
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
        val output = Bitmap.createBitmap(cropped.width, cropped.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(buildColorMatrix(adjustments))
        }
        canvas.drawBitmap(cropped, 0f, 0f, paint)
        if (cropped !== output) cropped.recycle()

        // 4. Optional unsharp-mask style sharpening
        val finalBitmap = if (adjustments.sharpness > 0.02f) {
            applySharpen(output, adjustments.sharpness).also {
                if (it !== output) output.recycle()
            }
        } else {
            output
        }

        // 5. Render drawing strokes & text overlays
        val overlayCanvas = Canvas(finalBitmap)
        val w = finalBitmap.width.toFloat()
        val h = finalBitmap.height.toFloat()
        val ref = min(w, h)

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

        finalBitmap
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
