package com.arisu.gallery.ui.utilities

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.arisu.gallery.core.common.FormatUtils
import com.arisu.gallery.core.media.CollageLayout
import com.arisu.gallery.core.media.ImageEditorEngine
import com.arisu.gallery.core.media.ImageUtilityEngine
import com.arisu.gallery.data.model.MediaItem
import com.arisu.gallery.data.model.StorageBreakdown
import com.arisu.gallery.data.repository.GalleryRepository
import kotlinx.coroutines.launch

@Composable
fun StorageAnalyzerScreen(
    repository: GalleryRepository,
    onBack: () -> Unit
) {
    val albums by repository.allAlbumsFlow.collectAsState(initial = emptyList())
    var breakdown by remember { mutableStateOf<StorageBreakdown?>(null) }

    LaunchedEffect(albums) {
        breakdown = repository.computeStorageBreakdown(albums)
    }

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
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
            }
            Text(
                androidx.compose.ui.res.stringResource(com.arisu.gallery.R.string.storage_title),
                style = MaterialTheme.typography.titleLarge
            )
        }

        val data = breakdown
        if (data == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                "Media Storage",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                FormatUtils.formatBytes(data.totalMediaBytes),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${data.photoCount + data.videoCount} files • Device free: ${FormatUtils.formatBytes(data.deviceFreeBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (data.deviceTotalBytes > 0L) {
                                Spacer(Modifier.height(14.dp))
                                val usedRatio = ((data.deviceTotalBytes - data.deviceFreeBytes).toFloat() /
                                    data.deviceTotalBytes.toFloat()).coerceIn(0f, 1f)
                                LinearProgressIndicator(
                                    progress = { usedRatio },
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            }
                        }
                    }
                }

                item {
                    val total = data.totalMediaBytes.coerceAtLeast(1L).toFloat()
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text("Breakdown", style = MaterialTheme.typography.titleMedium)
                            StorageBarRow("Photos (${data.photoCount})", data.photoBytes, data.photoBytes / total, Color(0xFFA78BFA))
                            StorageBarRow("Videos (${data.videoCount})", data.videoBytes, data.videoBytes / total, Color(0xFF60A5FA))
                            StorageBarRow("Screenshots (${data.screenshotCount})", data.screenshotBytes, data.screenshotBytes / total, Color(0xFF34D399))
                            StorageBarRow("Large Files (${data.largeFileCount})", data.largeFileBytes, data.largeFileBytes / total, Color(0xFFFBBF24))
                        }
                    }
                }

                item {
                    Text(
                        "Largest Folders",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                    )
                }

                items(data.topAlbums, key = { it.id }) { album ->
                    val ratio = if (data.totalMediaBytes > 0L) {
                        (album.totalSizeBytes.toFloat() / data.totalMediaBytes.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = album.coverUri,
                                contentDescription = album.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(album.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        FormatUtils.formatBytes(album.totalSizeBytes),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StorageBarRow(label: String, bytes: Long, progress: Float, barColor: Color) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                FormatUtils.formatBytes(bytes),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(5.dp))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(6.dp))
        )
    }
}

