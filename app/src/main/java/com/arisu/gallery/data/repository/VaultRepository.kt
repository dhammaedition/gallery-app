package com.arisu.gallery.data.repository

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.arisu.gallery.core.database.GalleryDatabase
import com.arisu.gallery.core.database.VaultItemEntity
import com.arisu.gallery.core.security.VaultCryptoManager
import com.arisu.gallery.data.model.MediaItem
import com.arisu.gallery.data.model.VaultEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Genuine encrypted private vault repository.
 * Every imported item is encrypted with Android Keystore AES-256-GCM inside app-private storage,
 * along with its encrypted thumbnail preview. No unencrypted copy rests in the vault folder.
 */
class VaultRepository(
    private val context: Context,
    private val database: GalleryDatabase,
    private val cryptoManager: VaultCryptoManager
) {
    val entriesFlow: Flow<List<VaultEntry>> = database.vaultDao().observeAll().map { list ->
        list.map {
            VaultEntry(
                id = it.id,
                originalName = it.originalName,
                mimeType = it.mimeType,
                sizeBytes = it.sizeBytes,
                isVideo = it.isVideo,
                durationMillis = it.durationMillis,
                width = it.width,
                height = it.height,
                encryptedFileName = it.encryptedFileName,
                thumbnailFileName = it.thumbnailFileName,
                dateAddedMillis = it.dateAddedMillis
            )
        }
    }

    val countFlow: Flow<Int> = database.vaultDao().observeCount()

    suspend fun importMediaItem(item: MediaItem): Result<VaultEntry> = withContext(Dispatchers.IO) {
        runCatching {
            val id = UUID.randomUUID().toString()
            val encFileName = "v_$id.gvl"
            val encFile = cryptoManager.getEncryptedFile(encFileName)

            val plainSize = try {
                context.contentResolver.openInputStream(item.uri)?.use { input ->
                    cryptoManager.encryptStreamToFile(input, encFile)
                } ?: throw IllegalStateException("Cannot open selected file")
            } catch (e: Exception) {
                cryptoManager.secureDelete(encFile)
                throw e
            }

            // Create and encrypt a small thumbnail so thumbnails are never stored in plaintext either
            val thumbBytes = createThumbnailBytes(item)
            val thumbFileName = if (thumbBytes != null) {
                val name = "t_$id.gvl"
                val thumbFile = cryptoManager.getThumbnailFile(name)
                try {
                    cryptoManager.encryptBytesToFile(thumbBytes, thumbFile)
                    name
                } catch (_: Exception) {
                    cryptoManager.secureDelete(thumbFile)
                    null
                }
            } else null

            val entity = VaultItemEntity(
                id = id,
                originalName = item.displayName,
                mimeType = item.mimeType,
                sizeBytes = plainSize,
                isVideo = item.isVideo,
                durationMillis = item.durationMillis,
                width = item.width,
                height = item.height,
                encryptedFileName = encFileName,
                thumbnailFileName = thumbFileName,
                dateAddedMillis = System.currentTimeMillis()
            )
            database.vaultDao().insert(entity)

            VaultEntry(
                id = entity.id,
                originalName = entity.originalName,
                mimeType = entity.mimeType,
                sizeBytes = entity.sizeBytes,
                isVideo = entity.isVideo,
                durationMillis = entity.durationMillis,
                width = entity.width,
                height = entity.height,
                encryptedFileName = entity.encryptedFileName,
                thumbnailFileName = entity.thumbnailFileName,
                dateAddedMillis = entity.dateAddedMillis
            )
        }
    }

    suspend fun decryptThumbnail(entry: VaultEntry): Bitmap? = withContext(Dispatchers.IO) {
        val thumbName = entry.thumbnailFileName ?: return@withContext null
        runCatching {
            val bytes = cryptoManager.decryptFileToBytes(cryptoManager.getThumbnailFile(thumbName))
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    suspend fun decryptToTempFile(entry: VaultEntry): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val tempDir = File(context.cacheDir, "vault_preview").apply { if (!exists()) mkdirs() }
            val fallbackExt = if (entry.isVideo) "mp4" else "jpg"
            val ext = entry.originalName.substringAfterLast('.', fallbackExt)
                .filter { it.isLetterOrDigit() }
                .take(8)
                .ifBlank { fallbackExt }
            val outFile = File(tempDir, "preview_${entry.id}.$ext")
            FileOutputStream(outFile).use { out ->
                cryptoManager.decryptFileToStream(
                    cryptoManager.getEncryptedFile(entry.encryptedFileName),
                    out
                )
            }
            outFile
        }
    }

    suspend fun exportEntryToGallery(entry: VaultEntry): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val collection = if (entry.isVideo) {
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
            val relPath = if (entry.isVideo) {
                "${Environment.DIRECTORY_MOVIES}/Gallery Restored/"
            } else {
                "${Environment.DIRECTORY_PICTURES}/Gallery Restored/"
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, entry.originalName)
                put(MediaStore.MediaColumns.MIME_TYPE, entry.mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }
            val destUri = context.contentResolver.insert(collection, values)
                ?: throw IllegalStateException("Could not create MediaStore entry")

            try {
                context.contentResolver.openOutputStream(destUri)?.use { out ->
                    cryptoManager.decryptFileToStream(
                        cryptoManager.getEncryptedFile(entry.encryptedFileName),
                        out
                    )
                } ?: throw IllegalStateException("Could not write exported file")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    context.contentResolver.update(
                        destUri,
                        ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) },
                        null,
                        null
                    )
                }
                destUri
            } catch (e: Exception) {
                context.contentResolver.delete(destUri, null, null)
                throw e
            }
        }
    }

    suspend fun deleteEntry(entry: VaultEntry) = withContext(Dispatchers.IO) {
        cryptoManager.secureDelete(cryptoManager.getEncryptedFile(entry.encryptedFileName))
        entry.thumbnailFileName?.let {
            cryptoManager.secureDelete(cryptoManager.getThumbnailFile(it))
        }
        database.vaultDao().deleteById(entry.id)
    }

    fun wipeTempPreviews() {
        val tempDir = File(context.cacheDir, "vault_preview")
        if (tempDir.exists()) {
            tempDir.listFiles()?.forEach { cryptoManager.secureDelete(it) }
            tempDir.delete()
        }
    }

    private fun createThumbnailBytes(item: MediaItem): ByteArray? = runCatching {
        val bitmap: Bitmap? = if (item.isVideo) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, item.uri)
                retriever.getFrameAtTime(0)
            } finally {
                runCatching { retriever.release() }
            }
        } else {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(item.uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
            var sample = 1
            while (maxOf(opts.outWidth, opts.outHeight) / sample > 480) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(item.uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            }
        }
        if (bitmap == null) return@runCatching null
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 78, out)
        bitmap.recycle()
        out.toByteArray()
    }.getOrNull()
}
