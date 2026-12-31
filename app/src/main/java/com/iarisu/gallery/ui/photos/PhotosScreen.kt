package com.iarisu.gallery.ui.photos

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.iarisu.gallery.core.common.MediaAccessLevel
import com.iarisu.gallery.core.media.MediaOpResult
import com.iarisu.gallery.core.media.MediaOperations
import com.iarisu.gallery.data.model.MediaFilter
import com.iarisu.gallery.data.model.MediaItem
import com.iarisu.gallery.data.model.MediaSortOrder
import com.iarisu.gallery.ui.components.AlbumDestinationSheet
import com.iarisu.gallery.ui.components.GalleryEmptyState
import com.iarisu.gallery.ui.components.MediaThumbnailCell
import com.iarisu.gallery.ui.components.PermissionRequestScreen
import com.iarisu.gallery.ui.components.SortSelectionSheet
import kotlinx.coroutines.launch

@Composable
fun PhotosScreen(
    viewModel: PhotosViewModel,
    onRequestPermissions: () -> Unit,
    onOpenMedia: (MediaItem, List<MediaItem>) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val gridState = rememberLazyGridState()

    var showSortSheet by remember { mutableStateOf(false) }
    var showDestinationSheet by remember { mutableStateOf(false) }
    var pinchAccumulator by remember { mutableFloatStateOf(1f) }

    val trashLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.clearSelection()
            viewModel.refresh()
            scope.launch { snackbarHostState.showSnackbar("Moved to Recently Deleted") }
        }
    }

    BackHandler(enabled = state.isSelectionMode) {
        viewModel.clearSelection()
    }

    if (showSortSheet) {
        SortSelectionSheet(
            title = "Sort media",
            options = MediaSortOrder.entries,
            selected = state.sortOrder,
            labelOf = { it.label },
            onSelect = { viewModel.setSortOrder(it) },
            onDismiss = { showSortSheet = false }
        )
    }

    if (showDestinationSheet) {
        AlbumDestinationSheet(
            title = "Copy or add to album",
            albums = state.albums,
            onSelectAlbum = { album ->
                viewModel.copySelectedToAlbum(context, album) { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            },
            onCreateNewAlbum = { name ->
                viewModel.moveSelectedToNewAlbum(name) { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            },
            onDismiss = { showDestinationSheet = false }
        )
    }

    // Track active date label for fast-scroll pill
    val currentDateHeader by remember(state.groups) {
        derivedStateOf {
            val firstKey = gridState.layoutInfo.visibleItemsInfo
                .firstOrNull { (it.key as? String)?.startsWith("hdr_") == true }
                ?.key as? String
            if (firstKey != null) {
                state.groups.firstOrNull { "hdr_${it.dateKey}" == firstKey }?.title
            } else {
                val firstItemIdx = gridState.firstVisibleItemIndex
                var running = 0
                state.groups.firstOrNull { group ->
                    val span = 1 + group.items.size
                    val found = firstItemIdx in running until (running + span)
                    running += span
                    found
                }?.title
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (!state.hasPermission) {
            PermissionRequestScreen(onGrantClick = onRequestPermissions)
            return@Box
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Top App Bar / Contextual Selection Bar
            if (state.isSelectionMode) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { viewModel.clearSelection() }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear selection")
                        }
                        Text(
                            text = "${state.selectedIds.size} selected",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { viewModel.selectAllVisible() }) {
                            Icon(Icons.Outlined.SelectAll, contentDescription = "Select all")
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Gallery",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${state.totalCount} items",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onOpenSearch) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Search media"
                            )
                        }
                        IconButton(onClick = { showSortSheet = true }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Sort,
                                contentDescription = "Sort media"
                            )
                        }
                        IconButton(onClick = { viewModel.cycleGridColumns() }) {
                            Icon(
                                imageVector = Icons.Outlined.GridView,
                                contentDescription = "Change grid columns"
                            )
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Settings"
                            )
                        }
                    }

                    // Filter chips row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MediaFilter.entries.forEach { filter ->
                            val selected = state.selectedFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.setFilter(filter) },
                                label = {
                                    Text(
                                        text = filter.label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                shape = RoundedCornerShape(20.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                ),
                                border = null
                            )
                        }
                    }
                }
            }

            // Android 14+ partial access banner
            if (state.accessLevel == MediaAccessLevel.PARTIAL && !state.isSelectionMode) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Showing selected photos only",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onRequestPermissions) {
                            Text(
                                "Manage",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Content area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .then(
                        if (state.settings.pinchToZoomEnabled) {
                            Modifier.pointerInput(state.gridColumns) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    pinchAccumulator = 1f
                                    do {
                                        val event = awaitPointerEvent()
                                        if (event.changes.size >= 2) {
                                            val zoom = event.calculateZoom()
                                            pinchAccumulator *= zoom
                                            if (pinchAccumulator > 1.24f && state.gridColumns > 2) {
                                                viewModel.setGridColumns(state.gridColumns - 1)
                                                pinchAccumulator = 1f
                                            } else if (pinchAccumulator < 0.80f && state.gridColumns < 5) {
                                                viewModel.setGridColumns(state.gridColumns + 1)
                                                pinchAccumulator = 1f
                                            }
                                        }
                                    } while (event.changes.any { it.pressed })
                                }
                            }
                        } else Modifier
                    )
            ) {
                when {
                    state.isLoading && state.filteredItems.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    state.groups.isEmpty() -> {
                        GalleryEmptyState(
                            icon = Icons.Outlined.PhotoLibrary,
                            title = when (state.selectedFilter) {
                                MediaFilter.FAVOURITES -> "No favourites yet"
                                MediaFilter.VIDEOS -> "No videos found"
                                else -> "No media yet"
                            },
                            subtitle = when (state.selectedFilter) {
                                MediaFilter.FAVOURITES -> "Tap the heart icon on any photo or video to save it here."
                                else -> "Photos and videos saved on this device will appear automatically."
                            },
                            actionLabel = if (state.selectedFilter != MediaFilter.ALL) "Show all media" else "Refresh",
                            onAction = {
                                if (state.selectedFilter != MediaFilter.ALL) {
                                    viewModel.setFilter(MediaFilter.ALL)
                                } else {
                                    viewModel.refresh()
                                }
                            },
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    else -> {
                        val spacing = if (state.gridColumns >= 4) 2.dp else 3.dp
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(state.gridColumns),
                            contentPadding = PaddingValues(
                                start = spacing,
                                end = spacing,
                                top = 4.dp,
                                bottom = if (state.isSelectionMode) 160.dp else 104.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(spacing),
                            verticalArrangement = Arrangement.spacedBy(spacing),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            state.groups.forEach { group ->
                                item(
                                    key = "hdr_${group.dateKey}",
                                    span = { GridItemSpan(maxLineSpan) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = group.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        Text(
                                            text = "${group.items.size}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                items(
                                    items = group.items,
                                    key = { it.stableKey },
                                    contentType = { if (it.isVideo) "video" else "photo" }
                                ) { item ->
                                    MediaThumbnailCell(
                                        item = item,
                                        isSelected = item.id in state.selectedIds,
                                        selectionMode = state.isSelectionMode,
                                        showVideoDuration = state.settings.showVideoDuration,
                                        showFileName = state.settings.showFileNames,
                                        highQuality = state.settings.highQualityThumbnails,
                                        cornerRadius = if (state.gridColumns >= 4) 4.dp else 7.dp,
                                        onClick = {
                                            if (state.isSelectionMode) {
                                                viewModel.toggleSelection(item.id)
                                            } else {
                                                onOpenMedia(item, state.filteredItems)
                                            }
                                        },
                                        onLongClick = {
                                            viewModel.toggleSelection(item.id)
                                        }
                                    )
                                }
                            }
                        }

                        // Floating date pill while scrolling
                        androidx.compose.animation.AnimatedVisibility(
                            visible = gridState.isScrollInProgress && currentDateHeader != null,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 12.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                shape = RoundedCornerShape(20.dp),
                                shadowElevation = 6.dp
                            ) {
                                Text(
                                    text = currentDateHeader.orEmpty(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Contextual multi-selection action bar
        AnimatedVisibility(
            visible = state.isSelectionMode,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 92.dp)
        ) {
            val allFav = state.selectedItems.isNotEmpty() && state.selectedItems.all { it.isFavourite }
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 10.dp,
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SelectionAction(
                        icon = Icons.Outlined.Share,
                        label = "Share",
                        onClick = {
                            val intent = MediaOperations.createShareIntent(state.selectedItems)
                            if (intent != null) {
                                context.startActivity(Intent.createChooser(intent, "Share media"))
                            }
                        }
                    )
                    SelectionAction(
                        icon = if (allFav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        label = if (allFav) "Unstar" else "Favourite",
                        onClick = { viewModel.favouriteSelected(!allFav) }
                    )
                    SelectionAction(
                        icon = Icons.AutoMirrored.Outlined.DriveFileMove,
                        label = "Album",
                        onClick = { showDestinationSheet = true }
                    )
                    SelectionAction(
                        icon = Icons.Outlined.DeleteOutline,
                        label = "Delete",
                        tint = MaterialTheme.colorScheme.error,
                        onClick = {
                            viewModel.trashSelected(context) { result ->
                                when (result) {
                                    is MediaOpResult.NeedsPermission -> {
                                        trashLauncher.launch(
                                            IntentSenderRequest.Builder(result.intentSender).build()
                                        )
                                    }
                                    is MediaOpResult.Success -> {
                                        scope.launch { snackbarHostState.showSnackbar("Deleted selected media") }
                                    }
                                    is MediaOpResult.Error -> {
                                        scope.launch { snackbarHostState.showSnackbar(result.message) }
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 90.dp)
        )
    }
}

@Composable
private fun SelectionAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint
        )
    }
}