@Composable
fun ImageToolsScreen(
    repository: GalleryRepository,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val allMedia by repository.visibleMediaFlow.collectAsState(initial = emptyList())
    val photos = remember(allMedia) { allMedia.filter { !it.isVideo } }

    var selectedPhoto by remember { mutableStateOf<MediaItem?>(null) }
    var quality by remember { mutableIntStateOf(78) }
    var scalePercent by remember { mutableIntStateOf(100) }
    var isWorking by remember { mutableStateOf(false) }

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
                Text("Compress, Resize & Clean", style = MaterialTheme.typography.titleLarge)
            }

            if (selectedPhoto == null) {
                Text(
                    "Select a photo to optimise or strip EXIF metadata",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                )
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(photos, key = { it.stableKey }) { item ->
                        val req = remember(item.uriString) {
                            coil.request.ImageRequest.Builder(context)
                                .data(item.uri)
                                .size(300, 300)
                                .build()
                        }
                        AsyncImage(
                            model = req,
                            contentDescription = item.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedPhoto = item }
                        )
                    }
                }
            } else {
                val photo = selectedPhoto!!
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                AsyncImage(
                                    model = photo.uri,
                                    contentDescription = photo.displayName,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(220.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.Black)
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(photo.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                        Text(
                                            "${photo.width}×${photo.height} • ${FormatUtils.formatBytes(photo.sizeBytes)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    FilterChip(
                                        selected = false,
                                        onClick = { selectedPhoto = null },
                                        label = { Text("Change") }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text("Compress & Resize Copy", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(12.dp))
                                Text("JPEG Quality: $quality%", style = MaterialTheme.typography.bodySmall)
                                Slider(
                                    value = quality.toFloat(),
                                    onValueChange = { quality = it.toInt() },
                                    valueRange = 20f..100f
                                )
                                Text("Resolution Scale: $scalePercent%", style = MaterialTheme.typography.bodySmall)
                                Slider(
                                    value = scalePercent.toFloat(),
                                    onValueChange = { scalePercent = it.toInt() },
                                    valueRange = 25f..100f
                                )
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        isWorking = true
                                        scope.launch {
                                            ImageUtilityEngine.compressAndResize(
                                                context = context,
                                                sourceUri = photo.uri,
                                                quality = quality,
                                                scalePercent = scalePercent,
                                                baseName = photo.displayName
                                            ).onSuccess { (_, newBytes) ->
                                                repository.refreshMedia()
                                                snackbarHostState.showSnackbar(
                                                    "Saved compressed copy (${FormatUtils.formatBytes(newBytes)})"
                                                )
                                            }.onFailure {
                                                snackbarHostState.showSnackbar(it.message ?: "Compression failed")
                                            }
                                            isWorking = false
                                        }
                                    },
                                    enabled = !isWorking,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Outlined.Compress, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Save Compressed Copy")
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text("Privacy: Remove EXIF & GPS Metadata", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Creates a fresh copy stripped of camera model, timestamp, GPS location, and hidden EXIF tags. Your original remains untouched.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        isWorking = true
                                        scope.launch {
                                            ImageUtilityEngine.stripMetadataCopy(
                                                context = context,
                                                sourceUri = photo.uri,
                                                baseName = photo.displayName
                                            ).onSuccess {
                                                repository.refreshMedia()
                                                snackbarHostState.showSnackbar("Saved clean metadata-free copy")
                                            }.onFailure {
                                                snackbarHostState.showSnackbar(it.message ?: "Failed")
                                            }
                                            isWorking = false
                                        }
                                    },
                                    enabled = !isWorking,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Outlined.Security, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Save Metadata-Free Copy")
                                }
                            }
                        }
                    }
                }
            }
        }
        SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
