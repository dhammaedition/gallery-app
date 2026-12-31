package com.arisu.gallery.core.common

import android.content.Context
import coil.Coil
import coil.annotation.ExperimentalCoilApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class AppStorageInfo(
    val thumbnailCacheBytes: Long,
    val tempCacheBytes: Long,
    val appPrivateDataBytes: Long
)

/**
 * Safely computes and clears ONLY app-owned cache directories (thumbnail cache & temp previews).
 * Never deletes or modifies any user MediaStore files or encrypted Private Vault data.
 */
object CacheManager {

    private const val THUMB_CACHE_DIR = "coil_thumb_cache"
    private val TEMP_SUBDIRS = listOf("vault_preview", "shared", "exports")

    suspend fun inspect(context: Context): AppStorageInfo = withContext(Dispatchers.IO) {
        val thumbDir = File(context.cacheDir, THUMB_CACHE_DIR)
        val thumbBytes = dirSizeBytes(thumbDir)

        val tempBytes = TEMP_SUBDIRS.sumOf { name ->
            dirSizeBytes(File(context.cacheDir, name))
        } + (context.cacheDir.listFiles()
            ?.filter { it.isFile }
            ?.sumOf { it.length() } ?: 0L)

        val appDataBytes = dirSizeBytes(context.filesDir)
        AppStorageInfo(
            thumbnailCacheBytes = thumbBytes,
            tempCacheBytes = tempBytes,
            appPrivateDataBytes = appDataBytes
        )
    }

    /**
     * Uses Coil's official DiskCache.clear() API (marked @ExperimentalCoilApi in Coil 2.7.0;
     * there is no non-experimental accessor in 2.x). Clearing through Coil keeps its open
     * DiskLruCache journal consistent rather than deleting files underneath it.
     */
    @OptIn(ExperimentalCoilApi::class)
    suspend fun clearThumbnailCache(context: Context): Long = withContext(Dispatchers.IO) {
        val thumbDir = File(context.cacheDir, THUMB_CACHE_DIR)
        val freed = dirSizeBytes(thumbDir)
        val loader = Coil.imageLoader(context)
        loader.memoryCache?.clear()
        val clearedViaCoil = runCatching {
            loader.diskCache?.clear()
        }.isSuccess
        if (!clearedViaCoil && isSafeCacheChild(context.cacheDir, thumbDir)) {
            runCatching { deleteRecursive(thumbDir) }
        }
        freed
    }

    suspend fun clearTemporaryCache(context: Context): Long = withContext(Dispatchers.IO) {
        var freed = 0L
        TEMP_SUBDIRS.forEach { name ->
            val dir = File(context.cacheDir, name)
            if (isSafeCacheChild(context.cacheDir, dir)) {
                freed += dirSizeBytes(dir)
                runCatching { deleteRecursive(dir) }
            }
        }
        context.cacheDir.listFiles()?.filter { it.isFile && isSafeCacheChild(context.cacheDir, it) }?.forEach { file ->
            freed += file.length()
            runCatching { file.delete() }
        }
        freed
    }

    fun isSafeCacheChild(cacheDir: File, target: File): Boolean {
        return runCatching {
            val baseCanonical = cacheDir.canonicalPath + File.separator
            target.canonicalPath.startsWith(baseCanonical)
        }.getOrDefault(false)
    }

    fun dirSizeBytes(file: File?): Long {
        if (file == null || !file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { dirSizeBytes(it) } ?: 0L
    }

    private fun deleteRecursive(file: File?) {
        if (file == null || !file.exists()) return
        if (file.isDirectory) {
            file.listFiles()?.forEach { deleteRecursive(it) }
        }
        file.delete()
    }
}
