package com.iarisu.gallery.core.media

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import com.iarisu.gallery.data.model.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.withContext

class MediaStoreRepository(private val context: Context) {

    private val resolver: ContentResolver = context.contentResolver

    /** Emits whenever the device MediaStore images or video collections change. */
    fun observeMediaStoreChanges(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        val imagesUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val videosUri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        runCatching {
            resolver.registerContentObserver(imagesUri, true, observer)
            resolver.registerContentObserver(videosUri, true, observer)
        }
        trySend(Unit)
        awaitClose {
            runCatching { resolver.unregisterContentObserver(observer) }
        }
    }.conflate()

    suspend fun queryAllMedia(): List<MediaItem> = withContext(Dispatchers.IO) {
        val images = queryImages(includeTrashedOnly = false)
        val videos = queryVideos(includeTrashedOnly = false)
        (images + videos).sortedByDescending { it.effectiveDateMillis }
    }

    suspend fun queryTrashedMedia(): List<MediaItem> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return@withContext emptyList()
        }
        val images = queryImages(includeTrashedOnly = true)
        val videos = queryVideos(includeTrashedOnly = true)
        (images + videos).sortedByDescending { it.dateExpiresSeconds }
    }

    private fun queryImages(includeTrashedOnly: Boolean): List<MediaItem> {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        return queryCollection(collection, isVideo = false, includeTrashedOnly = includeTrashedOnly)
    }

    private fun queryVideos(includeTrashedOnly: Boolean): List<MediaItem> {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }
        return queryCollection(collection, isVideo = true, includeTrashedOnly = includeTrashedOnly)
    }

    private fun queryCollection(
        collection: Uri,
        isVideo: Boolean,
        includeTrashedOnly: Boolean
    ): List<MediaItem> {
        val result = mutableListOf<MediaItem>()

        val projection = buildList {
            add(MediaStore.MediaColumns._ID)
            add(MediaStore.MediaColumns.DISPLAY_NAME)
            add(MediaStore.MediaColumns.MIME_TYPE)
            add(MediaStore.MediaColumns.SIZE)
            add(MediaStore.MediaColumns.DATE_ADDED)
            add(MediaStore.MediaColumns.DATE_MODIFIED)
            add(MediaStore.MediaColumns.DATE_TAKEN)
            add(MediaStore.MediaColumns.WIDTH)
            add(MediaStore.MediaColumns.HEIGHT)
            if (isVideo) {
                add(MediaStore.Video.VideoColumns.DURATION)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.MediaColumns.BUCKET_ID)
                add(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
                add(MediaStore.MediaColumns.RELATIVE_PATH)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.MediaColumns.DATA)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.MediaColumns.IS_TRASHED)
                add(MediaStore.MediaColumns.DATE_EXPIRES)
            }
        }.toTypedArray()

        val cursor = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val queryArgs = Bundle().apply {
                    putString(
                        ContentResolver.QUERY_ARG_SQL_SORT_ORDER,
                        "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
                    )
                    if (includeTrashedOnly) {
                        putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_ONLY)
                    } else {
                        putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_EXCLUDE)
                    }
                    putInt(MediaStore.QUERY_ARG_MATCH_PENDING, MediaStore.MATCH_EXCLUDE)
                }
                resolver.query(collection, projection, queryArgs, null)
            } else {
                if (includeTrashedOnly) return emptyList()
                val selection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    "${MediaStore.MediaColumns.IS_PENDING} = 0"
                } else {
                    null
                }
                resolver.query(
                    collection,
                    projection,
                    selection,
                    null,
                    "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
                )
            }
        }.getOrNull() ?: return emptyList()

        cursor.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameCol = c.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
            val mimeCol = c.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
            val sizeCol = c.getColumnIndex(MediaStore.MediaColumns.SIZE)
            val addedCol = c.getColumnIndex(MediaStore.MediaColumns.DATE_ADDED)
            val modCol = c.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
            val takenCol = c.getColumnIndex(MediaStore.MediaColumns.DATE_TAKEN)
            val widthCol = c.getColumnIndex(MediaStore.MediaColumns.WIDTH)
            val heightCol = c.getColumnIndex(MediaStore.MediaColumns.HEIGHT)
            val durationCol = if (isVideo) c.getColumnIndex(MediaStore.Video.VideoColumns.DURATION) else -1
            val bucketIdCol = c.getColumnIndex(MediaStore.MediaColumns.BUCKET_ID)
            val bucketNameCol = c.getColumnIndex(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
            val relativePathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                c.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
            } else -1
            val dataCol = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                @Suppress("DEPRECATION")
                c.getColumnIndex(MediaStore.MediaColumns.DATA)
            } else -1
            val trashedCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                c.getColumnIndex(MediaStore.MediaColumns.IS_TRASHED)
            } else -1
            val expiresCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                c.getColumnIndex(MediaStore.MediaColumns.DATE_EXPIRES)
            } else -1

            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val size = if (sizeCol >= 0) c.getLong(sizeCol) else 0L
                val name = (if (nameCol >= 0) c.getString(nameCol) else null) ?: "media_$id"
                val mime = (if (mimeCol >= 0) c.getString(mimeCol) else null)
                    ?: if (isVideo) "video/mp4" else "image/jpeg"
                val added = if (addedCol >= 0) c.getLong(addedCol) else 0L
                val modified = if (modCol >= 0) c.getLong(modCol) else 0L
                val taken = if (takenCol >= 0) c.getLong(takenCol) else 0L
                val width = if (widthCol >= 0) c.getInt(widthCol) else 0
                val height = if (heightCol >= 0) c.getInt(heightCol) else 0
                val duration = if (durationCol >= 0) c.getLong(durationCol) else 0L

                val relPath = when {
                    relativePathCol >= 0 -> c.getString(relativePathCol).orEmpty()
                    dataCol >= 0 -> {
                        val fullPath = c.getString(dataCol).orEmpty()
                        fullPath.substringBeforeLast('/', "").substringAfterLast('/', "") + "/"
                    }
                    else -> ""
                }

                val rawBucketName = if (bucketNameCol >= 0) c.getString(bucketNameCol) else null
                val bucketName = rawBucketName?.takeIf { it.isNotBlank() }
                    ?: relPath.trimEnd('/').substringAfterLast('/', "Other").ifBlank { "Other" }

                val rawBucketId = if (bucketIdCol >= 0) c.getString(bucketIdCol) else null
                val bucketId = rawBucketId?.takeIf { it.isNotBlank() }
                    ?: bucketName.lowercase().hashCode().toString()

                val isTrashed = if (trashedCol >= 0) c.getInt(trashedCol) == 1 else false
                val expires = if (expiresCol >= 0) c.getLong(expiresCol) else 0L

                val contentUri = ContentUris.withAppendedId(collection, id)

                result.add(
                    MediaItem(
                        id = id,
                        uriString = contentUri.toString(),
                        displayName = name,
                        mimeType = mime,
                        sizeBytes = size,
                        dateAddedSeconds = added,
                        dateModifiedSeconds = modified,
                        dateTakenMillis = taken,
                        width = width,
                        height = height,
                        durationMillis = duration,
                        bucketId = bucketId,
                        bucketName = bucketName,
                        relativePath = relPath,
                        isVideo = isVideo,
                        isTrashed = isTrashed,
                        dateExpiresSeconds = expires
                    )
                )
            }
        }

        return result
    }
}
