package com.iarisu.gallery.core.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class CollageLayout(val label: String, val slots: Int) {
    SIDE_BY_SIDE("2 Side", 2),
    TOP_BOTTOM("2 Stack", 2),
    THREE_FEATURE("3 Split", 3),
    FOUR_GRID("4 Grid", 4)
}

object ImageUtilityEngine {

    /** Compresses and optionally resizes an image without touching the original file. */
    suspend fun compressAndResize(
        context: Context,
        sourceUri: Uri,
        quality: Int,
        scalePercent: Int,
        outputFormat: Bitmap.CompressFormat = Bitmap.CompressFormat.JPEG,
        baseName: String = "photo"
    ): Result<Pair<Uri, Long>> = withContext(Dispatchers.IO) {
        runCatching {
            val loaded = ImageEditorEngine.loadOrientedBitmap(context, sourceUri, maxDimension = 4096)
                ?: throw IllegalStateException("Unable to load source image")

            val factor = (scalePercent.coerceIn(10, 100)) / 100f
            val targetW = (loaded.width * factor).roundToInt().coerceAtLeast(1)
            val targetH = (loaded.height * factor).roundToInt().coerceAtLeast(1)

            val resized = if (targetW != loaded.width || targetH != loaded.height) {
                Bitmap.createScaledBitmap(loaded, targetW, targetH, true).also {
                    if (it !== loaded) loaded.recycle()
                }
            } else {
                loaded
            }

            val ext = when {
                outputFormat == Bitmap.CompressFormat.PNG -> "png"
                android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R &&
                    outputFormat == Bitmap.CompressFormat.WEBP_LOSSY -> "webp"
                outputFormat.name.startsWith("WEBP") -> "webp"
                else -> "jpg"
            }
            val cleanBase = baseName.substringBeforeLast('.').ifBlank { "photo" }
            val name = "${cleanBase}_q${quality}_${targetW}x${targetH}.$ext"

            val savedUri = MediaOperations.saveBitmapToGallery(
                context = context,
                bitmap = resized,
                displayName = name,
                subfolder = "Gallery/Compressed",
                format = outputFormat,
                quality = quality.coerceIn(10, 100)
            ).getOrThrow()

            val outBytes = runCatching {
                context.contentResolver.openAssetFileDescriptor(savedUri, "r")?.use { it.length } ?: 0L
            }.getOrDefault(0L)

            resized.recycle()
            savedUri to outBytes
        }
    }

