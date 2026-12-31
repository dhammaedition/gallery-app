package com.arisu.gallery.ui.discover

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.arisu.gallery.core.common.FormatUtils
import com.arisu.gallery.core.media.MediaOpResult
import com.arisu.gallery.data.model.DiscoverCategoryType
import com.arisu.gallery.data.model.MediaItem
import com.arisu.gallery.ui.components.GalleryEmptyState
import com.arisu.gallery.ui.components.MediaThumbnailCell
import kotlinx.coroutines.launch

@Composable
fun SearchScreen(
    viewModel: DiscoverViewModel,
    preferences: com.arisu.gallery.core.datastore.AppPreferencesDataStore,
    onBack: () -> Unit,
    onOpenMedia: (MediaItem, List<MediaItem>) -> Unit
) {
    val query by viewModel.searchQuery.collectAsState()
    val results by viewModel.searchResults.collectAsState()
    val settings by preferences.settingsFlow.collectAsState(initial = com.arisu.gallery.data.model.AppSettings())
    val scope = rememberCoroutineScope()
    val quickTags = listOf("Camera", "Screenshots", "Videos", "Photos", "Favourite", "2026", "Downloads")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            OutlinedTextField(
                value = query,
                onValueChange = { viewModel.updateSearchQuery(it) },
                placeholder = { Text("Filename, album, type, date…") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    imeAction = androidx.compose.ui.text.input.ImeAction.Search
                ),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                    onSearch = {
                        if (query.trim().length >= 2) {
                            scope.launch { preferences.addRecentSearch(query) }
                        }
                    }
                ),
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
        }

        if (query.isBlank()) {
            // Persisted Recent Searches
            if (settings.recentSearches.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.arisu.gallery.R.string.search_recent_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = { scope.launch { preferences.clearRecentSearches() } }) {
                        Text(
                            androidx.compose.ui.res.stringResource(com.arisu.gallery.R.string.search_clear_all),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    settings.recentSearches.forEach { term ->
                        FilterChip(
                            selected = false,
                            onClick = { viewModel.updateSearchQuery(term) },
                            label = { Text(term, style = MaterialTheme.typography.labelMedium) },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Remove $term",
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { scope.launch { preferences.removeRecentSearch(term) } }
                                )
                            },
                            shape = RoundedCornerShape(20.dp),
                            border = null
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            Text(
                text = "Suggestions",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickTags.forEach { tag ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            viewModel.updateSearchQuery(tag)
                            scope.launch { preferences.addRecentSearch(tag) }
                        },
                        label = { Text(tag, style = MaterialTheme.typography.labelMedium) },
                        shape = RoundedCornerShape(20.dp),
                        border = null
                    )
                }
            }
            GalleryEmptyState(
                icon = Icons.Outlined.Search,
                title = androidx.compose.ui.res.stringResource(com.arisu.gallery.R.string.search_empty_title),
                subtitle = androidx.compose.ui.res.stringResource(com.arisu.gallery.R.string.search_empty_sub)
            )
        } else if (results.isEmpty()) {
            GalleryEmptyState(
                icon = Icons.Outlined.Search,
                title = androidx.compose.ui.res.stringResource(com.arisu.gallery.R.string.search_no_results_title),
                subtitle = androidx.compose.ui.res.stringResource(com.arisu.gallery.R.string.search_no_results_sub)
            )
        } else {
            Text(
                text = "${results.size} result(s)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(settings.gridColumns),
                contentPadding = PaddingValues(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(results, key = { it.stableKey }) { item ->
                    MediaThumbnailCell(
                        item = item,
                        isSelected = false,
                        selectionMode = false,
                        showVideoDuration = settings.showVideoDuration,
                        showFileName = settings.showFileNames,
                        highQuality = settings.highQualityThumbnails,
                        cornerRadius = settings.thumbnailCornerRadiusDp.dp,
                        onClick = {
                            scope.launch { preferences.addRecentSearch(query) }
                            onOpenMedia(item, results)
                        },
                        onLongClick = { onOpenMedia(item, results) }
                    )
                }
            }
        }
    }
}