fun CollageMakerScreen(
    repository: GalleryRepository,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val allMedia by repository.visibleMediaFlow.collectAsState(initial = emptyList())
    val photos = remember(allMedia) { allMedia.filter { !it.isVideo } }

    val selected = remember { mutableStateListOf<MediaItem>() }
    var layout by remember { mutableStateOf(CollageLayout.FOUR_GRID) }
    var isSaving by remember { mutableStateOf(false) }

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
                Text(
                    androidx.compose.ui.res.stringResource(com.arisu.gallery.R.string.collage_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        isSaving = true
                        scope.launch {
                            ImageUtilityEngine.generateCollage(
                                context = context,
                                uris = selected.map { it.uri },
                                layout = layout
                            ).onSuccess {
                                repository.refreshMedia()
                                selected.clear()
                                snackbarHostState.showSnackbar("Collage saved to Pictures/Gallery/Collages")
                            }.onFailure {
                                snackbarHostState.showSnackbar(it.message ?: "Collage failed")
                            }
                            isSaving = false
                        }
                    },
                    enabled = selected.size >= 2 && !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Text(if (isSaving) "Saving…" else "Create")
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CollageLayout.entries.forEach { option ->
                    FilterChip(
                        selected = layout == option,
                        onClick = {
                            layout = option
                            while (selected.size > option.slots) {
                                selected.removeAt(selected.lastIndex)
                            }
                        },
                        label = { Text("${option.label} (${option.slots})") }
                    )
                }
            }

            Text(
                "Selected ${selected.size} / ${layout.slots} photos",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(4.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(photos, key = { it.stableKey }) { item ->
                    val idx = selected.indexOfFirst { it.id == item.id }
                    val isSelected = idx >= 0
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
                            .border(
                                width = if (isSelected) 2.5.dp else 0.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable {
                                if (isSelected) {
                                    selected.removeAt(idx)
                                } else if (selected.size < layout.slots) {
                                    selected.add(item)
                                }
                            }
                    ) {
                        AsyncImage(
                            model = req,
                            contentDescription = item.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isSelected) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp)
                                    .size(22.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        "${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
fun ColorPickerScreen(
    repository: GalleryRepository,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val allMedia by repository.visibleMediaFlow.collectAsState(initial = emptyList())
    val photos = remember(allMedia) { allMedia.filter { !it.isVideo } }

    var selectedPhoto by remember { mutableStateOf<MediaItem?>(null) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pickedColor by remember { mutableIntStateOf(AndroidColor.parseColor("#A78BFA")) }

    LaunchedEffect(selectedPhoto) {
        bitmap?.recycle()
        bitmap = null
        val p = selectedPhoto ?: return@LaunchedEffect
        bitmap = ImageEditorEngine.loadOrientedBitmap(context, p.uri, maxDimension = 1200)
    }

    DisposableEffect(Unit) {
        onDispose { bitmap?.recycle() }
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
                Text(
                    androidx.compose.ui.res.stringResource(com.arisu.gallery.R.string.color_picker_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                if (selectedPhoto != null) {
                    FilterChip(
                        selected = false,
                        onClick = { selectedPhoto = null },
                        label = { Text("Pick photo") },
                        modifier = Modifier.padding(end = 10.dp)
                    )
                }
            }

            if (selectedPhoto == null) {
                Text(
                    "Choose a photo, then tap anywhere on it to sample a colour",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                )
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(photos, key = { it.stableKey }) { item ->
                        val req = remember(item.uriString) {
                            coil.request.ImageRequest.Builder(context)
                                .data(item.uri)
                                .size(300, 300)
                                .build()
                        }
                        AsyncImage(
                            model = req,
                            contentDescription = item.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedPhoto = item }
                        )
                    }
                }
            } else {
                val bmp = bitmap
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(16.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    if (bmp == null) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    } else {
                        val ratio = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()).coerceIn(0.25f, 4f)
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Tap to pick colour",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier
                                .aspectRatio(ratio)
                                .pointerInput(bmp) {
                                    detectTapGestures { offset ->
                                        val px = ((offset.x / size.width.coerceAtLeast(1)) * bmp.width)
                                            .toInt().coerceIn(0, bmp.width - 1)
                                        val py = ((offset.y / size.height.coerceAtLeast(1)) * bmp.height)
                                            .toInt().coerceIn(0, bmp.height - 1)
                                        pickedColor = bmp.getPixel(px, py)
                                    }
                                }
                        )
                    }
                }

                val hex = ImageUtilityEngine.formatHex(pickedColor)
                val rgb = ImageUtilityEngine.formatRgb(pickedColor)
                val hsl = ImageUtilityEngine.formatHsl(pickedColor)

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(pickedColor))
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(hex, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(rgb, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(hsl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Colour HEX", hex))
                            scope.launch { snackbarHostState.showSnackbar("Copied $hex") }
                        }) {
                            Icon(Icons.Outlined.ContentCopy, "Copy HEX")
                        }
                    }
                }
            }
        }
        SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }
}