    /** Creates a clean copy of the image with all EXIF / GPS / camera metadata stripped. */
    suspend fun stripMetadataCopy(
        context: Context,
        sourceUri: Uri,
        baseName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            // Decoding into a raw pixel Bitmap and re-encoding drops every EXIF/GPS/XMP/IPTC segment.
            val bitmap = ImageEditorEngine.loadOrientedBitmap(context, sourceUri, maxDimension = 4096)
                ?: throw IllegalStateException("Could not decode image")
            val cleanBase = baseName.substringBeforeLast('.').ifBlank { "image" }
            val outName = "${cleanBase}_clean_${System.currentTimeMillis() % 10000}.jpg"
            val result = MediaOperations.saveBitmapToGallery(
                context = context,
                bitmap = bitmap,
                displayName = outName,
                subfolder = "Gallery/Clean",
                format = Bitmap.CompressFormat.JPEG,
                quality = 95
            )
            bitmap.recycle()
            result.getOrThrow()
        }
    }

    /** Builds a high-resolution rounded collage bitmap locally. */
    suspend fun generateCollage(
        context: Context,
        uris: List<Uri>,
        layout: CollageLayout,
        spacingPx: Float = 18f,
        cornerRadiusPx: Float = 24f,
        backgroundColor: Int = Color.BLACK
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val canvasSize = 2048
            val output = Bitmap.createBitmap(canvasSize, canvasSize, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            canvas.drawColor(backgroundColor)

            val rects = buildCollageSlots(layout, canvasSize.toFloat(), spacingPx)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            rects.forEachIndexed { index, rect ->
                val uri = uris.getOrNull(index) ?: return@forEachIndexed
                val bmp = ImageEditorEngine.loadOrientedBitmap(context, uri, maxDimension = 1400)
                    ?: return@forEachIndexed

                canvas.save()
                val clipPath = android.graphics.Path().apply {
                    addRoundRect(rect, cornerRadiusPx, cornerRadiusPx, android.graphics.Path.Direction.CW)
                }
                canvas.clipPath(clipPath)

                // Center-crop draw
                val scale = max(rect.width() / bmp.width, rect.height() / bmp.height)
                val srcW = rect.width() / scale
                val srcH = rect.height() / scale
                val srcLeft = ((bmp.width - srcW) / 2f).toInt().coerceAtLeast(0)
                val srcTop = ((bmp.height - srcH) / 2f).toInt().coerceAtLeast(0)
                val srcRect = Rect(
                    srcLeft,
                    srcTop,
                    min(bmp.width, (srcLeft + srcW).toInt()),
                    min(bmp.height, (srcTop + srcH).toInt())
                )
                canvas.drawBitmap(bmp, srcRect, rect, paint)
                canvas.restore()
                bmp.recycle()
            }

            val saved = MediaOperations.saveBitmapToGallery(
                context = context,
                bitmap = output,
                displayName = "Collage_${System.currentTimeMillis()}.jpg",
                subfolder = "Gallery/Collages",
                format = Bitmap.CompressFormat.JPEG,
                quality = 94
            )
            output.recycle()
            saved.getOrThrow()
        }
    }

    private fun buildCollageSlots(
        layout: CollageLayout,
        size: Float,
        gap: Float
    ): List<RectF> = when (layout) {
        CollageLayout.SIDE_BY_SIDE -> {
            val half = (size - gap * 3f) / 2f
            listOf(
                RectF(gap, gap, gap + half, size - gap),
                RectF(gap * 2f + half, gap, size - gap, size - gap)
            )
        }
        CollageLayout.TOP_BOTTOM -> {
            val half = (size - gap * 3f) / 2f
            listOf(
                RectF(gap, gap, size - gap, gap + half),
                RectF(gap, gap * 2f + half, size - gap, size - gap)
            )
        }
        CollageLayout.THREE_FEATURE -> {
            val half = (size - gap * 3f) / 2f
            listOf(
                RectF(gap, gap, gap + half, size - gap),
                RectF(gap * 2f + half, gap, size - gap, gap + half),
                RectF(gap * 2f + half, gap * 2f + half, size - gap, size - gap)
            )
        }
        CollageLayout.FOUR_GRID -> {
            val half = (size - gap * 3f) / 2f
            listOf(
                RectF(gap, gap, gap + half, gap + half),
                RectF(gap * 2f + half, gap, size - gap, gap + half),
                RectF(gap, gap * 2f + half, gap + half, size - gap),
                RectF(gap * 2f + half, gap * 2f + half, size - gap, size - gap)
            )
        }
    }

    fun formatHex(colorArgb: Int): String = String.format(
        java.util.Locale.US,
        "#%02X%02X%02X",
        Color.red(colorArgb),
        Color.green(colorArgb),
        Color.blue(colorArgb)
    )

    fun formatRgb(colorArgb: Int): String =
        "RGB(${Color.red(colorArgb)}, ${Color.green(colorArgb)}, ${Color.blue(colorArgb)})"

    fun formatHsl(colorArgb: Int): String {
        val hsl = FloatArray(3)
        androidx.core.graphics.ColorUtils.colorToHSL(colorArgb, hsl)
        return String.format(java.util.Locale.US, "HSL(%.0f°, %.0f%%, %.0f%%)", hsl[0], hsl[1] * 100f, hsl[2] * 100f)
    }
}
