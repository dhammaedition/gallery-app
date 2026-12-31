package com.arisu.gallery.core.media

import android.app.PendingIntent
import android.app.RecoverableSecurityException
import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.arisu.gallery.data.model.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

sealed class MediaOpResult {
    data object Success : MediaOpResult()
    data class NeedsPermission(val intentSender: android.content.IntentSender) : MediaOpResult()
    data class Error(val message: String) : MediaOpResult()
}

object MediaOperations {

    fun createShareIntent(items: List<MediaItem>): Intent? {
        if (items.isEmpty()) return null
        val uris = ArrayList(items.map { it.uri })
        val allImages = items.all { !it.isVideo }
        val allVideos = items.all { it.isVideo }
        val mime = when {
            items.size == 1 -> items.first().mimeType
            allImages -> "image/*"
            allVideos -> "video/*"
            else -> "*/*"
        }
        return if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = mime
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    /** Creates a system trash request on Android 11+ or deletes directly on older versions. */
    suspend fun moveToTrash(context: Context, items: List<MediaItem>): MediaOpResult =
        withContext(Dispatchers.IO) {
            if (items.isEmpty()) return@withContext MediaOpResult.Success
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                return@withContext runCatching {
                    val pendingIntent: PendingIntent = MediaStore.createTrashRequest(
                        context.contentResolver,
                        items.map { it.uri },
                        true
                    )
                    MediaOpResult.NeedsPermission(pendingIntent.intentSender)
                }.getOrElse {
                    MediaOpResult.Error(it.message ?: "Unable to request trash operation")
                }
            }
            // Fallback for API 26–29
            deletePermanently(context, items)
        }

    suspend fun restoreFromTrash(context: Context, items: List<MediaItem>): MediaOpResult =
        withContext(Dispatchers.IO) {
            if (items.isEmpty()) return@withContext MediaOpResult.Success
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                return@withContext runCatching {
                    val pendingIntent = MediaStore.createTrashRequest(
                        context.contentResolver,
                        items.map { it.uri },
                        false
                    )
                    MediaOpResult.NeedsPermission(pendingIntent.intentSender)
                }.getOrElse {
                    MediaOpResult.Error(it.message ?: "Unable to restore items")
                }
            }
            MediaOpResult.Error("System trash restore requires Android 11 or newer")
        }

    suspend fun deletePermanently(context: Context, items: List<MediaItem>): MediaOpResult =
        withContext(Dispatchers.IO) {
            if (items.isEmpty()) return@withContext MediaOpResult.Success
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                return@withContext runCatching {
                    val pendingIntent = MediaStore.createDeleteRequest(
                        context.contentResolver,
                        items.map { it.uri }
                    )
                    MediaOpResult.NeedsPermission(pendingIntent.intentSender)
                }.getOrElse {
                    MediaOpResult.Error(it.message ?: "Unable to request deletion")
                }
            }
            try {
                items.forEach { context.contentResolver.delete(it.uri, null, null) }
                MediaOpResult.Success
            } catch (e: SecurityException) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && e is RecoverableSecurityException) {
                    MediaOpResult.NeedsPermission(e.userAction.actionIntent.intentSender)
                } else {
                    MediaOpResult.Error(e.message ?: "Permission denied while deleting media")
                }
            } catch (e: Exception) {
                MediaOpResult.Error(e.message ?: "Failed to delete media")
            }
        }

    /** Copies media item into a target Pictures/<folderName> or Movies/<folderName> relative path. */
    suspend fun copyMediaToFolder(
        context: Context,
        items: List<MediaItem>,
        targetRelativeFolder: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val sanitizedFolder = targetRelativeFolder.split('/', '\\')
                .map { it.trim() }
                .filter { it.isNotEmpty() && it != "." && it != ".." }
                .joinToString("/")
                .ifBlank { "Gallery" }
            var copiedCount = 0

            for (item in items) {
                val baseDir = if (item.isVideo) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_PICTURES
                val relPath = if (sanitizedFolder.startsWith("DCIM/") ||
                    sanitizedFolder.startsWith("Pictures/") ||
                    sanitizedFolder.startsWith("Movies/")
                ) {
                    sanitizedFolder.trimEnd('/') + "/"
                } else {
                    "$baseDir/$sanitizedFolder/"
                }

                val targetCollection = if (item.isVideo) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    } else {
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    }
                } else {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    } else {
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                    }
                }

                val baseName = item.displayName.substringBeforeLast('.')
                val ext = item.displayName.substringAfterLast('.', if (item.isVideo) "mp4" else "jpg")
                val targetName = "${baseName}_copy_${System.currentTimeMillis() % 10000}.$ext"

                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, targetName)
                    put(MediaStore.MediaColumns.MIME_TYPE, item.mimeType)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                        put(MediaStore.MediaColumns.IS_PENDING, 1)
                    }
                }

                val destUri = context.contentResolver.insert(targetCollection, values)
                    ?: throw IOException("Could not create destination entry")

                try {
                    context.contentResolver.openInputStream(item.uri)?.use { input ->
                        context.contentResolver.openOutputStream(destUri)?.use { output ->
                            input.copyTo(output, bufferSize = 64 * 1024)
                        } ?: throw IOException("Could not open destination stream")
                    } ?: throw IOException("Could not open source stream")

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val publishValues = ContentValues().apply {
                            put(MediaStore.MediaColumns.IS_PENDING, 0)
                        }
                        context.contentResolver.update(destUri, publishValues, null, null)
                    }
                    copiedCount++
                } catch (e: Exception) {
                    context.contentResolver.delete(destUri, null, null)
                    throw e
                }
            }
            copiedCount
        }
    }

    /** Saves a Bitmap to Pictures/Gallery (or specified subfolder) without overwriting originals. */
    suspend fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        displayName: String,
        subfolder: String = "Gallery",
        format: Bitmap.CompressFormat = Bitmap.CompressFormat.JPEG,
        quality: Int = 94
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val mimeType = when {
                format == Bitmap.CompressFormat.PNG -> "image/png"
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                    (format == Bitmap.CompressFormat.WEBP_LOSSY || format == Bitmap.CompressFormat.WEBP_LOSSLESS) -> "image/webp"
                format.name.startsWith("WEBP") -> "image/webp"
                else -> "image/jpeg"
            }
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/$subfolder/"
                    )
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }
            val uri = context.contentResolver.insert(collection, values)
                ?: throw IOException("Failed to create MediaStore record")
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    if (!bitmap.compress(format, quality, out)) {
                        throw IOException("Failed to compress image")
                    }
                } ?: throw IOException("Failed to open output stream")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    context.contentResolver.update(
                        uri,
                        ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) },
                        null,
                        null
                    )
                }
                uri
            } catch (e: Exception) {
                context.contentResolver.delete(uri, null, null)
                throw e
            }
        }
    }

    suspend fun setWallpaper(
        context: Context,
        uri: Uri,
        flag: Int = WallpaperManager.FLAG_SYSTEM
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val wm = WallpaperManager.getInstance(context)
            val bitmap = ImageEditorEngine.loadOrientedBitmap(context, uri, maxDimension = 2560)
                ?: throw IOException("Could not read image for wallpaper")
            try {
                wm.setBitmap(bitmap, null, true, flag)
            } finally {
                bitmap.recycle()
            }
            Unit
        }
    }
}
