package com.arisu.gallery.ui.discover

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.arisu.gallery.core.common.FormatUtils
import com.arisu.gallery.core.media.MediaOpResult
import com.arisu.gallery.core.media.MediaOperations
import com.arisu.gallery.data.model.DiscoverCategorySummary
import com.arisu.gallery.data.model.DiscoverCategoryType
import com.arisu.gallery.data.model.DuplicateGroup
import com.arisu.gallery.data.model.MediaItem
import com.arisu.gallery.data.repository.GalleryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CalendarMonthGroup(
    val monthLabel: String,
    val items: List<MediaItem>
)

data class DuplicateScanState(
    val isScanning: Boolean = false,
    val progressCurrent: Int = 0,
    val progressTotal: Int = 0,
    val groups: List<DuplicateGroup> = emptyList(),
    val hasScanned: Boolean = false
)

class DiscoverViewModel(
    private val repository: GalleryRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _duplicateState = MutableStateFlow(DuplicateScanState())
    val duplicateState: StateFlow<DuplicateScanState> = _duplicateState

    val categories: StateFlow<List<DiscoverCategorySummary>> = repository.discoverCategoriesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val hasPermission: StateFlow<Boolean> = repository.hasPermission
    val permissionResolved: StateFlow<Boolean> = repository.permissionResolved

    val searchResults: StateFlow<List<MediaItem>> = combine(
        repository.visibleMediaFlow,
        _searchQuery
    ) { media, query ->
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@combine emptyList()
        val q = trimmed.lowercase()
        media.filter { item ->
            item.displayName.lowercase().contains(q) ||
                item.bucketName.lowercase().contains(q) ||
                item.relativePath.lowercase().contains(q) ||
                item.mimeType.lowercase().contains(q) ||
                (item.effectiveDateMillis > 0L && FormatUtils.formatDateShort(item.effectiveDateMillis).lowercase().contains(q)) ||
                (item.effectiveDateMillis > 0L && FormatUtils.formatMonthYear(item.effectiveDateMillis).lowercase().contains(q)) ||
                ((q == "video" || q == "videos") && item.isVideo) ||
                ((q == "photo" || q == "photos" || q == "image" || q == "images") && !item.isVideo) ||
                ((q == "camera") && item.isCameraItem) ||
                ((q == "download" || q == "downloads") && item.isDownloadItem) ||
                ((q == "screenshot" || q == "screenshots") && item.isScreenshot) ||
                ((q == "favourite" || q == "favourites" || q == "favorite" || q == "favorites") && item.isFavourite)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val calendarGroups: StateFlow<List<CalendarMonthGroup>> = repository.visibleMediaFlow
        .let { flow ->
            kotlinx.coroutines.flow.flow {
                flow.collect { media ->
                    val grouped = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                        media.sortedByDescending { it.effectiveDateMillis }
                            .groupBy { FormatUtils.formatMonthYear(it.effectiveDateMillis) }
                            .map { (month, list) -> CalendarMonthGroup(month, list) }
                    }
                    emit(grouped)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun observeCategory(type: DiscoverCategoryType): StateFlow<List<MediaItem>> = combine(
        repository.visibleMediaFlow,
        repository.recentlyViewedIdsFlow
    ) { media, recentIds ->
        val thirtyDaysAgoMs = System.currentTimeMillis() - 30L * 86_400_000L
        val byId = media.associateBy { it.id }
        when (type) {
            DiscoverCategoryType.CAMERA -> media.filter { it.isCameraItem }
            DiscoverCategoryType.SCREENSHOTS -> media.filter { it.isScreenshot }
            DiscoverCategoryType.DOWNLOADS -> media.filter { it.isDownloadItem }
            DiscoverCategoryType.SELFIES -> media.filter { it.isSelfieCandidate }
            DiscoverCategoryType.DOCUMENTS -> media.filter { it.isDocumentCandidate }
            DiscoverCategoryType.VIDEOS -> media.filter { it.isVideo }
            DiscoverCategoryType.LARGE_FILES -> media.filter { it.isLargeFile }.sortedByDescending { it.sizeBytes }
            DiscoverCategoryType.RECENTLY_ADDED -> media.filter { it.effectiveDateMillis >= thirtyDaysAgoMs }
            DiscoverCategoryType.RECENTLY_VIEWED -> recentIds.mapNotNull { byId[it] }
            DiscoverCategoryType.FAVOURITES -> media.filter { it.isFavourite }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun startDuplicateScan() {
        if (_duplicateState.value.isScanning) return
        viewModelScope.launch {
            _duplicateState.value = DuplicateScanState(isScanning = true)
            val groups = repository.scanDuplicates { cur, total ->
                _duplicateState.value = _duplicateState.value.copy(
                    isScanning = true,
                    progressCurrent = cur,
                    progressTotal = total
                )
            }
            _duplicateState.value = DuplicateScanState(
                isScanning = false,
                groups = groups,
                hasScanned = true
            )
        }
    }

    fun trashDuplicateItems(context: Context, items: List<MediaItem>, onResult: (MediaOpResult) -> Unit) {
        viewModelScope.launch {
            val res = MediaOperations.moveToTrash(context, items)
            if (res is MediaOpResult.Success) {
                repository.refreshMedia()
                startDuplicateScan()
            }
            onResult(res)
        }
    }

    fun clearRecentlyViewed() {
        viewModelScope.launch { repository.clearRecentlyViewed() }
    }

    fun refresh() {
        viewModelScope.launch { repository.refreshMedia() }
    }

    class Factory(private val repository: GalleryRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            DiscoverViewModel(repository) as T
    }
}