@Composable
fun DiscoverCollectionScreen(
    categoryType: DiscoverCategoryType,
    viewModel: DiscoverViewModel,
    onBack: () -> Unit,
    onOpenMedia: (MediaItem, List<MediaItem>) -> Unit
) {
    val flow = remember(categoryType) { viewModel.observeCategory(categoryType) }
    val items by flow.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(categoryType.title, style = MaterialTheme.typography.titleLarge)
                Text(
                    "${items.size} items • ${categoryType.subtitle}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (categoryType == DiscoverCategoryType.RECENTLY_VIEWED && items.isNotEmpty()) {
                TextButton(onClick = { viewModel.clearRecentlyViewed() }) {
                    Text("Clear")
                }
            }
        }

        if (items.isEmpty()) {
            GalleryEmptyState(
                icon = Icons.Outlined.Search,
                title = "Nothing here yet",
                subtitle = "Items matching \"${categoryType.title}\" will appear automatically."
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(start = 3.dp, end = 3.dp, top = 4.dp, bottom = 36.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(items, key = { it.stableKey }) { item ->
                    MediaThumbnailCell(
                        item = item,
                        isSelected = false,
                        selectionMode = false,
                        showVideoDuration = true,
                        showFileName = false,
                        highQuality = false,
                        onClick = { onOpenMedia(item, items) },
                        onLongClick = { onOpenMedia(item, items) }
                    )
                }
            }
        }
    }
}

@Composable
fun CalendarTimelineScreen(
    viewModel: DiscoverViewModel,
    onBack: () -> Unit,
    onOpenMedia: (MediaItem, List<MediaItem>) -> Unit
) {
    val groups by viewModel.calendarGroups.collectAsState()
    val flatItems = remember(groups) { groups.flatMap { it.items } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                androidx.compose.ui.res.stringResource(com.arisu.gallery.R.string.calendar_title),
                style = MaterialTheme.typography.titleLarge
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            contentPadding = PaddingValues(start = 6.dp, end = 6.dp, bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            groups.forEach { month ->
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = month.monthLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${month.items.size} items",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(month.items, key = { it.stableKey }) { item ->
                    MediaThumbnailCell(
                        item = item,
                        isSelected = false,
                        selectionMode = false,
                        showVideoDuration = true,
                        showFileName = false,
                        highQuality = false,
                        cornerRadius = 6.dp,
                        onClick = { onOpenMedia(item, flatItems) },
                        onLongClick = { onOpenMedia(item, flatItems) }
                    )
                }
            }
        }
    }
}

@Composable
fun DuplicatesScreen(
    viewModel: DiscoverViewModel,
    onBack: () -> Unit,
    onOpenMedia: (MediaItem, List<MediaItem>) -> Unit
) {
    val state by viewModel.duplicateState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val trashLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.refresh()
            viewModel.startDuplicateScan()
        }
    }

    LaunchedEffect(Unit) {
        if (!state.hasScanned && !state.isScanning) {
            viewModel.startDuplicateScan()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    androidx.compose.ui.res.stringResource(com.arisu.gallery.R.string.duplicates_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = { viewModel.startDuplicateScan() },
                    enabled = !state.isScanning
                ) {
                    Text("Rescan")
                }
            }

            if (state.isScanning) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Scanning locally with perceptual hashing…",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(12.dp))
                    val progress = if (state.progressTotal > 0) {
                        state.progressCurrent.toFloat() / state.progressTotal.toFloat()
                    } else 0f
                    LinearProgressIndicator(
                        progress = { progress },
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "${state.progressCurrent} / ${state.progressTotal} photos analysed",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (state.groups.isEmpty()) {
                GalleryEmptyState(
                    icon = Icons.Outlined.FileCopy,
                    title = "No duplicates detected",
                    subtitle = "Your photo library looks clean! All comparisons happen offline on this device.",
                    actionLabel = "Scan again",
                    onAction = { viewModel.startDuplicateScan() }
                )
            } else {
                val totalReclaim = state.groups.sumOf { it.totalReclaimableBytes }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                "${state.groups.size} similar group(s)",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "Up to ${FormatUtils.formatBytes(totalReclaim)} reclaimable",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.groups, key = { it.groupId }) { group ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Group #${group.groupId} • ${group.items.size} photos",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Button(
                                        onClick = {
                                            val extras = group.items.drop(1)
                                            viewModel.trashDuplicateItems(context, extras) { res ->
                                                if (res is MediaOpResult.NeedsPermission) {
                                                    trashLauncher.launch(
                                                        IntentSenderRequest.Builder(res.intentSender).build()
                                                    )
                                                } else if (res is MediaOpResult.Error) {
                                                    scope.launch { snackbarHostState.showSnackbar(res.message) }
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Keep best", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    group.items.forEachIndexed { idx, item ->
                                        Column(
                                            modifier = Modifier
                                                .width(104.dp)
                                                .clickable { onOpenMedia(item, group.items) }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                            ) {
                                                AsyncImage(
                                                    model = item.uri,
                                                    contentDescription = item.displayName,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                if (idx == 0) {
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.primary,
                                                        shape = RoundedCornerShape(8.dp),
                                                        modifier = Modifier
                                                            .align(Alignment.TopStart)
                                                            .padding(4.dp)
                                                    ) {
                                                        Text(
                                                            "Best",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onPrimary,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                FormatUtils.formatBytes(item.sizeBytes),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
