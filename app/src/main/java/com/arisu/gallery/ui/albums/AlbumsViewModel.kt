package com.arisu.gallery.ui.albums

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.arisu.gallery.core.common.DateGrouping
import com.arisu.gallery.core.datastore.AppPreferencesDataStore
import com.arisu.gallery.core.media.MediaOpResult
import com.arisu.gallery.core.media.MediaOperations
import com.arisu.gallery.data.model.Album
import com.arisu.gallery.data.model.AlbumSortOrder
import com.arisu.gallery.data.model.AppSettings
import com.arisu.gallery.data.model.MediaItem
import com.arisu.gallery.data.model.MediaSortOrder
import com.arisu.gallery.data.repository.GalleryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AlbumsUiState(
    val visibleAlbums: List<Album> = emptyList(),
    val hiddenAlbums: List<Album> = emptyList(),
    val favouriteAlbums: List<Album> = emptyList(),
    val sortOrder: AlbumSortOrder = AlbumSortOrder.DATE_DESC,
    val columns: Int = 2,
    val albumStyle: String = "cards",
    val permissionResolved: Boolean = false,
    val hasPermission: Boolean = false,
    val isLoading: Boolean = false,
    val trashedCount: Int = 0
)

data class AlbumDetailUiState(
    val album: Album? = null,
    val items: List<MediaItem> = emptyList(),
    val selectedIds: Set<Long> = emptySet(),
    val destinationAlbums: List<Album> = emptyList(),
    val settings: AppSettings = AppSettings()
) {
    val isSelectionMode: Boolean get() = selectedIds.isNotEmpty()
    val selectedItems: List<MediaItem> get() = items.filter { it.id in selectedIds }
}

