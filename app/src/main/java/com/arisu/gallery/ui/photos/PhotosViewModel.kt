package com.arisu.gallery.ui.photos

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.arisu.gallery.core.common.DateGrouping
import com.arisu.gallery.core.common.MediaAccessLevel
import com.arisu.gallery.core.datastore.AppPreferencesDataStore
import com.arisu.gallery.core.media.MediaOpResult
import com.arisu.gallery.core.media.MediaOperations
import com.arisu.gallery.data.model.Album
import com.arisu.gallery.data.model.AppSettings
import com.arisu.gallery.data.model.MediaDateGroup
import com.arisu.gallery.data.model.MediaFilter
import com.arisu.gallery.data.model.MediaItem
import com.arisu.gallery.data.model.MediaSortOrder
import com.arisu.gallery.data.repository.GalleryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PhotosUiState(
    val groups: List<MediaDateGroup> = emptyList(),
    val filteredItems: List<MediaItem> = emptyList(),
    val totalCount: Int = 0,
    val selectedFilter: MediaFilter = MediaFilter.ALL,
    val sortOrder: MediaSortOrder = MediaSortOrder.DATE_DESC,
    val gridColumns: Int = 3,
    val selectedIds: Set<Long> = emptySet(),
    val albums: List<Album> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val isLoading: Boolean = false,
    val permissionResolved: Boolean = false,
    val hasPermission: Boolean = false,
    val accessLevel: MediaAccessLevel = MediaAccessLevel.NONE
) {
    val isSelectionMode: Boolean get() = selectedIds.isNotEmpty()
    val selectedItems: List<MediaItem> get() = filteredItems.filter { it.id in selectedIds }
}

