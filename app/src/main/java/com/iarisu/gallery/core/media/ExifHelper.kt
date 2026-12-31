package com.iarisu.gallery.core.media

import android.content.Context
import android.os.Build
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import com.iarisu.gallery.core.common.FormatUtils
import com.iarisu.gallery.data.model.ExifMetadata
import com.iarisu.gallery.data.model.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ExifHelper {

    suspend fun readExifMetadata(context: Context, item: MediaItem): ExifMetadata =
        withContext(Dispatchers.IO) {
            val baseDimensions = if (item.width > 0 && item.height > 0) {
                "${item.width} × ${item.height}"
            } else {
                "Unknown"
            }
            if (item.isVideo) {
                return@withContext ExifMetadata(
                    fileName = item.displayName,
                    filePath = item.relativePath.ifBlank { item.bucketName },
                    fileSizeBytes = item.sizeBytes,
                    mimeType = item.mimeType,
                    dimensions = baseDimensions,
                    dateTaken = FormatUtils.formatDateTime(item.effectiveDateMillis),
                    cameraMake = null,
                    cameraModel = null,
                    focalLength = null,
                    aperture = null,
                    iso = null,
                    exposureTime = null,
                    flash = null,
                    orientation = null,
                    whiteBalance = null,
                    colorSpace = null,
                    latitude = null,
                    longitude = null,
                    durationFormatted = FormatUtils.formatDuration(item.durationMillis)
                )
            }

            var make: String? = null
            var model: String? = null
            var focalLength: String? = null
            var aperture: String? = null
            var iso: String? = null
            var exposureTime: String? = null
            var flash: String? = null
            var orientation: String? = null
            var whiteBalance: String? = null
            var colorSpace: String? = null
            var lat: Double? = null
            var lon: Double? = null
            var exifDate: String? = null
            var dims = baseDimensions

            runCatching {
                val targetUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    runCatching { MediaStore.setRequireOriginal(item.uri) }.getOrDefault(item.uri)
                } else {
                    item.uri
                }
                context.contentResolver.openInputStream(targetUri)?.use { stream ->
                    val exif = ExifInterface(stream)
                    make = exif.getAttribute(ExifInterface.TAG_MAKE)?.trim()?.takeIf { it.isNotEmpty() }
                    model = exif.getAttribute(ExifInterface.TAG_MODEL)?.trim()?.takeIf { it.isNotEmpty() }

                    val fl = exif.getAttributeDouble(ExifInterface.TAG_FOCAL_LENGTH, -1.0)
                    if (fl > 0) focalLength = String.format(java.util.Locale.US, "%.1f mm", fl)

                    val fNum = exif.getAttribute(ExifInterface.TAG_F_NUMBER)
                        ?: exif.getAttribute(ExifInterface.TAG_APERTURE_VALUE)
                    if (!fNum.isNullOrBlank()) aperture = "f/$fNum"

                    @Suppress("DEPRECATION")
                    iso = exif.getAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY)
                        ?: exif.getAttribute(ExifInterface.TAG_ISO_SPEED_RATINGS)

                    val exp = exif.getAttributeDouble(ExifInterface.TAG_EXPOSURE_TIME, -1.0)
                    if (exp > 0) {
                        exposureTime = if (exp < 1.0) {
                            "1/${(1.0 / exp).toInt()} s"
                        } else {
                            String.format(java.util.Locale.US, "%.1f s", exp)
                        }
                    }

                    val flashInt = exif.getAttributeInt(ExifInterface.TAG_FLASH, -1)
                    if (flashInt >= 0) {
                        flash = if ((flashInt and 1) == 1) "Fired" else "Did not fire"
                    }

                    orientation = when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> "Rotated 90°"
                        ExifInterface.ORIENTATION_ROTATE_180 -> "Rotated 180°"
                        ExifInterface.ORIENTATION_ROTATE_270 -> "Rotated 270°"
                        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> "Flipped horizontally"
                        ExifInterface.ORIENTATION_FLIP_VERTICAL -> "Flipped vertically"
                        else -> "Normal"
                    }

                    whiteBalance = when (exif.getAttributeInt(ExifInterface.TAG_WHITE_BALANCE, -1)) {
                        ExifInterface.WHITE_BALANCE_AUTO.toInt() -> "Auto"
                        ExifInterface.WHITE_BALANCE_MANUAL.toInt() -> "Manual"
                        else -> null
                    }

                    colorSpace = when (exif.getAttributeInt(ExifInterface.TAG_COLOR_SPACE, -1)) {
                        1 -> "sRGB"
                        65535 -> "Uncalibrated"
                        else -> null
                    }

                    exifDate = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                        ?: exif.getAttribute(ExifInterface.TAG_DATETIME)

                    val w = exif.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, item.width)
                    val h = exif.getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, item.height)
                    if (w > 0 && h > 0) dims = "$w × $h"

                    val latLong = exif.latLong
                    if (latLong != null) {
                        lat = latLong[0]
                        lon = latLong[1]
                    }
                }
            }

            ExifMetadata(
                fileName = item.displayName,
                filePath = item.relativePath.ifBlank { item.bucketName },
                fileSizeBytes = item.sizeBytes,
                mimeType = item.mimeType,
                dimensions = dims,
                dateTaken = exifDate ?: FormatUtils.formatDateTime(item.effectiveDateMillis),
                cameraMake = make,
                cameraModel = model,
                focalLength = focalLength,
                aperture = aperture,
                iso = iso?.let { "ISO $it" },
                exposureTime = exposureTime,
                flash = flash,
                orientation = orientation,
                whiteBalance = whiteBalance,
                colorSpace = colorSpace,
                latitude = lat,
                longitude = lon
            )
        }
}
