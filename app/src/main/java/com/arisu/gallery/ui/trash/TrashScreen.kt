package com.arisu.gallery.ui.trash

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.arisu.gallery.core.common.FormatUtils
import com.arisu.gallery.core.media.MediaOpResult
import com.arisu.gallery.core.media.MediaOperations
import com.arisu.gallery.data.model.MediaItem
import com.arisu.gallery.data.repository.GalleryRepository
import com.arisu.gallery.ui.components.GalleryEmptyState
import kotlinx.coroutines.launch

@Composable
fun TrashScreen(
    repository: GalleryRepository,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val items by repository.trashedMediaFlow.collectAsState(initial = emptyList())
    var selectedItem by remember { mutableStateOf<MediaItem?>(null) }

    LaunchedEffect(Unit) {
        repository.refreshMedia()
    }

    val mediaActionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            scope.launch {
                repository.refreshMedia()
                snackbarHostState.showSnackbar("Recently Deleted updated")
            }
        }
    }

    selectedItem?.let { item ->
        AlertDialog(
            onDismissRequest = { selectedItem = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(item.displayName, maxLines = 1) },
            text = {
                Text(
                    "Expires in ${FormatUtils.daysRemainingInTrash(item.dateExpiresSeconds)} day(s) • ${FormatUtils.formatBytes(item.sizeBytes)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    selectedItem = null
                    scope.launch {
                        when (val res = MediaOperations.restoreFromTrash(context, listOf(item))) {
                            is MediaOpResult.NeedsPermission -> {
                                mediaActionLauncher.launch(IntentSenderRequest.Builder(res.intentSender).build())
                            }
                            is MediaOpResult.Error -> snackbarHostState.showSnackbar(res.message)
                            is MediaOpResult.Success -> repository.refreshMedia()
                        }
                    }
                }) {
                    Icon(Icons.Outlined.RestoreFromTrash, null)
                    Text(" Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    selectedItem = null
                    scope.launch {
                        when (val res = MediaOperations.deletePermanently(context, listOf(item))) {
                            is MediaOpResult.NeedsPermission -> {
                                mediaActionLauncher.launch(IntentSenderRequest.Builder(res.intentSender).build())
                            }
                            is MediaOpResult.Error -> snackbarHostState.showSnackbar(res.message)
                            is MediaOpResult.Success -> repository.refreshMedia()
                        }
                    }
                }) {
                    Icon(Icons.Outlined.DeleteForever, null, tint = MaterialTheme.colorScheme.error)
                    Text(" Erase", color = MaterialTheme.colorScheme.error)
                }
            }
        )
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
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        androidx.compose.ui.res.stringResource(com.arisu.gallery.R.string.trash_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        "${items.size} items • Auto-removed after 30 days",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (items.isNotEmpty()) {
                    TextButton(onClick = {
                        scope.launch {
                            when (val res = MediaOperations.deletePermanently(context, items)) {
                                is MediaOpResult.NeedsPermission -> {
                                    mediaActionLauncher.launch(
                                        IntentSenderRequest.Builder(res.intentSender).build()
                                    )
                                }
                                is MediaOpResult.Error -> snackbarHostState.showSnackbar(res.message)
                                is MediaOpResult.Success -> repository.refreshMedia()
                            }
                        }
                    }) {
                        Text("Empty", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            if (items.isEmpty()) {
                GalleryEmptyState(
                    icon = Icons.Outlined.DeleteOutline,
                    title = "Recently Deleted is empty",
                    subtitle = "Items you delete on Android 11+ stay here for 30 days before permanent removal."
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(items, key = { it.stableKey }) { item ->
                        val daysLeft = FormatUtils.daysRemainingInTrash(item.dateExpiresSeconds)
                        val req = remember(item.uriString) {
                            coil.request.ImageRequest.Builder(context)
                                .data(item.uri)
                                .size(300, 300)
                                .build()
                        }
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedItem = item }
                        ) {
                            AsyncImage(
                                model = req,
                                contentDescription = item.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                color = Color.Black.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(4.dp)
                            ) {
                                Text(
                                    "${daysLeft}d left",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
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
