package com.arisu.gallery.ui.editor

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.RectF
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.arisu.gallery.core.media.CropRectNorm
import com.arisu.gallery.core.media.DrawStrokeData
import com.arisu.gallery.core.media.EditorSnapshot
import com.arisu.gallery.core.media.ImageAdjustments
import com.arisu.gallery.core.media.ImageEditorEngine
import com.arisu.gallery.core.media.MediaOperations
import com.arisu.gallery.core.media.TextOverlayData
import com.arisu.gallery.data.model.FilterPreset
import com.arisu.gallery.data.model.MediaItem
import com.arisu.gallery.data.repository.GalleryRepository
import com.arisu.gallery.ui.components.TextInputDialog
import kotlinx.coroutines.launch

private enum class EditorTab(val label: String, val icon: ImageVector) {
    CROP("Crop", Icons.Outlined.Crop),
    ADJUST("Adjust", Icons.Outlined.Tune),
    FILTER("Filters", Icons.Outlined.AutoAwesome),
    DRAW("Draw", Icons.Outlined.Draw),
    TEXT("Text", Icons.Outlined.TextFields)
}

private enum class AdjustParam(val label: String) {
    BRIGHTNESS("Brightness"),
    EXPOSURE("Exposure"),
    CONTRAST("Contrast"),
    HIGHLIGHTS("Highlights"),
    SHADOWS("Shadows"),
    SATURATION("Saturation"),
    TEMPERATURE("Warmth"),
    TINT("Tint"),
    HUE("Hue"),
    SHARPNESS("Sharpness"),
    BLUR("Blur"),
    VIGNETTE("Vignette")
}

private enum class ExportFormat(val label: String, val ext: String) {
    JPEG("JPEG", "jpg"),
    PNG("PNG", "png"),
    WEBP("WEBP", "webp")
}

