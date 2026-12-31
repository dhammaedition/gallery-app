package com.iarisu.gallery.ui.viewer

import com.iarisu.gallery.data.model.MediaItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-memory handoff for large media lists opened in PhotoViewer or VideoPlayer,
 * avoiding Android Binder / SavedState size limits.
 */
object ViewerSession {
    private val _items = MutableStateFlow<List<MediaItem>>(emptyList())
    val items: StateFlow<List<MediaItem>> = _items.asStateFlow()

    private var _initialIndex: Int = 0
    val initialIndex: Int get() = _initialIndex

    fun open(clickedItem: MediaItem, list: List<MediaItem>) {
        val safeList = if (list.isEmpty()) listOf(clickedItem) else list
        _items.value = safeList
        _initialIndex = safeList.indexOfFirst { it.id == clickedItem.id }.coerceAtLeast(0)
    }

    fun updateItems(updated: List<MediaItem>) {
        _items.value = updated
    }
}