class AlbumsViewModel(
    private val repository: GalleryRepository,
    private val preferences: AppPreferencesDataStore
) : ViewModel() {

    private val detailSelectedIds = MutableStateFlow<Set<Long>>(emptySet())

    val uiState: StateFlow<AlbumsUiState> = combine(
        repository.allAlbumsFlow,
        preferences.settingsFlow,
        repository.hasPermission,
        repository.trashedMediaFlow,
        repository.isLoading
    ) { albums, settings, hasPerm, trashed, loading ->
        val pinnedIds = settings.pinnedAlbumIds
        val enriched = albums.map { it.copy(isPinned = it.id in pinnedIds) }
        val sortOrder = AlbumSortOrder.fromKey(settings.albumSortOrder)
        val sortedVisible = repository.sortAlbums(enriched.filter { !it.isHidden }, sortOrder)
        val hidden = enriched.filter { it.isHidden }
        val favs = sortedVisible.filter { it.isFavourite }
        AlbumsUiState(
            visibleAlbums = sortedVisible,
            hiddenAlbums = hidden,
            favouriteAlbums = favs,
            sortOrder = sortOrder,
            columns = settings.albumGridColumns,
            albumStyle = settings.albumStyle,
            permissionResolved = repository.permissionResolved.value,
            hasPermission = hasPerm,
            isLoading = loading,
            trashedCount = trashed.size
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        AlbumsUiState(
            permissionResolved = repository.permissionResolved.value,
            hasPermission = repository.hasPermission.value,
            isLoading = repository.isLoading.value
        )
    )

    fun toggleAlbumPinned(album: Album) {
        viewModelScope.launch { preferences.togglePinnedAlbum(album.id) }
    }

    fun observeAlbumDetail(albumId: String): StateFlow<AlbumDetailUiState> = combine(
        repository.allAlbumsFlow,
        repository.allMediaFlow,
        repository.customAlbumMediaFlow,
        detailSelectedIds,
        preferences.settingsFlow
    ) { albums, allMedia, customMappings, selected, settings ->
        val album = albums.firstOrNull { it.id == albumId }
        val rawItems = if (album?.isCustom == true) {
            val memberIds = customMappings[albumId].orEmpty()
            allMedia.filter { it.id in memberIds }
        } else {
            allMedia.filter { it.bucketId == albumId }
        }
        val sortedItems = DateGrouping.sortMedia(rawItems, MediaSortOrder.fromKey(settings.mediaSortOrder))
        AlbumDetailUiState(
            album = album,
            items = sortedItems,
            selectedIds = selected.intersect(sortedItems.map { it.id }.toSet()),
            destinationAlbums = albums.filter { !it.isHidden && it.id != albumId },
            settings = settings
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AlbumDetailUiState())

    fun setAlbumSortOrder(order: AlbumSortOrder) {
        viewModelScope.launch { preferences.setAlbumSortOrder(order.key) }
    }

    fun toggleAlbumGridColumns() {
        viewModelScope.launch {
            val next = if (uiState.value.columns == 2) 3 else 2
            preferences.setAlbumGridColumns(next)
        }
    }

    fun createAlbum(name: String) {
        viewModelScope.launch { repository.createCustomAlbum(name) }
    }

    fun renameAlbum(album: Album, newName: String) {
        viewModelScope.launch { repository.renameAlbum(album.id, album.isCustom, newName) }
    }

    fun toggleAlbumFavourite(album: Album) {
        viewModelScope.launch { repository.toggleAlbumFavourite(album.id, album.isCustom) }
    }

    fun setAlbumHidden(album: Album, hidden: Boolean) {
        viewModelScope.launch { repository.setAlbumHidden(album.id, album.isCustom, hidden) }
    }

    fun setAlbumCover(album: Album, coverUri: Uri?) {
        viewModelScope.launch { repository.setAlbumCover(album.id, album.isCustom, coverUri) }
    }

    fun deleteCustomAlbum(album: Album) {
        if (!album.isCustom) return
        viewModelScope.launch { repository.deleteCustomAlbum(album.id) }
    }

    fun toggleDetailSelection(mediaId: Long) {
        val current = detailSelectedIds.value
        detailSelectedIds.value = if (mediaId in current) current - mediaId else current + mediaId
    }

    fun clearDetailSelection() {
        detailSelectedIds.value = emptySet()
    }

    fun removeFromCustomAlbum(album: Album, mediaIds: List<Long>) {
        if (!album.isCustom) return
        viewModelScope.launch {
            repository.removeMediaFromCustomAlbum(album.id, mediaIds)
            detailSelectedIds.value = emptySet()
        }
    }

    fun copyToAlbum(context: Context, items: List<MediaItem>, target: Album, onDone: (String) -> Unit) {
        viewModelScope.launch {
            if (target.isCustom) {
                repository.addMediaToCustomAlbum(target.id, items.map { it.id })
                detailSelectedIds.value = emptySet()
                onDone("Added ${items.size} item(s) to ${target.name}")
            } else {
                MediaOperations.copyMediaToFolder(context, items, target.relativePath.ifBlank { target.name })
                    .onSuccess { count ->
                        repository.refreshMedia()
                        detailSelectedIds.value = emptySet()
                        onDone("Copied $count item(s) to ${target.name}")
                    }
                    .onFailure { onDone(it.message ?: "Copy failed") }
            }
        }
    }

    fun createAndAdd(name: String, mediaIds: List<Long>, onDone: (String) -> Unit) {
        viewModelScope.launch {
            repository.createCustomAlbum(name, mediaIds)
            detailSelectedIds.value = emptySet()
            onDone("Created \"$name\"")
        }
    }

    fun trashItems(context: Context, items: List<MediaItem>, onResult: (MediaOpResult) -> Unit) {
        viewModelScope.launch {
            val res = MediaOperations.moveToTrash(context, items)
            if (res is MediaOpResult.Success) {
                detailSelectedIds.value = emptySet()
                repository.refreshMedia()
            }
            onResult(res)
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
            AlbumsViewModel(repository, preferences) as T
    }
}