@Composable
fun PhotoEditorScreen(
    mediaItem: MediaItem,
    repository: GalleryRepository,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var showOriginalCompare by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(EditorTab.ADJUST) }
    var activeAdjust by remember { mutableStateOf(AdjustParam.BRIGHTNESS) }
    var adjustments by remember { mutableStateOf(ImageAdjustments()) }
    var selectedCropLabel by remember { mutableStateOf("Full") }

    val strokes = remember { mutableStateListOf<DrawStrokeData>() }
    var activePoints by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
    var brushColor by remember { mutableIntStateOf(AndroidColor.parseColor("#8B7CFF")) }
    var brushSize by remember { mutableFloatStateOf(0.015f) }

    val textOverlays = remember { mutableStateListOf<TextOverlayData>() }
    var showTextDialog by remember { mutableStateOf(false) }
    var showWatermarkDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var exportFormat by remember { mutableStateOf(ExportFormat.JPEG) }
    var exportQuality by remember { mutableFloatStateOf(92f) }
    var textColor by remember { mutableIntStateOf(AndroidColor.WHITE) }

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    // Undo / Redo snapshot stacks
    val undoStack = remember { mutableStateListOf<EditorSnapshot>() }
    val redoStack = remember { mutableStateListOf<EditorSnapshot>() }

    fun snapshotNow(): EditorSnapshot = EditorSnapshot(
        adjustments = adjustments,
        selectedCropLabel = selectedCropLabel,
        strokes = strokes.toList(),
        textOverlays = textOverlays.toList()
    )

    fun pushUndo() {
        undoStack.add(snapshotNow())
        if (undoStack.size > 30) undoStack.removeAt(0)
        redoStack.clear()
    }

    fun applySnapshot(snap: EditorSnapshot) {
        adjustments = snap.adjustments
        selectedCropLabel = snap.selectedCropLabel
        strokes.clear()
        strokes.addAll(snap.strokes)
        textOverlays.clear()
        textOverlays.addAll(snap.textOverlays)
    }

    fun performUndo() {
        if (undoStack.isEmpty()) return
        redoStack.add(snapshotNow())
        applySnapshot(undoStack.removeAt(undoStack.lastIndex))
    }

    fun performRedo() {
        if (redoStack.isEmpty()) return
        undoStack.add(snapshotNow())
        applySnapshot(redoStack.removeAt(redoStack.lastIndex))
    }

    LaunchedEffect(mediaItem.uri) {
        sourceBitmap = ImageEditorEngine.loadOrientedBitmap(context, mediaItem.uri, maxDimension = 1800)
    }

    DisposableEffect(Unit) {
        onDispose {
            sourceBitmap?.recycle()
            sourceBitmap = null
        }
    }

    if (showTextDialog) {
        TextInputDialog(
            title = "Add text overlay",
            placeholder = "Type your caption…",
            confirmLabel = "Add",
            onDismiss = { showTextDialog = false },
            onConfirm = { caption ->
                showTextDialog = false
                pushUndo()
                textOverlays.add(
                    TextOverlayData(
                        text = caption,
                        xNorm = 0.5f,
                        yNorm = 0.5f,
                        colorArgb = textColor,
                        sizeNorm = 0.085f
                    )
                )
            }
        )
    }

    if (showWatermarkDialog) {
        TextInputDialog(
            title = "Watermark",
            initialValue = adjustments.watermarkText,
            placeholder = "e.g., © dhammaedition",
            confirmLabel = "Apply",
            onDismiss = { showWatermarkDialog = false },
            onConfirm = { text ->
                showWatermarkDialog = false
                pushUndo()
                adjustments = adjustments.copy(watermarkText = text.trim())
            }
        )
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Save Edited Copy") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Your original photo will never be overwritten. Saved copies are re-encoded cleanly without source EXIF metadata.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("Format", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExportFormat.entries.forEach { fmt ->
                            FilterChip(
                                selected = exportFormat == fmt,
                                onClick = { exportFormat = fmt },
                                label = { Text(fmt.label) }
                            )
                        }
                    }
                    if (exportFormat != ExportFormat.PNG) {
                        Text(
                            "Quality: ${exportQuality.toInt()}%",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Slider(
                            value = exportQuality,
                            onValueChange = { exportQuality = it },
                            valueRange = 50f..100f
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExportDialog = false
                        val src = sourceBitmap ?: return@Button
                        isSaving = true
                        scope.launch {
                            runCatching {
                                val rendered = ImageEditorEngine.renderEditedBitmap(
                                    source = src,
                                    adjustments = adjustments,
                                    strokes = strokes.toList(),
                                    textOverlays = textOverlays.toList()
                                )
                                val base = mediaItem.displayName.substringBeforeLast('.')
                                val name = "${base}_edited_${System.currentTimeMillis() % 100000}.${exportFormat.ext}"
                                val compressFormat = when (exportFormat) {
                                    ExportFormat.JPEG -> Bitmap.CompressFormat.JPEG
                                    ExportFormat.PNG -> Bitmap.CompressFormat.PNG
                                    ExportFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                        Bitmap.CompressFormat.WEBP_LOSSY
                                    } else {
                                        @Suppress("DEPRECATION")
                                        Bitmap.CompressFormat.WEBP
                                    }
                                }
                                val res = MediaOperations.saveBitmapToGallery(
                                    context = context,
                                    bitmap = rendered,
                                    displayName = name,
                                    subfolder = "Gallery/Edited",
                                    format = compressFormat,
                                    quality = exportQuality.toInt()
                                )
                                rendered.recycle()
                                res.getOrThrow()
                            }.onSuccess {
                                repository.refreshMedia()
                                snackbarHostState.showSnackbar("Saved ${exportFormat.label} copy to Pictures/Gallery/Edited")
                            }.onFailure {
                                snackbarHostState.showSnackbar(it.message ?: "Failed to save edited copy")
                            }
                            isSaving = false
                        }
                    }
                ) {
                    Text("Save Copy")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) { Text("Cancel") }
            }
        )
    }

    val composeColorMatrix = remember(adjustments, showOriginalCompare) {
        if (showOriginalCompare) {
            null
        } else {
            val androidMatrix = ImageEditorEngine.buildColorMatrix(adjustments)
            ColorFilter.colorMatrix(ColorMatrix(androidMatrix.array))
        }
    }

    val paletteColors = remember {
        listOf(
            AndroidColor.WHITE,
            AndroidColor.BLACK,
            AndroidColor.parseColor("#8B7CFF"),
            AndroidColor.parseColor("#60A5FA"),
            AndroidColor.parseColor("#34D399"),
            AndroidColor.parseColor("#FBBF24"),
            AndroidColor.parseColor("#FB7185")
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                }
                Text(
                    "Edit",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { performUndo() },
                    enabled = undoStack.isNotEmpty()
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.Undo,
                        "Undo",
                        tint = if (undoStack.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.35f)
                    )
                }
                IconButton(
                    onClick = { performRedo() },
                    enabled = redoStack.isNotEmpty()
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.Redo,
                        "Redo",
                        tint = if (redoStack.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.35f)
                    )
                }
                IconButton(onClick = { showOriginalCompare = !showOriginalCompare }) {
                    Icon(
                        Icons.Outlined.Compare,
                        "Compare original",
                        tint = if (showOriginalCompare) MaterialTheme.colorScheme.primary else Color.White
                    )
                }
                IconButton(onClick = {
                    pushUndo()
                    adjustments = ImageAdjustments()
                    selectedCropLabel = "Full"
                    strokes.clear()
                    textOverlays.clear()
                }) {
                    Icon(Icons.Outlined.RestartAlt, "Reset", tint = Color.White)
                }
                Button(
                    onClick = { showExportDialog = true },
                    enabled = !isSaving && sourceBitmap != null,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text("Save", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // Live Canvas Preview
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(12.dp)
                    .onSizeChanged { canvasSize = it },
                contentAlignment = Alignment.Center
            ) {
                val bmp = sourceBitmap
                if (bmp == null) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                } else {
                    val bmpRatio = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()).coerceIn(0.25f, 4f)
                    Box(
                        modifier = Modifier
                            .aspectRatio(bmpRatio)
                            .then(
                                if (activeTab == EditorTab.DRAW && !showOriginalCompare) {
                                    Modifier.pointerInput(brushColor, brushSize) {
                                        detectDragGestures(
                                            onDragStart = { offset ->
                                                val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                val ny = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                activePoints = listOf(nx to ny)
                                            },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                val nx = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                val ny = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                activePoints = activePoints + (nx to ny)
                                            },
                                            onDragEnd = {
                                                if (activePoints.size >= 2) {
                                                    pushUndo()
                                                    strokes.add(
                                                        DrawStrokeData(
                                                            points = activePoints,
                                                            colorArgb = brushColor,
                                                            strokeWidthNorm = brushSize
                                                        )
                                                    )
                                                }
                                                activePoints = emptyList()
                                            }
                                        )
                                    }
                                } else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Editing preview",
                            contentScale = ContentScale.FillBounds,
                            colorFilter = composeColorMatrix,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    if (!showOriginalCompare) {
                                        rotationZ = adjustments.rotationDegrees.toFloat()
                                        scaleX = if (adjustments.flipHorizontal) -1f else 1f
                                        scaleY = if (adjustments.flipVertical) -1f else 1f
                                    }
                                }
                        )

                        // Drawing, vignette, watermark & crop overlay preview
                        if (!showOriginalCompare) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                if (adjustments.vignette > 0.01f) {
                                    val radius = maxOf(size.width, size.height) * 0.72f
                                    drawRect(
                                        brush = androidx.compose.ui.graphics.Brush.radialGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color.Black.copy(alpha = (adjustments.vignette * 0.85f).coerceIn(0f, 0.85f))
                                            ),
                                            center = Offset(size.width / 2f, size.height / 2f),
                                            radius = radius
                                        )
                                    )
                                }

                                val ref = minOf(size.width, size.height)
                                val allStrokes = strokes + if (activePoints.size >= 2) {
                                    listOf(DrawStrokeData(activePoints, brushColor, brushSize))
                                } else emptyList()

                                allStrokes.forEach { st ->
                                    if (st.points.size < 2) return@forEach
                                    val path = Path().apply {
                                        moveTo(st.points.first().first * size.width, st.points.first().second * size.height)
                                        for (i in 1 until st.points.size) {
                                            lineTo(st.points[i].first * size.width, st.points[i].second * size.height)
                                        }
                                    }
                                    drawPath(
                                        path = path,
                                        color = Color(st.colorArgb),
                                        style = Stroke(
                                            width = (st.strokeWidthNorm * ref).coerceAtLeast(3f),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }

                                // Visualize crop border when cropped
                                if (!adjustments.crop.isFull) {
                                    val c = adjustments.crop
                                    drawRect(
                                        color = Color(0xFF8B7CFF),
                                        topLeft = Offset(c.left * size.width, c.top * size.height),
                                        size = androidx.compose.ui.geometry.Size(
                                            (c.right - c.left) * size.width,
                                            (c.bottom - c.top) * size.height
                                        ),
                                        style = Stroke(width = 3f)
                                    )
                                }
                            }

                            // Text overlays preview
                            textOverlays.forEach { overlay ->
                                Text(
                                    text = overlay.text,
                                    color = Color(overlay.colorArgb),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Subtle watermark preview
                            if (adjustments.watermarkText.isNotBlank()) {
                                Text(
                                    text = adjustments.watermarkText,
                                    color = Color.White.copy(alpha = 0.72f),
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(10.dp)
                                )
                            }
                        }

                        if (showOriginalCompare) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 8.dp)
                            ) {
                                Text(
                                    "Original",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Tool panel
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(top = 12.dp, bottom = 8.dp)) {
                    // Contextual tool controls
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(114.dp)
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        when (activeTab) {
                            EditorTab.CROP -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        TextButton(onClick = {
                                            pushUndo()
                                            adjustments = adjustments.copy(
                                                rotationDegrees = (adjustments.rotationDegrees + 90) % 360
                                            )
                                        }) {
                                            Icon(Icons.AutoMirrored.Outlined.RotateRight, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Rotate")
                                        }
                                        TextButton(onClick = {
                                            pushUndo()
                                            adjustments = adjustments.copy(flipHorizontal = !adjustments.flipHorizontal)
                                        }) {
                                            Icon(Icons.Outlined.Flip, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Flip H")
                                        }
                                        TextButton(onClick = {
                                            pushUndo()
                                            adjustments = adjustments.copy(flipVertical = !adjustments.flipVertical)
                                        }) {
                                            Icon(Icons.Outlined.Flip, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Flip V")
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val presets = listOf(
                                            "Full" to CropRectNorm(),
                                            "1:1" to ImageEditorEngine.buildRotatedCropRect(RectF(0.12f, 0.12f, 0.88f, 0.88f)),
                                            "4:3" to ImageEditorEngine.buildRotatedCropRect(RectF(0.05f, 0.15f, 0.95f, 0.85f)),
                                            "16:9" to ImageEditorEngine.buildRotatedCropRect(RectF(0f, 0.22f, 1f, 0.78f)),
                                            "3:4" to ImageEditorEngine.buildRotatedCropRect(RectF(0.15f, 0.05f, 0.85f, 0.95f))
                                        )
                                        presets.forEach { (label, rect) ->
                                            FilterChip(
                                                selected = selectedCropLabel == label,
                                                onClick = {
                                                    pushUndo()
                                                    selectedCropLabel = label
                                                    adjustments = adjustments.copy(crop = rect)
                                                },
                                                label = { Text(label) }
                                            )
                                        }
                                    }
                                }
                            }

                            EditorTab.ADJUST -> {
                                var sliderUndoCaptured by remember { mutableStateOf(false) }
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilterChip(
                                            selected = adjustments.grayscale,
                                            onClick = {
                                                pushUndo()
                                                adjustments = adjustments.copy(grayscale = !adjustments.grayscale)
                                            },
                                            label = { Text("B&W", style = MaterialTheme.typography.labelMedium) }
                                        )
                                        AdjustParam.entries.forEach { param ->
                                            FilterChip(
                                                selected = activeAdjust == param,
                                                onClick = { activeAdjust = param },
                                                label = { Text(param.label, style = MaterialTheme.typography.labelMedium) }
                                            )
                                        }
                                    }
                                    val (value, range) = when (activeAdjust) {
                                        AdjustParam.BRIGHTNESS -> adjustments.brightness to (-1f..1f)
                                        AdjustParam.EXPOSURE -> adjustments.exposure to (-1f..1f)
                                        AdjustParam.CONTRAST -> adjustments.contrast to (-1f..1f)
                                        AdjustParam.HIGHLIGHTS -> adjustments.highlights to (-1f..1f)
                                        AdjustParam.SHADOWS -> adjustments.shadows to (-1f..1f)
                                        AdjustParam.SATURATION -> adjustments.saturation to (-1f..1f)
                                        AdjustParam.TEMPERATURE -> adjustments.temperature to (-1f..1f)
                                        AdjustParam.TINT -> adjustments.tint to (-1f..1f)
                                        AdjustParam.HUE -> adjustments.hueDegrees to (-180f..180f)
                                        AdjustParam.SHARPNESS -> adjustments.sharpness to (0f..1f)
                                        AdjustParam.BLUR -> adjustments.blur to (0f..1f)
                                        AdjustParam.VIGNETTE -> adjustments.vignette to (0f..1f)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Slider(
                                            value = value,
                                            onValueChange = { v ->
                                                if (!sliderUndoCaptured) {
                                                    pushUndo()
                                                    sliderUndoCaptured = true
                                                }
                                                adjustments = when (activeAdjust) {
                                                    AdjustParam.BRIGHTNESS -> adjustments.copy(brightness = v)
                                                    AdjustParam.EXPOSURE -> adjustments.copy(exposure = v)
                                                    AdjustParam.CONTRAST -> adjustments.copy(contrast = v)
                                                    AdjustParam.HIGHLIGHTS -> adjustments.copy(highlights = v)
                                                    AdjustParam.SHADOWS -> adjustments.copy(shadows = v)
                                                    AdjustParam.SATURATION -> adjustments.copy(saturation = v)
                                                    AdjustParam.TEMPERATURE -> adjustments.copy(temperature = v)
                                                    AdjustParam.TINT -> adjustments.copy(tint = v)
                                                    AdjustParam.HUE -> adjustments.copy(hueDegrees = v)
                                                    AdjustParam.SHARPNESS -> adjustments.copy(sharpness = v)
                                                    AdjustParam.BLUR -> adjustments.copy(blur = v)
                                                    AdjustParam.VIGNETTE -> adjustments.copy(vignette = v)
                                                }
                                            },
                                            onValueChangeFinished = { sliderUndoCaptured = false },
                                            valueRange = range,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (activeAdjust == AdjustParam.HUE) "${value.toInt()}°" else "${(value * 100).toInt()}",
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.width(40.dp)
                                        )
                                    }
                                }
                            }

                            EditorTab.FILTER -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterPreset.entries.forEach { preset ->
                                        val selected = adjustments.filter == preset
                                        Surface(
                                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    pushUndo()
                                                    adjustments = adjustments.copy(filter = preset)
                                                }
                                        ) {
                                            Text(
                                                text = preset.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            EditorTab.DRAW -> {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            paletteColors.forEach { c ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(c))
                                                        .border(
                                                            width = if (brushColor == c) 2.5.dp else 0.dp,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            shape = CircleShape
                                                        )
                                                        .clickable { brushColor = c }
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                if (strokes.isNotEmpty()) {
                                                    pushUndo()
                                                    strokes.removeAt(strokes.lastIndex)
                                                }
                                            }
                                        ) {
                                            Icon(Icons.AutoMirrored.Outlined.Undo, "Undo stroke")
                                        }
                                    }
                                    Slider(
                                        value = brushSize,
                                        onValueChange = { brushSize = it },
                                        valueRange = 0.005f..0.045f
                                    )
                                }
                            }

                            EditorTab.TEXT -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        paletteColors.forEach { c ->
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(c))
                                                    .border(
                                                        width = if (textColor == c) 2.5.dp else 0.dp,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        shape = CircleShape
                                                    )
                                                    .clickable { textColor = c }
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { showTextDialog = true },
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text("Add Text")
                                        }
                                        FilterChip(
                                            selected = adjustments.watermarkText.isNotBlank(),
                                            onClick = { showWatermarkDialog = true },
                                            label = { Text(if (adjustments.watermarkText.isBlank()) "Watermark" else "Edit Mark") }
                                        )
                                        if (textOverlays.isNotEmpty() || adjustments.watermarkText.isNotBlank()) {
                                            TextButton(onClick = {
                                                pushUndo()
                                                textOverlays.clear()
                                                adjustments = adjustments.copy(watermarkText = "")
                                            }) {
                                                Text("Clear")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom tool selector tabs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        EditorTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            val tint = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { activeTab = tab }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(tab.icon, tab.label, tint = tint, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.height(2.dp))
                                Text(tab.label, style = MaterialTheme.typography.labelSmall, color = tint)
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 170.dp)
        )
    }
}
