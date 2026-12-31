package com.arisu.gallery.data.repository

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import com.arisu.gallery.core.common.PermissionHelper
import com.arisu.gallery.core.database.AlbumPreferenceEntity
import com.arisu.gallery.core.database.CustomAlbumEntity
import com.arisu.gallery.core.database.CustomAlbumMediaEntity
import com.arisu.gallery.core.database.FavouriteEntity
import com.arisu.gallery.core.database.GalleryDatabase
import com.arisu.gallery.core.database.RecentlyViewedEntity
import com.arisu.gallery.core.database.VideoPlaybackEntity
import com.arisu.gallery.core.media.DuplicateDetector
import com.arisu.gallery.core.media.MediaStoreRepository
import com.arisu.gallery.data.model.Album
import com.arisu.gallery.data.model.AlbumSortOrder
import com.arisu.gallery.data.model.DiscoverCategorySummary
import com.arisu.gallery.data.model.DiscoverCategoryType
import com.arisu.gallery.data.model.DuplicateGroup
import com.arisu.gallery.data.model.MediaItem
import com.arisu.gallery.data.model.StorageBreakdown
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

class GalleryRepository(
    private val context: Context,
    private val database: GalleryDatabase,
    private val mediaStoreRepository: MediaStoreRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _rawMedia = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _trashedMedia = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _isLoading = MutableStateFlow(PermissionHelper.hasAnyMediaAccess(context))
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _accessLevel = MutableStateFlow(PermissionHelper.getMediaAccessLevel(context))
    val accessLevel = _accessLevel.asStateFlow()

    private val _hasPermission = MutableStateFlow(_accessLevel.value != com.arisu.gallery.core.common.MediaAccessLevel.NONE)
    val hasPermission: StateFlow<Boolean> = _hasPermission.asStateFlow()

    private val _permissionResolved = MutableStateFlow(true)
    val permissionResolved: StateFlow<Boolean> = _permissionResolved.asStateFlow()

    private val _initialLoadCompleted = MutableStateFlow(!_hasPermission.value)
    val initialLoadCompleted: StateFlow<Boolean> = _initialLoadCompleted.asStateFlow()

    val favouriteIdsFlow: Flow<Set<Long>> = database.favouriteDao()
        .observeFavouriteIds()
        .map { it.toSet() }

    val recentlyViewedIdsFlow: Flow<List<Long>> = database.recentlyViewedDao()
        .observeRecentIds(80)

    val albumPreferencesFlow: Flow<Map<String, AlbumPreferenceEntity>> = database.albumPreferenceDao()
        .observeAll()
        .map { list -> list.associateBy { it.bucketId } }

    val customAlbumsFlow: Flow<List<CustomAlbumEntity>> = database.customAlbumDao()
        .observeAllAlbums()

    val customAlbumMediaFlow: Flow<Map<String, Set<Long>>> = database.customAlbumDao()
        .observeAllMappings()
        .map { mappings ->
            mappings.groupBy({ it.albumId }, { it.mediaId })
                .mapValues { it.value.toSet() }
        }

    /** All device media enriched with Room favourite flags. */
    val allMediaFlow: Flow<List<MediaItem>> = combine(
        _rawMedia,
        favouriteIdsFlow
    ) { items, favIds ->
        items.map { item ->
            val fav = favIds.contains(item.id)
            if (item.isFavourite == fav) item else item.copy(isFavourite = fav)
        }
    }.flowOn(Dispatchers.Default)

    /** All device media excluding items belonging to hidden device albums. */
    val visibleMediaFlow: Flow<List<MediaItem>> = combine(
        allMediaFlow,
        albumPreferencesFlow
    ) { items, prefs ->
        items.filter { item -> prefs[item.bucketId]?.isHidden != true }
    }.flowOn(Dispatchers.Default)

    val trashedMediaFlow: Flow<List<MediaItem>> = _trashedMedia.asStateFlow()

    /** Combines device folder albums and user-created custom albums. */
    val allAlbumsFlow: Flow<List<Album>> = combine(
        allMediaFlow,
        albumPreferencesFlow,
        customAlbumsFlow,
        customAlbumMediaFlow
    ) { media, prefs, customAlbums, customMappings ->
        val mediaById = media.associateBy { it.id }

        val deviceAlbums = media.groupBy { it.bucketId }.map { (bucketId, list) ->
            val pref = prefs[bucketId]
            val sorted = list.sortedByDescending { it.effectiveDateMillis }
            val cover = pref?.customCoverUri?.let { Uri.parse(it) } ?: sorted.firstOrNull()?.uri
            val defaultName = sorted.firstOrNull()?.bucketName ?: "Other"
            Album(
                id = bucketId,
                name = pref?.customName?.takeIf { it.isNotBlank() } ?: defaultName,
                coverUri = cover,
                itemCount = sorted.size,
                latestDateMillis = sorted.firstOrNull()?.effectiveDateMillis ?: 0L,
                isCustom = false,
                isFavourite = pref?.isFavourite == true,
                isHidden = pref?.isHidden == true,
                relativePath = sorted.firstOrNull()?.relativePath.orEmpty(),
                totalSizeBytes = sorted.sumOf { it.sizeBytes },
                previewUris = sorted.take(4).map { it.uri }
            )
        }

        val userAlbums = customAlbums.map { custom ->
            val memberItems = customMappings[custom.albumId]
                .orEmpty()
                .mapNotNull { mediaById[it] }
                .sortedByDescending { it.effectiveDateMillis }
            val cover = custom.coverUri?.let { Uri.parse(it) } ?: memberItems.firstOrNull()?.uri
            Album(
                id = custom.albumId,
                name = custom.name,
                coverUri = cover,
                itemCount = memberItems.size,
                latestDateMillis = memberItems.firstOrNull()?.effectiveDateMillis ?: custom.createdAtMillis,
                isCustom = true,
                isFavourite = custom.isFavourite,
                isHidden = custom.isHidden,
                totalSizeBytes = memberItems.sumOf { it.sizeBytes },
                previewUris = memberItems.take(4).map { it.uri }
            )
        }

        deviceAlbums + userAlbums
    }.flowOn(Dispatchers.Default)

    val discoverCategoriesFlow: Flow<List<DiscoverCategorySummary>> = combine(
        visibleMediaFlow,
        recentlyViewedIdsFlow
    ) { media, recentIds ->
        val mediaById = media.associateBy { it.id }
        val thirtyDaysAgoMs = System.currentTimeMillis() - 30L * 86_400_000L

        DiscoverCategoryType.entries.map { type ->
            val matched = when (type) {
                DiscoverCategoryType.CAMERA -> media.filter { it.isCameraItem }
                DiscoverCategoryType.SCREENSHOTS -> media.filter { it.isScreenshot }
                DiscoverCategoryType.DOWNLOADS -> media.filter { it.isDownloadItem }
                DiscoverCategoryType.SELFIES -> media.filter { it.isSelfieCandidate }
                DiscoverCategoryType.DOCUMENTS -> media.filter { it.isDocumentCandidate }
                DiscoverCategoryType.VIDEOS -> media.filter { it.isVideo }
                DiscoverCategoryType.LARGE_FILES -> media.filter { it.isLargeFile }
                DiscoverCategoryType.RECENTLY_ADDED -> media.filter { it.effectiveDateMillis >= thirtyDaysAgoMs }
                DiscoverCategoryType.RECENTLY_VIEWED -> recentIds.mapNotNull { mediaById[it] }
                DiscoverCategoryType.FAVOURITES -> media.filter { it.isFavourite }
            }
            DiscoverCategorySummary(
                type = type,
                count = matched.size,
                coverUri = matched.firstOrNull()?.uri,
                totalSizeBytes = matched.sumOf { it.sizeBytes }
            )
        }
    }.flowOn(Dispatchers.Default)

    init {
        observeStore()
    }

    @Suppress("OPT_IN_USAGE")
    private fun observeStore() {
        scope.launch {
            mediaStoreRepository.observeMediaStoreChanges()
                .debounce(400)
                .collect {
                    if (PermissionHelper.hasAnyMediaAccess(context)) {
                        refreshMedia()
                    }
                }
        }
    }

    fun onPermissionsChanged() {
        val level = PermissionHelper.getMediaAccessLevel(context)
        _accessLevel.value = level
        val granted = level != com.arisu.gallery.core.common.MediaAccessLevel.NONE
        _hasPermission.value = granted
        _permissionResolved.value = true
        if (granted) {
            scope.launch { refreshMedia() }
        } else {
            _rawMedia.value = emptyList()
            _trashedMedia.value = emptyList()
            _isLoading.value = false
            _initialLoadCompleted.value = true
        }
    }

    suspend fun refreshMedia() {
        val level = PermissionHelper.getMediaAccessLevel(context)
        _accessLevel.value = level
        _permissionResolved.value = true
        if (level == com.arisu.gallery.core.common.MediaAccessLevel.NONE) {
            _hasPermission.value = false
            _rawMedia.value = emptyList()
            _trashedMedia.value = emptyList()
            _isLoading.value = false
            _initialLoadCompleted.value = true
            return
        }
        _hasPermission.value = true
        _isLoading.value = true
        runCatching {
            val media = mediaStoreRepository.queryAllMedia()
            val trash = mediaStoreRepository.queryTrashedMedia()
            _rawMedia.value = media
            _trashedMedia.value = trash
        }
        _isLoading.value = false
        _initialLoadCompleted.value = true
    }

    fun sortAlbums(albums: List<Album>, sortOrder: AlbumSortOrder): List<Album> {
        val baseComparator: Comparator<Album> = when (sortOrder) {
            AlbumSortOrder.NAME_ASC -> compareBy { it.name.lowercase(Locale.ROOT) }
            AlbumSortOrder.COUNT_DESC -> compareByDescending { it.itemCount }
            AlbumSortOrder.DATE_DESC -> compareByDescending { it.latestDateMillis }
            AlbumSortOrder.FAVOURITES_FIRST -> compareByDescending<Album> { it.isFavourite }
                .thenByDescending { it.latestDateMillis }
        }
        return albums.sortedWith(compareByDescending<Album> { it.isPinned }.then(baseComparator))
    }

    suspend fun toggleFavourite(mediaId: Long) = withContext(Dispatchers.IO) {
        val dao = database.favouriteDao()
        if (dao.isFavourite(mediaId)) {
            dao.delete(mediaId)
        } else {
            dao.insert(FavouriteEntity(mediaId))
        }
    }

    suspend fun setFavourites(mediaIds: List<Long>, favourite: Boolean) = withContext(Dispatchers.IO) {
        val dao = database.favouriteDao()
        if (favourite) {
            mediaIds.forEach { dao.insert(FavouriteEntity(it)) }
        } else {
            mediaIds.chunked(500).forEach { chunk -> dao.deleteMany(chunk) }
        }
    }

    suspend fun recordViewed(mediaId: Long) = withContext(Dispatchers.IO) {
        database.recentlyViewedDao().upsert(RecentlyViewedEntity(mediaId))
    }

    suspend fun clearRecentlyViewed() = withContext(Dispatchers.IO) {
        database.recentlyViewedDao().clear()
    }

    fun saveVideoPositionAsync(mediaId: Long, positionMs: Long, durationMs: Long) {
        scope.launch { saveVideoPosition(mediaId, positionMs, durationMs) }
    }

    suspend fun saveVideoPosition(mediaId: Long, positionMs: Long, durationMs: Long) =
        withContext(Dispatchers.IO) {
            if (durationMs <= 0L) return@withContext
            val nearEnd = positionMs >= durationMs - 2_000L
            if (nearEnd) {
                database.videoPlaybackDao().clear(mediaId)
            } else {
                database.videoPlaybackDao().upsert(
                    VideoPlaybackEntity(mediaId, positionMs, durationMs)
                )
            }
        }

    suspend fun getVideoPosition(mediaId: Long): Long = withContext(Dispatchers.IO) {
        database.videoPlaybackDao().getPosition(mediaId) ?: 0L
    }

    suspend fun createCustomAlbum(name: String, initialMediaIds: List<Long> = emptyList()): String =
        withContext(Dispatchers.IO) {
            val id = "custom_${UUID.randomUUID()}"
            database.customAlbumDao().upsertAlbum(
                CustomAlbumEntity(albumId = id, name = name.trim().ifBlank { "New Album" })
            )
            if (initialMediaIds.isNotEmpty()) {
                database.customAlbumDao().addMediaToAlbum(
                    initialMediaIds.map { CustomAlbumMediaEntity(id, it) }
                )
            }
            id
        }

    suspend fun addMediaToCustomAlbum(albumId: String, mediaIds: List<Long>) =
        withContext(Dispatchers.IO) {
            database.customAlbumDao().addMediaToAlbum(
                mediaIds.map { CustomAlbumMediaEntity(albumId, it) }
            )
        }

    suspend fun removeMediaFromCustomAlbum(albumId: String, mediaIds: List<Long>) =
        withContext(Dispatchers.IO) {
            database.customAlbumDao().removeMediaFromAlbum(albumId, mediaIds)
        }

    suspend fun deleteCustomAlbum(albumId: String) = withContext(Dispatchers.IO) {
        database.customAlbumDao().deleteAlbum(albumId)
    }

    suspend fun renameAlbum(albumId: String, isCustom: Boolean, newName: String) =
        withContext(Dispatchers.IO) {
            val cleaned = newName.trim().ifBlank { return@withContext }
            if (isCustom) {
                val existing = database.customAlbumDao().getAlbum(albumId) ?: return@withContext
                database.customAlbumDao().upsertAlbum(existing.copy(name = cleaned))
            } else {
                val existing = database.albumPreferenceDao().get(albumId)
                    ?: AlbumPreferenceEntity(bucketId = albumId)
                database.albumPreferenceDao().upsert(existing.copy(customName = cleaned))
            }
        }

    suspend fun setAlbumCover(albumId: String, isCustom: Boolean, coverUri: Uri?) =
        withContext(Dispatchers.IO) {
            val uriStr = coverUri?.toString()
            if (isCustom) {
                val existing = database.customAlbumDao().getAlbum(albumId) ?: return@withContext
                database.customAlbumDao().upsertAlbum(existing.copy(coverUri = uriStr))
            } else {
                val existing = database.albumPreferenceDao().get(albumId)
                    ?: AlbumPreferenceEntity(bucketId = albumId)
                database.albumPreferenceDao().upsert(existing.copy(customCoverUri = uriStr))
            }
        }

    suspend fun toggleAlbumFavourite(albumId: String, isCustom: Boolean) =
        withContext(Dispatchers.IO) {
            if (isCustom) {
                val existing = database.customAlbumDao().getAlbum(albumId) ?: return@withContext
                database.customAlbumDao().upsertAlbum(existing.copy(isFavourite = !existing.isFavourite))
            } else {
                val existing = database.albumPreferenceDao().get(albumId)
                    ?: AlbumPreferenceEntity(bucketId = albumId)
                database.albumPreferenceDao().upsert(existing.copy(isFavourite = !existing.isFavourite))
            }
        }

    suspend fun setAlbumHidden(albumId: String, isCustom: Boolean, hidden: Boolean) =
        withContext(Dispatchers.IO) {
            if (isCustom) {
                val existing = database.customAlbumDao().getAlbum(albumId) ?: return@withContext
                database.customAlbumDao().upsertAlbum(existing.copy(isHidden = hidden))
            } else {
                val existing = database.albumPreferenceDao().get(albumId)
                    ?: AlbumPreferenceEntity(bucketId = albumId)
                database.albumPreferenceDao().upsert(existing.copy(isHidden = hidden))
            }
        }

    suspend fun scanDuplicates(
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): List<DuplicateGroup> = withContext(Dispatchers.IO) {
        DuplicateDetector.findDuplicates(
            context = context,
            items = _rawMedia.value,
            hashDao = database.mediaHashDao(),
            onProgress = onProgress
        )
    }

    suspend fun computeStorageBreakdown(albums: List<Album>): StorageBreakdown =
        withContext(Dispatchers.IO) {
            val items = _rawMedia.value
            val photos = items.filter { !it.isVideo }
            val videos = items.filter { it.isVideo }
            val screenshots = items.filter { it.isScreenshot }
            val large = items.filter { it.isLargeFile }

            val stat = runCatching {
                StatFs(Environment.getDataDirectory().path)
            }.getOrNull()

            StorageBreakdown(
                totalMediaBytes = items.sumOf { it.sizeBytes },
                photoBytes = photos.sumOf { it.sizeBytes },
                photoCount = photos.size,
                videoBytes = videos.sumOf { it.sizeBytes },
                videoCount = videos.size,
                screenshotBytes = screenshots.sumOf { it.sizeBytes },
                screenshotCount = screenshots.size,
                largeFileBytes = large.sumOf { it.sizeBytes },
                largeFileCount = large.size,
                deviceTotalBytes = stat?.totalBytes ?: 0L,
                deviceFreeBytes = stat?.availableBytes ?: 0L,
                topAlbums = albums.sortedByDescending { it.totalSizeBytes }.take(8)
            )
        }
}
