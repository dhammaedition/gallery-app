package com.arisu.gallery.ui.viewer

import android.app.Activity
import android.app.WallpaperManager
import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import coil.size.Size
import com.arisu.gallery.core.common.FormatUtils
import com.arisu.gallery.core.media.ExifHelper
import com.arisu.gallery.core.media.MediaOpResult
import com.arisu.gallery.core.media.MediaOperations
import com.arisu.gallery.core.theme.FavouriteRose
import com.arisu.gallery.data.model.ExifMetadata
import com.arisu.gallery.data.model.MediaItem
import com.arisu.gallery.data.repository.GalleryRepository
import com.arisu.gallery.data.repository.VaultRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PhotoViewerScreen(
    repository: GalleryRepository,
    vaultRepository: VaultRepository,
    settings: com.arisu.gallery.data.model.AppSettings,
    onBack: () -> Unit,
    onOpenVideo: (MediaItem) -> Unit,
    onOpenEditor: (MediaItem) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val sessionItems by ViewerSession.items.collectAsState()
    val favIds by repository.favouriteIdsFlow.collectAsState(initial = emptySet())

    val items = remember(sessionItems, favIds) {
        sessionItems.map { it.copy(isFavourite = it.id in favIds) }
    }

    if (items.isEmpty()) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val safeInitial = ViewerSession.initialIndex.coerceIn(0, items.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeInitial) { items.size }
    val currentItem = items.getOrNull(pagerState.currentPage) ?: items.first()

    var controlsVisible by remember { mutableStateOf(true) }
    var isSlideshowPlaying by remember { mutableStateOf(false) }
    var showExifSheet by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showWallpaperDialog by remember { mutableStateOf(false) }
    var showVaultConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var exifData by remember { mutableStateOf<ExifMetadata?>(null) }
    var tempRotation by remember(currentItem.id) { mutableFloatStateOf(0f) }

    // Apply viewer screen rotation preference and restore on exit
    DisposableEffect(settings.viewerRotationMode) {
        val activity = context as? Activity
        val previous = activity?.requestedOrientation ?: android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = when (settings.viewerRotationMode) {
            "portrait" -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            "landscape" -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            else -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        onDispose {
            activity?.requestedOrientation = previous
        }
    }

    // Manage immersive system bars respecting viewerImmersiveMode setting
    DisposableEffect(controlsVisible, settings.viewerImmersiveMode) {
        val window = (context as? Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (!settings.viewerImmersiveMode || controlsVisible) {
                controller.show(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            val w = (context as? Activity)?.window
            if (w != null) {
                WindowCompat.getInsetsController(w, w.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Record recently viewed item
    LaunchedEffect(currentItem.id) {
        repository.recordViewed(currentItem.id)
    }

    val slideshowIntervalSeconds = settings.slideshowIntervalSeconds

    // Slideshow auto-advance
    LaunchedEffect(isSlideshowPlaying, pagerState.currentPage, items.size) {
        if (isSlideshowPlaying && items.size > 1) {
            delay(slideshowIntervalSeconds.coerceIn(1, 15) * 1000L)
            val next = (pagerState.currentPage + 1) % items.size
            pagerState.animateScrollToPage(next)
        }
    }

    // Load EXIF metadata when details sheet opens
    LaunchedEffect(showExifSheet, currentItem.id) {
        if (showExifSheet) {
            exifData = ExifHelper.readExifMetadata(context, currentItem)
        }
    }

    val trashLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            scope.launch {
                val removedId = currentItem.id
                val remaining = sessionItems.filterNot { it.id == removedId }
                repository.refreshMedia()
                if (remaining.isEmpty()) {
                    onBack()
                } else {
                    ViewerSession.updateItems(remaining)
                }
            }
        }
    }

    if (showExifSheet) {
        ExifDetailsSheet(
            metadata = exifData,
            onDismiss = { showExifSheet = false }
        )
    }

    if (showWallpaperDialog && !currentItem.isVideo) {
        AlertDialog(
            onDismissRequest = { showWallpaperDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Set as wallpaper") },
            text = {
                Column {
                    listOf(
                        "Home screen" to WallpaperManager.FLAG_SYSTEM,
                        "Lock screen" to WallpaperManager.FLAG_LOCK,
                        "Home and lock screens" to (WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
                    ).forEach { (label, flag) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showWallpaperDialog = false
                                    scope.launch {
                                        MediaOperations.setWallpaper(context, currentItem.uri, flag)
                                            .onSuccess { snackbarHostState.showSnackbar("Wallpaper updated") }
                                            .onFailure { snackbarHostState.showSnackbar(it.message ?: "Failed") }
                                    }
                                }
                                .padding(vertical = 14.dp)
                        ) {
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWallpaperDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showVaultConfirm) {
        AlertDialog(
            onDismissRequest = { showVaultConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Copy to Private Vault?") },
            text = {
                Text(
                    "An AES-256 encrypted copy will be saved in your Private Vault. You can optionally delete the original from public storage afterwards.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showVaultConfirm = false
                    scope.launch {
                        vaultRepository.importMediaItem(currentItem)
                            .onSuccess {
                                snackbarHostState.showSnackbar("Encrypted & added to Private Vault")
                            }
                            .onFailure {
                                snackbarHostState.showSnackbar(it.message ?: "Failed to encrypt")
                            }
                    }
                }) { Text("Encrypt Copy") }
            },
            dismissButton = {
                TextButton(onClick = { showVaultConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Move to Recently Deleted?") },
            text = {
                Text(
                    "\"${currentItem.displayName}\" will be moved to Trash where you can restore it later.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    scope.launch {
                        when (val res = MediaOperations.moveToTrash(context, listOf(currentItem))) {
                            is MediaOpResult.NeedsPermission -> {
                                trashLauncher.launch(
                                    IntentSenderRequest.Builder(res.intentSender).build()
                                )
                            }
                            is MediaOpResult.Success -> {
                                repository.refreshMedia()
                                val remaining = sessionItems.filterNot { it.id == currentItem.id }
                                if (remaining.isEmpty()) onBack()
                                else ViewerSession.updateItems(remaining)
                            }
                            is MediaOpResult.Error -> {
                                snackbarHostState.showSnackbar(res.message)
                            }
                        }
                    }
                }) {
                    Text("Move to Trash", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    val viewerBgColor = when (settings.viewerBgStyle) {
        "charcoal" -> Color(0xFF16161C)
        "white" -> Color(0xFFF6F6FA)
        else -> Color.Black
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(viewerBgColor)
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = settings.viewerSwipeNavigation,
            key = { items[it].stableKey },
            modifier = Modifier.fillMaxSize()
        ) { pageIndex ->
            val item = items[pageIndex]
            val isCurrent = pageIndex == pagerState.currentPage
            ZoomableMediaPage(
                item = item,
                extraRotation = if (isCurrent) tempRotation else 0f,
                pinchEnabled = settings.viewerPinchToZoomEnabled,
                doubleTapEnabled = settings.viewerDoubleTapZoomEnabled,
                fitMode = settings.viewerFitMode,
                onTap = {
                    if (settings.viewerTapControlsToggle) {
                        controlsVisible = !controlsVisible
                    }
                },
                onPlayVideo = { onOpenVideo(item) }
            )
        }

        // Subtle image info pill when Settings -> Photo Viewer -> Show image information is enabled
        if (settings.viewerShowInfoOverlay && controlsVisible) {
            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 86.dp)
            ) {
                val resText = if (currentItem.width > 0 && currentItem.height > 0) {
                    "${currentItem.width}×${currentItem.height} • "
                } else ""
                Text(
                    text = "$resText${FormatUtils.formatBytes(currentItem.sizeBytes)} • ${currentItem.bucketName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }

        // Top overlay controls
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentItem.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = FormatUtils.formatDateTime(currentItem.effectiveDateMillis),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    }
                    IconButton(onClick = { isSlideshowPlaying = !isSlideshowPlaying }) {
                        Icon(
                            imageVector = if (isSlideshowPlaying) Icons.Filled.Pause else Icons.Outlined.Slideshow,
                            contentDescription = "Slideshow",
                            tint = if (isSlideshowPlaying) MaterialTheme.colorScheme.primary else Color.White
                        )
                    }
                    Box {
                        IconButton(onClick = { showMoreMenu = true }) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "More options",
                                tint = Color.White
                            )
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            if (!currentItem.isVideo) {
                                DropdownMenuItem(
                                    text = { Text("Rotate view") },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.RotateRight, null) },
                                    onClick = {
                                        showMoreMenu = false
                                        tempRotation = (tempRotation + 90f) % 360f
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Set as wallpaper") },
                                    leadingIcon = { Icon(Icons.Outlined.Wallpaper, null) },
                                    onClick = {
                                        showMoreMenu = false
                                        showWallpaperDialog = true
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Copy to Private Vault") },
                                leadingIcon = { Icon(Icons.Outlined.Lock, null) },
                                onClick = {
                                    showMoreMenu = false
                                    showVaultConfirm = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Open with…") },
                                leadingIcon = { Icon(Icons.Outlined.Share, null) },
                                onClick = {
                                    showMoreMenu = false
                                    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(currentItem.uri, currentItem.mimeType)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(viewIntent, "Open with"))
                                    }.onFailure {
                                        scope.launch { snackbarHostState.showSnackbar("No compatible app found") }
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Details & EXIF") },
                                leadingIcon = { Icon(Icons.Outlined.Info, null) },
                                onClick = {
                                    showMoreMenu = false
                                    showExifSheet = true
                                }
                            )
                        }
                    }
                }
            }
        }

        // Bottom overlay action bar
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                        )
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ViewerActionButton(
                    icon = Icons.Outlined.Share,
                    label = "Share",
                    onClick = {
                        MediaOperations.createShareIntent(listOf(currentItem))?.let {
                            context.startActivity(Intent.createChooser(it, "Share"))
                        }
                    }
                )
                ViewerActionButton(
                    icon = if (currentItem.isFavourite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    label = if (currentItem.isFavourite) "Starred" else "Favourite",
                    tint = if (currentItem.isFavourite) FavouriteRose else Color.White,
                    onClick = { scope.launch { repository.toggleFavourite(currentItem.id) } }
                )
                if (!currentItem.isVideo) {
                    ViewerActionButton(
                        icon = Icons.Outlined.Edit,
                        label = "Edit",
                        onClick = { onOpenEditor(currentItem) }
                    )
                } else {
                    ViewerActionButton(
                        icon = Icons.Filled.PlayArrow,
                        label = "Play",
                        onClick = { onOpenVideo(currentItem) }
                    )
                }
                ViewerActionButton(
                    icon = Icons.Outlined.Info,
                    label = "Info",
                    onClick = { showExifSheet = true }
                )
                ViewerActionButton(
                    icon = Icons.Outlined.DeleteOutline,
                    label = "Delete",
                    onClick = { showDeleteConfirm = true }
                )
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
private fun ZoomableMediaPage(
    item: MediaItem,
    extraRotation: Float,
    pinchEnabled: Boolean,
    doubleTapEnabled: Boolean,
    fitMode: String,
    onTap: () -> Unit,
    onPlayVideo: () -> Unit
) {
    val context = LocalContext.current
    var scale by remember(item.stableKey) { mutableFloatStateOf(1f) }
    var offset by remember(item.stableKey) { mutableStateOf(Offset.Zero) }
    var containerWidth by remember { mutableFloatStateOf(0f) }
    var containerHeight by remember { mutableFloatStateOf(0f) }

    val contentScale = when (fitMode) {
        "fill" -> ContentScale.Crop
        "original" -> ContentScale.None
        else -> ContentScale.Fit
    }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val newScale = if (pinchEnabled) (scale * zoomChange).coerceIn(1f, 5f) else scale
        scale = newScale
        offset = if (newScale > 1f) {
            val maxX = ((newScale - 1f) * containerWidth / 2f).coerceAtLeast(0f)
            val maxY = ((newScale - 1f) * containerHeight / 2f).coerceAtLeast(0f)
            Offset(
                x = (offset.x + panChange.x).coerceIn(-maxX, maxX),
                y = (offset.y + panChange.y).coerceIn(-maxY, maxY)
            )
        } else {
            Offset.Zero
        }
    }

    val request = remember(item.uriString, item.isVideo) {
        ImageRequest.Builder(context)
            .data(item.uri)
            .size(Size.ORIGINAL)
            .apply {
                if (item.isVideo) videoFrameMillis(500L)
            }
            .crossfade(false)
            .build()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged {
                containerWidth = it.width.toFloat()
                containerHeight = it.height.toFloat()
            }
            .pointerInput(item.stableKey, doubleTapEnabled) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = {
                        if (!doubleTapEnabled) return@detectTapGestures
                        if (scale > 1.1f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.6f
                        }
                    }
                )
            }
            .then(
                if ((pinchEnabled || scale > 1.01f) && !item.isVideo) {
                    Modifier.transformable(
                        state = transformState,
                        canPan = { scale > 1.01f }
                    )
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = request,
            contentDescription = item.displayName,
            contentScale = contentScale,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                    rotationZ = extraRotation
                }
        )

        if (item.isVideo) {
            Surface(
                color = Color.Black.copy(alpha = 0.58f),
                shape = CircleShape,
                modifier = Modifier
                    .size(72.dp)
                    .clickable(onClick = onPlayVideo)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Play video",
                        tint = Color.White,
                        modifier = Modifier.size(42.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ViewerActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(23.dp))
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint
        )
    }
}

@Composable
fun ExifDetailsSheet(
    metadata: ExifMetadata?,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = "Details",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(bottom = 14.dp)
            )
            if (metadata == null) {
                Text(
                    "Reading metadata…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                DetailRow("File name", metadata.fileName)
                DetailRow("Location", metadata.filePath)
                DetailRow("Date taken", metadata.dateTaken)
                DetailRow("Size", FormatUtils.formatBytes(metadata.fileSizeBytes))
                DetailRow("Resolution", metadata.dimensions)
                DetailRow("Format", metadata.mimeType)
                metadata.durationFormatted?.let { DetailRow("Duration", it) }

                val hasCameraInfo = listOfNotNull(
                    metadata.cameraMake,
                    metadata.cameraModel,
                    metadata.focalLength,
                    metadata.aperture,
                    metadata.iso,
                    metadata.exposureTime,
                    metadata.flash
                ).isNotEmpty()

                if (hasCameraInfo) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Camera & Exposure",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    val cameraName = listOfNotNull(metadata.cameraMake, metadata.cameraModel).joinToString(" ")
                    if (cameraName.isNotBlank()) DetailRow("Camera", cameraName)
                    metadata.focalLength?.let { DetailRow("Focal length", it) }
                    metadata.aperture?.let { DetailRow("Aperture", it) }
                    metadata.iso?.let { DetailRow("ISO", it) }
                    metadata.exposureTime?.let { DetailRow("Shutter speed", it) }
                    metadata.flash?.let { DetailRow("Flash", it) }
                    metadata.whiteBalance?.let { DetailRow("White balance", it) }
                    metadata.orientation?.let { DetailRow("Orientation", it) }
                    metadata.colorSpace?.let { DetailRow("Color space", it) }
                }

                if (metadata.latitude != null && metadata.longitude != null) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "GPS Coordinates",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    DetailRow(
                        "Latitude / Longitude",
                        String.format(java.util.Locale.US, "%.5f, %.5f", metadata.latitude, metadata.longitude)
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(120.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}
