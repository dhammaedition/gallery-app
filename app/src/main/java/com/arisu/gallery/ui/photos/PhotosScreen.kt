package com.arisu.gallery.ui.photos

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
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.arisu.gallery.R
import com.arisu.gallery.core.common.MediaAccessLevel
import com.arisu.gallery.core.media.MediaOpResult
import com.arisu.gallery.core.media.MediaOperations
import com.arisu.gallery.core.theme.GalleryRadii
import com.arisu.gallery.core.theme.GallerySpacing
import com.arisu.gallery.data.model.MediaFilter
import com.arisu.gallery.data.model.MediaItem
import com.arisu.gallery.data.model.MediaSortOrder
import com.arisu.gallery.ui.components.AlbumDestinationSheet
import com.arisu.gallery.ui.components.ConfirmDialog
import com.arisu.gallery.ui.components.GalleryEmptyState
import com.arisu.gallery.ui.components.MediaThumbnailCell
import com.arisu.gallery.ui.components.PermissionRequestScreen
import com.arisu.gallery.ui.components.SortSelectionSheet
import kotlinx.coroutines.launch

@Composable
fun PhotosScreen(
    viewModel: PhotosViewModel,
    onRequestPermissions: () -> Unit,
    onOpenAppSettings: () -> Unit = {},
    isPermissionPermanentlyDenied: Boolean = false,
    onOpenMedia: (MediaItem, List<MediaItem>) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenDiscover: () -> Unit,
    onOpenPrivateVault: () -> Unit,
    onOpenFavourites: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenHiddenAlbums: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val gridState = rememberLazyGridState()

    var showSortSheet by remember { mutableStateOf(false) }
    var showDestinationSheet by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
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

    if (showDeleteConfirm && state.selectedItems.isNotEmpty()) {
        ConfirmDialog(
            title = "Move ${state.selectedItems.size} item(s) to Trash?",
            message = "Selected photos and videos will be moved to Recently Deleted where you can restore them.",
            confirmLabel = "Move to Trash",
            destructive = true,
            onDismiss = { showDeleteConfirm = false },
            onConfirm = {
                showDeleteConfirm = false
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

    val currentDateHeader by remember(state.groups, state.settings.dateGroupingEnabled) {
        derivedStateOf {
            if (!state.settings.dateGroupingEnabled) return@derivedStateOf null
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

    val gridSpacing = if (state.settings.gridSpacingMode == "comfortable") {
        GallerySpacing.gridComfortable
    } else {
        GallerySpacing.gridCompact
    }
    val thumbRadius = state.settings.thumbnailCornerRadiusDp.dp

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        if (!state.permissionResolved) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = MaterialTheme.colorScheme.primary
            )
            return@Box
        }
        if (!state.hasPermission) {
            PermissionRequestScreen(
                onGrantClick = onRequestPermissions,
                isPermanentlyDenied = isPermissionPermanentlyDenied,
                onOpenSettings = onOpenAppSettings
            )
            return@Box
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Minimal AMOLED Top App Bar / Contextual Selection Bar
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
                            .height(58.dp)
                            .padding(horizontal = GallerySpacing.xs),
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
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .padding(start = GallerySpacing.lg, end = GallerySpacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${state.totalCount} items",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onOpenSearch) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = stringResource(R.string.action_search),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Box {
                            IconButton(onClick = { showMoreMenu = true }) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = stringResource(R.string.action_more_options),
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false },
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_sort)) },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Sort, null) },
                                    onClick = {
                                        showMoreMenu = false
                                        showSortSheet = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("${stringResource(R.string.action_grid_columns)} (${state.gridColumns})") },
                                    leadingIcon = { Icon(Icons.Outlined.GridView, null) },
                                    onClick = {
                                        showMoreMenu = false
                                        viewModel.cycleGridColumns()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_refresh)) },
                                    leadingIcon = { Icon(Icons.Outlined.Refresh, null) },
                                    onClick = {
                                        showMoreMenu = false
                                        viewModel.refresh()
                                    }
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.filter_favourites)) },
                                    leadingIcon = { Icon(Icons.Outlined.FavoriteBorder, null) },
                                    onClick = {
                                        showMoreMenu = false
                                        onOpenFavourites()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_discover_tools)) },
                                    leadingIcon = { Icon(Icons.Outlined.AutoAwesome, null) },
                                    onClick = {
                                        showMoreMenu = false
                                        onOpenDiscover()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_private_vault)) },
                                    leadingIcon = { Icon(Icons.Outlined.Lock, null) },
                                    onClick = {
                                        showMoreMenu = false
                                        onOpenPrivateVault()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_hidden_excluded)) },
                                    leadingIcon = { Icon(Icons.Outlined.VisibilityOff, null) },
                                    onClick = {
                                        showMoreMenu = false
                                        onOpenHiddenAlbums()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_recently_deleted)) },
                                    leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null) },
                                    onClick = {
                                        showMoreMenu = false
                                        onOpenTrash()
                                    }
                                )
                            }
                        }
                    }

                    // Minimal Filter chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = GallerySpacing.lg, vertical = GallerySpacing.xs),
                        horizontalArrangement = Arrangement.spacedBy(GallerySpacing.sm)
                    ) {
                        MediaFilter.entries.forEach { filter ->
                            val selected = state.selectedFilter == filter
                            val label = when (filter) {
                                MediaFilter.ALL -> stringResource(R.string.filter_all)
                                MediaFilter.PHOTOS -> stringResource(R.string.filter_photos)
                                MediaFilter.VIDEOS -> stringResource(R.string.filter_videos)
                                MediaFilter.RECENT -> stringResource(R.string.filter_recent)
                                MediaFilter.MODIFIED -> "Modified"
                                MediaFilter.FAVOURITES -> stringResource(R.string.filter_favourites)
                            }
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.setFilter(filter) },
                                label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                shape = RoundedCornerShape(GalleryRadii.pill),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = com.arisu.gallery.core.theme.LiquidGlass.surfaceColor(elevated = false),
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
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
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(GalleryRadii.md),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = GallerySpacing.lg, vertical = GallerySpacing.xs)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = GallerySpacing.md, vertical = GallerySpacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Showing selected photos only",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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

            // Main photo grid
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
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.5.dp
                            )
                        }
                    }

                    state.groups.isEmpty() -> {
                        GalleryEmptyState(
                            icon = Icons.Outlined.PhotoLibrary,
                            title = when (state.selectedFilter) {
                                MediaFilter.FAVOURITES -> stringResource(R.string.empty_favourites_title)
                                MediaFilter.VIDEOS -> stringResource(R.string.empty_videos_title)
                                MediaFilter.RECENT -> stringResource(R.string.empty_recent_title)
                                else -> stringResource(R.string.empty_photos_title)
                            },
                            subtitle = when (state.selectedFilter) {
                                MediaFilter.FAVOURITES -> "Tap the heart icon on any photo or video to keep it here."
                                MediaFilter.RECENT -> "Items added in the last 30 days will appear here."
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
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(state.gridColumns),
                            contentPadding = PaddingValues(
                                start = gridSpacing,
                                end = gridSpacing,
                                top = GallerySpacing.xs,
                                bottom = if (state.isSelectionMode) 160.dp else 104.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(gridSpacing),
                            verticalArrangement = Arrangement.spacedBy(gridSpacing),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            state.groups.forEach { group ->
                                if (state.settings.dateGroupingEnabled) {
                                    item(
                                        key = "hdr_${group.dateKey}",
                                        span = { GridItemSpan(maxLineSpan) }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(
                                                    start = GallerySpacing.md,
                                                    end = GallerySpacing.md,
                                                    top = GallerySpacing.lg,
                                                    bottom = GallerySpacing.xs
                                                ),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = group.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onBackground
                                            )
                                            Text(
                                                text = "${group.items.size}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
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
                                        cornerRadius = thumbRadius,
                                        onClick = {
                                            if (state.isSelectionMode) {
                                                viewModel.toggleSelection(item.id)
                                            } else {
                                                onOpenMedia(item, state.filteredItems)
                                            }
                                        },
                                        onLongClick = { viewModel.toggleSelection(item.id) }
                                    )
                                }
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = gridState.isScrollInProgress && currentDateHeader != null,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = GallerySpacing.md)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                                shape = RoundedCornerShape(GalleryRadii.pill)
                            ) {
                                Text(
                                    text = currentDateHeader.orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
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
                .padding(horizontal = GallerySpacing.lg, vertical = 88.dp)
        ) {
            val allFav = state.selectedItems.isNotEmpty() && state.selectedItems.all { it.isFavourite }
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(GalleryRadii.xxl),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = GallerySpacing.sm, vertical = GallerySpacing.sm),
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
                        tint = if (allFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        onClick = { viewModel.favouriteSelected(!allFav) }
                    )
                    SelectionAction(
                        icon = Icons.AutoMirrored.Outlined.DriveFileMove,
                        label = "Album",
                        onClick = { showDestinationSheet = true }
                    )
                    SelectionAction(
                        icon = Icons.Outlined.DeleteOutline,
                        label = stringResource(R.string.action_delete),
                        tint = MaterialTheme.colorScheme.error,
                        onClick = { showDeleteConfirm = true }
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 86.dp)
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
