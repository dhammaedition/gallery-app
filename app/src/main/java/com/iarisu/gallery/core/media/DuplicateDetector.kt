package com.iarisu.gallery.core.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import com.iarisu.gallery.core.database.MediaHashDao
import com.iarisu.gallery.core.database.MediaHashEntity
import com.iarisu.gallery.data.model.DuplicateGroup
import com.iarisu.gallery.data.model.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Computes 64-bit perceptual difference hashes (dHash) locally to detect duplicate and
 * visually similar photographs without any network call or cloud AI.
 */
object DuplicateDetector {

    /**
     * Hamming distance <= 8 detects near-identical photos, burst shots, and recompressed copies.
     */
    private const val SIMILARITY_THRESHOLD_BITS = 8

    fun hammingDistance(a: Long, b: Long): Int = (a xor b).countOneBits()

    suspend fun computeDHash(context: Context, item: MediaItem): Long? =
        withContext(Dispatchers.IO) {
            if (item.isVideo) return@withContext null
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(item.uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

                val sample = calculateSampleSize(bounds.outWidth, bounds.outHeight, 64, 64)
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                val decoded = context.contentResolver.openInputStream(item.uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                } ?: return@runCatching null

                val scaled = Bitmap.createScaledBitmap(decoded, 9, 8, true)
                if (scaled !== decoded) decoded.recycle()

                var hash = 0L
                var bitIndex = 0
                for (y in 0 until 8) {
                    for (x in 0 until 8) {
                        val left = luminance(scaled.getPixel(x, y))
                        val right = luminance(scaled.getPixel(x + 1, y))
                        if (left > right) {
                            hash = hash or (1L shl bitIndex)
                        }
                        bitIndex++
                    }
                }
                scaled.recycle()
                hash
            }.getOrNull()
        }

    suspend fun findDuplicates(
        context: Context,
        items: List<MediaItem>,
        hashDao: MediaHashDao,
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): List<DuplicateGroup> = withContext(Dispatchers.IO) {
        val photos = items.filter { !it.isVideo }
        if (photos.size < 2) return@withContext emptyList()

        val cachedMap = hashDao.getAll().associateBy { it.mediaId }
        val updatedEntities = mutableListOf<MediaHashEntity>()
        val hashList = mutableListOf<Pair<MediaItem, Long>>()

        photos.forEachIndexed { idx, item ->
            val cached = cachedMap[item.id]
            val hash = if (cached != null &&
                cached.sizeBytes == item.sizeBytes &&
                cached.dateModifiedSeconds == item.dateModifiedSeconds
            ) {
                cached.dHash
            } else {
                val computed = computeDHash(context, item)
                if (computed != null) {
                    updatedEntities.add(
                        MediaHashEntity(
                            mediaId = item.id,
                            dHash = computed,
                            sizeBytes = item.sizeBytes,
                            dateModifiedSeconds = item.dateModifiedSeconds
                        )
                    )
                }
                computed
            }
            if (hash != null) {
                hashList.add(item to hash)
            }
            if (idx % 10 == 0 || idx == photos.lastIndex) {
                onProgress(idx + 1, photos.size)
            }
        }

        if (updatedEntities.isNotEmpty()) {
            updatedEntities.chunked(500).forEach { hashDao.upsertAll(it) }
        }
        val validIds = photos.map { it.id }.toHashSet()
        val staleIds = hashDao.getAllIds().filterNot { it in validIds }
        if (staleIds.isNotEmpty()) {
            staleIds.chunked(500).forEach { chunk ->
                runCatching { hashDao.deleteByIds(chunk) }
            }
        }

        // Union-Find clustering
        val n = hashList.size
        val parent = IntArray(n) { it }

        fun find(x: Int): Int {
            var curr = x
            while (parent[curr] != curr) {
                parent[curr] = parent[parent[curr]]
                curr = parent[curr]
            }
            return curr
        }

        fun union(a: Int, b: Int) {
            val ra = find(a)
            val rb = find(b)
            if (ra != rb) parent[rb] = ra
        }

        for (i in 0 until n) {
            val h1 = hashList[i].second
            for (j in i + 1 until n) {
                if (hammingDistance(h1, hashList[j].second) <= SIMILARITY_THRESHOLD_BITS) {
                    union(i, j)
                }
            }
        }

        val clusters = hashList.indices.groupBy { find(it) }.values
            .filter { it.size >= 2 }

        clusters.mapIndexed { idx, indices ->
            val groupItems = indices
                .map { hashList[it].first }
                .sortedByDescending { it.sizeBytes }
            val reclaimable = groupItems.drop(1).sumOf { it.sizeBytes }
            DuplicateGroup(
                groupId = idx + 1,
                items = groupItems,
                totalReclaimableBytes = reclaimable
            )
        }.sortedByDescending { it.totalReclaimableBytes }
    }

    private fun luminance(color: Int): Int =
        (Color.red(color) * 299 + Color.green(color) * 587 + Color.blue(color) * 114) / 1000

    private fun calculateSampleSize(origW: Int, origH: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (origH > reqH || origW > reqW) {
            val halfH = origH / 2
            val halfW = origW / 2
            while (halfH / inSampleSize >= reqH && halfW / inSampleSize >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
