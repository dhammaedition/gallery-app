package com.iarisu.gallery.ui.albums

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.iarisu.gallery.core.theme.FavouriteRose
import com.iarisu.gallery.data.model.Album
import com.iarisu.gallery.data.model.AlbumSortOrder
import com.iarisu.gallery.ui.components.ConfirmDialog
import com.iarisu.gallery.ui.components.GalleryEmptyState
import com.iarisu.gallery.ui.components.PermissionRequestScreen
import com.iarisu.gallery.ui.components.SortSelectionSheet
import com.iarisu.gallery.ui.components.TextInputDialog

@Composable
fun AlbumsScreen(
    viewModel: AlbumsViewModel,
    onRequestPermissions: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenTrash: () -> Unit,
    onOpenHiddenAlbums: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()

    var showCreateDialog by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var albumToRename by remember { mutableStateOf<Album?>(null) }
    var albumToDelete by remember { mutableStateOf<Album?>(null) }

    if (showCreateDialog) {
        TextInputDialog(
            title = "New Album",
            placeholder = "e.g., Road Trip, Family, Projects",
            confirmLabel = "Create",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name ->
                showCreateDialog = false
                viewModel.createAlbum(name)
            }
        )
    }

    albumToRename?.let { album ->
        TextInputDialog(
            title = "Rename Album",
            initialValue = album.name,
            placeholder = "Album name",
            confirmLabel = "Rename",
            onDismiss = { albumToRename = null },
            onConfirm = { newName ->
                viewModel.renameAlbum(album, newName)
                albumToRename = null
            }
        )
    }

    albumToDelete?.let { album ->
        ConfirmDialog(
            title = "Delete Custom Album?",
            message = "This removes \"${album.name}\" from your albums list. Your original photos and videos remain safe on your device.",
            confirmLabel = "Delete",
            destructive = true,
            onDismiss = { albumToDelete = null },
            onConfirm = {
                viewModel.deleteCustomAlbum(album)
                albumToDelete = null
            }
        )
    }

    if (showSortSheet) {
        SortSelectionSheet(
            title = "Sort albums",
            options = AlbumSortOrder.entries,
            selected = state.sortOrder,
            labelOf = { it.label },
            onSelect = { viewModel.setAlbumSortOrder(it) },
            onDismiss = { showSortSheet = false }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        if (!state.hasPermission) {
            PermissionRequestScreen(onGrantClick = onRequestPermissions)
            return@Column
        }

        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Albums",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${state.visibleAlbums.size} albums",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = { showCreateDialog = true }) {
                Icon(Icons.Outlined.Add, contentDescription = "Create album")
            }
            IconButton(onClick = { showSortSheet = true }) {
                Icon(Icons.AutoMirrored.Outlined.Sort, contentDescription = "Sort albums")
            }
            IconButton(onClick = { viewModel.toggleAlbumGridColumns() }) {
                Icon(Icons.Outlined.GridView, contentDescription = "Toggle album columns")
            }
        }

        if (state.visibleAlbums.isEmpty()) {
            GalleryEmptyState(
                icon = Icons.Outlined.Folder,
                title = "No albums found",
                subtitle = "Create a custom album or add photos to folders on your device.",
                actionLabel = "Create album",
                onAction = { showCreateDialog = true }
            )
            return@Column
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(state.columns),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 110.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(state.visibleAlbums, key = { it.id }) { album ->
                AlbumCard(
                    album = album,
                    onClick = { onOpenAlbum(album.id) },
                    onRename = { albumToRename = album },
                    onToggleFavourite = { viewModel.toggleAlbumFavourite(album) },
                    onHide = { viewModel.setAlbumHidden(album, true) },
                    onDeleteCustom = if (album.isCustom) { { albumToDelete = album } } else null
                )
            }

            // Quick utility cards: Recently Deleted & Hidden Albums
            item(span = { GridItemSpan(maxLineSpan) }) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickFolderChip(
                        icon = Icons.Outlined.DeleteOutline,
                        title = "Recently Deleted",
                        subtitle = "${state.trashedCount} items",
                        onClick = onOpenTrash,
                        modifier = Modifier.weight(1f)
                    )
                    QuickFolderChip(
                        icon = Icons.Outlined.VisibilityOff,
                        title = "Hidden Albums",
                        subtitle = "${state.hiddenAlbums.size} hidden",
                        onClick = onOpenHiddenAlbums,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun AlbumCard(
    album: Album,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onToggleFavourite: () -> Unit,
    onHide: () -> Unit,
    onDeleteCustom: (() -> Unit)?
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Box {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { menuExpanded = true }
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                if (album.coverUri != null) {
                    AsyncImage(
                        model = album.coverUri,
                        contentDescription = album.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                if (album.isFavourite) {
                    Surface(
                        color = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.45f),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = "Favourite album",
                                tint = FavouriteRose,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (album.isCustom) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "Custom",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = album.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Text(
                text = "${album.itemCount} items",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            DropdownMenuItem(
                text = { Text("Rename") },
                leadingIcon = { Icon(Icons.Outlined.DriveFileRenameOutline, null) },
                onClick = {
                    menuExpanded = false
                    onRename()
                }
            )
            DropdownMenuItem(
                text = { Text(if (album.isFavourite) "Remove favourite" else "Favourite album") },
                leadingIcon = {
                    Icon(
                        if (album.isFavourite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        null
                    )
                },
                onClick = {
                    menuExpanded = false
                    onToggleFavourite()
                }
            )
            DropdownMenuItem(
                text = { Text("Hide album") },
                leadingIcon = { Icon(Icons.Outlined.VisibilityOff, null) },
                onClick = {
                    menuExpanded = false
                    onHide()
                }
            )
            if (onDeleteCustom != null) {
                DropdownMenuItem(
                    text = { Text("Delete album", color = MaterialTheme.colorScheme.error) },
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onDeleteCustom()
                    }
                )
            }
        }
    }
}

@Composable
private fun QuickFolderChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                shape = CircleShape,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