class PhotosViewModel(
    private val repository: GalleryRepository,
    private val preferences: AppPreferencesDataStore
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(MediaFilter.ALL)
    private val selectedIds = MutableStateFlow<Set<Long>>(emptySet())

    private val mediaAndFilterFlow = combine(
        repository.visibleMediaFlow,
        selectedFilter,
        selectedIds
    ) { media, filter, selIds -> Triple(media, filter, selIds) }

    private val statusFlow = combine(
        repository.isLoading,
        repository.permissionResolved,
        repository.hasPermission,
        repository.accessLevel
    ) { loading, resolved, hasPerm, access -> arrayOf<Any>(loading, resolved, hasPerm, access) }

    val uiState: StateFlow<PhotosUiState> = combine(
        mediaAndFilterFlow,
        preferences.settingsFlow,
        repository.allAlbumsFlow,
        statusFlow
    ) { (media, filter, selIds), settings, albums, status ->
        val isLoading = status[0] as Boolean
        val resolved = status[1] as Boolean
        val hasPerm = status[2] as Boolean
        val accessLevel = status[3] as MediaAccessLevel

        // Honour Settings -> Gallery visibility preferences (Videos / Screenshots)
        val baseMedia = media.filter { item ->
            val videoAllowed = settings.showVideosInPhotos || !item.isVideo || filter == MediaFilter.VIDEOS
            val screenshotAllowed = settings.showScreenshotsInPhotos || !item.isScreenshot
            videoAllowed && screenshotAllowed
        }

        val thirtyDaysAgoMs = System.currentTimeMillis() - 30L * 86_400_000L
        val sortOrder = if (filter == MediaFilter.MODIFIED) {
            MediaSortOrder.MODIFIED_DESC
        } else {
            MediaSortOrder.fromKey(settings.mediaSortOrder)
        }
        val filtered = when (filter) {
            MediaFilter.ALL -> baseMedia
            MediaFilter.PHOTOS -> baseMedia.filter { !it.isVideo }
            MediaFilter.VIDEOS -> media.filter { it.isVideo }
            MediaFilter.RECENT -> baseMedia.filter { it.effectiveDateMillis >= thirtyDaysAgoMs }
            MediaFilter.MODIFIED -> baseMedia.filter { it.dateModifiedSeconds * 1000L >= thirtyDaysAgoMs }
            MediaFilter.FAVOURITES -> baseMedia.filter { it.isFavourite }
        }
        val sorted = DateGrouping.sortMedia(filtered, sortOrder)
        val useDateHeaders = settings.dateGroupingEnabled &&
            (sortOrder == MediaSortOrder.DATE_DESC || sortOrder == MediaSortOrder.DATE_ASC)
        val groups = if (useDateHeaders) {
            DateGrouping.groupByDate(sorted)
        } else {
            if (sorted.isEmpty()) emptyList() else listOf(MediaDateGroup("all", sortOrder.label, sorted))
        }

        val validSelection = selIds.intersect(sorted.map { it.id }.toSet())

        PhotosUiState(
            groups = groups,
            filteredItems = sorted,
            totalCount = baseMedia.size,
            selectedFilter = filter,
            sortOrder = sortOrder,
            gridColumns = settings.gridColumns,
            selectedIds = validSelection,
            albums = albums.filter { !it.isHidden },
            settings = settings,
            isLoading = isLoading,
            permissionResolved = resolved,
            hasPermission = hasPerm,
            accessLevel = accessLevel
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        PhotosUiState(
            isLoading = repository.isLoading.value,
            permissionResolved = repository.permissionResolved.value,
            hasPermission = repository.hasPermission.value,
            accessLevel = repository.accessLevel.value
        )
    )

    fun setFilter(filter: MediaFilter) {
        selectedFilter.value = filter
    }

    fun setSortOrder(order: MediaSortOrder) {
        viewModelScope.launch { preferences.setMediaSortOrder(order.key) }
    }

    fun setGridColumns(columns: Int) {
        viewModelScope.launch { preferences.setGridColumns(columns.coerceIn(2, 5)) }
    }

    fun cycleGridColumns() {
        val current = uiState.value.gridColumns
        val next = when (current) {
            2 -> 3
            3 -> 4
            4 -> 5
            else -> 2
        }
        setGridColumns(next)
    }

    fun toggleSelection(mediaId: Long) {
        val current = selectedIds.value
        selectedIds.value = if (mediaId in current) current - mediaId else current + mediaId
    }

    fun selectAllVisible() {
        selectedIds.value = uiState.value.filteredItems.map { it.id }.toSet()
    }

    fun clearSelection() {
        selectedIds.value = emptySet()
    }

    fun favouriteSelected(favourite: Boolean) {
        val ids = selectedIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.setFavourites(ids, favourite)
            selectedIds.value = emptySet()
        }
    }

    fun copySelectedToAlbum(context: Context, album: Album, onDone: (String) -> Unit) {
        val items = uiState.value.selectedItems
        if (items.isEmpty()) return
        viewModelScope.launch {
            if (album.isCustom) {
                repository.addMediaToCustomAlbum(album.id, items.map { it.id })
                selectedIds.value = emptySet()
                onDone("Added ${items.size} item(s) to ${album.name}")
            } else {
                val targetFolder = album.relativePath.ifBlank { album.name }
                MediaOperations.copyMediaToFolder(context, items, targetFolder)
                    .onSuccess { count ->
                        repository.refreshMedia()
                        selectedIds.value = emptySet()
                        onDone("Copied $count item(s) to ${album.name}")
                    }
                    .onFailure { onDone(it.message ?: "Copy failed") }
            }
        }
    }

    fun moveSelectedToNewAlbum(name: String, onDone: (String) -> Unit) {
        val ids = selectedIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.createCustomAlbum(name, ids)
            selectedIds.value = emptySet()
            onDone("Created \"$name\" with ${ids.size} item(s)")
        }
    }

    fun trashSelected(context: Context, onResult: (MediaOpResult) -> Unit) {
        val items = uiState.value.selectedItems
        if (items.isEmpty()) return
        viewModelScope.launch {
            val result = MediaOperations.moveToTrash(context, items)
            if (result is MediaOpResult.Success) {
                selectedIds.value = emptySet()
                repository.refreshMedia()
            }
            onResult(result)
        }
    }

    fun refresh() {
        viewModelScope.launch { repository.refreshMedia() }
    }

    class Factory(
        private val repository: GalleryRepository,
        private val preferences: AppPreferencesDataStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            PhotosViewModel(repository, preferences) as T
    }
}
