package com.iarisu.gallery.ui.albums

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.iarisu.gallery.core.media.MediaOpResult
import com.iarisu.gallery.core.media.MediaOperations
import com.iarisu.gallery.data.model.MediaItem
import com.iarisu.gallery.ui.components.AlbumDestinationSheet
import com.iarisu.gallery.ui.components.GalleryEmptyState
import com.iarisu.gallery.ui.components.MediaThumbnailCell
import com.iarisu.gallery.ui.components.TextInputDialog
import kotlinx.coroutines.launch

@Composable
fun AlbumDetailScreen(
    albumId: String,
    viewModel: AlbumsViewModel,
    onBack: () -> Unit,
    onOpenMedia: (MediaItem, List<MediaItem>) -> Unit
) {
    val stateFlow = remember(albumId) { viewModel.observeAlbumDetail(albumId) }
    val state by stateFlow.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showMenu by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showDestination by remember { mutableStateOf(false) }

    val trashLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.clearDetailSelection()
            viewModel.refresh()
        }
    }

    BackHandler(enabled = state.isSelectionMode) {
        viewModel.clearDetailSelection()
    }

    val album = state.album

    if (showRename && album != null) {
        TextInputDialog(
            title = "Rename Album",
            initialValue = album.name,
            onDismiss = { showRename = false },
            onConfirm = {
                viewModel.renameAlbum(album, it)
                showRename = false
            }
        )
    }

    if (showDestination) {
        AlbumDestinationSheet(
            title = "Copy or add to album",
            albums = state.destinationAlbums,
            onSelectAlbum = { target ->
                viewModel.copyToAlbum(context, state.selectedItems, target) { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            },
            onCreateNewAlbum = { name ->
                viewModel.createAndAdd(name, state.selectedIds.toList()) { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            },
            onDismiss = { showDestination = false }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.isSelectionMode) {
                    IconButton(onClick = { viewModel.clearDetailSelection() }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close selection")
                    }
                    Text(
                        text = "${state.selectedIds.size} selected",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = album?.name ?: "Album",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${state.items.size} items",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (album != null) {
                        IconButton(onClick = { viewModel.toggleAlbumFavourite(album) }) {
                            Icon(
                                imageVector = if (album.isFavourite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Favourite album",
                                tint = if (album.isFavourite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "More options")
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Rename album") },
                                    leadingIcon = { Icon(Icons.Outlined.DriveFileRenameOutline, null) },
                                    onClick = {
                                        showMenu = false
                                        showRename = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (album.isHidden) "Unhide album" else "Hide album") },
                                    leadingIcon = {
                                        Icon(
                                            if (album.isHidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                            null
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        viewModel.setAlbumHidden(album, !album.isHidden)
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (album.isHidden) "Album unhidden" else "Album hidden from Photos"
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (state.items.isEmpty()) {
                GalleryEmptyState(
                    icon = Icons.Outlined.Folder,
                    title = "Empty album",
                    subtitle = "Add photos or videos to this album from the Photos tab."
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(state.settings.gridColumns),
                    contentPadding = PaddingValues(start = 3.dp, end = 3.dp, top = 4.dp, bottom = 100.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.items, key = { it.stableKey }) { item ->
                        MediaThumbnailCell(
                            item = item,
                            isSelected = item.id in state.selectedIds,
                            selectionMode = state.isSelectionMode,
                            showVideoDuration = state.settings.showVideoDuration,
                            showFileName = state.settings.showFileNames,
                            highQuality = state.settings.highQualityThumbnails,
                            onClick = {
                                if (state.isSelectionMode) {
                                    viewModel.toggleDetailSelection(item.id)
                                } else {
                                    onOpenMedia(item, state.items)
                                }
                            },
                            onLongClick = { viewModel.toggleDetailSelection(item.id) }
                        )
                    }
                }
            }
        }

        // Bottom selection toolbar
        AnimatedVisibility(
            visible = state.isSelectionMode,
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    DetailAction(Icons.Outlined.Share, "Share") {
                        MediaOperations.createShareIntent(state.selectedItems)?.let {
                            context.startActivity(Intent.createChooser(it, "Share"))
                        }
                    }
                    if (album != null && state.selectedItems.size == 1) {
                        DetailAction(Icons.Outlined.Image, "Set Cover") {
                            viewModel.setAlbumCover(album, state.selectedItems.first().uri)
                            viewModel.clearDetailSelection()
                            scope.launch { snackbarHostState.showSnackbar("Album cover updated") }
                        }
                    }
                    DetailAction(Icons.AutoMirrored.Outlined.DriveFileMove, "Copy/Add") {
                        showDestination = true
                    }
                    DetailAction(
                        icon = Icons.Outlined.DeleteOutline,
                        label = if (album?.isCustom == true) "Remove" else "Delete",
                        isError = true
                    ) {
                        if (album?.isCustom == true) {
                            viewModel.removeFromCustomAlbum(album, state.selectedIds.toList())
                        } else {
                            viewModel.trashItems(context, state.selectedItems) { res ->
                                if (res is MediaOpResult.NeedsPermission) {
                                    trashLauncher.launch(
                                        IntentSenderRequest.Builder(res.intentSender).build()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 84.dp)
        )
    }
}

@Composable
private fun DetailAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isError: Boolean = false,
    onClick: () -> Unit
) {
    val tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 2.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = tint)
    }
}
