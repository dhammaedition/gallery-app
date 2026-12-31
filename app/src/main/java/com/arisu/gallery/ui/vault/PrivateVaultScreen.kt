package com.arisu.gallery.ui.vault

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import coil.compose.AsyncImage
import com.arisu.gallery.core.common.FormatUtils
import com.arisu.gallery.core.media.MediaOpResult
import com.arisu.gallery.core.media.MediaOperations
import com.arisu.gallery.core.security.BiometricAuthHelper
import com.arisu.gallery.core.security.PinManager
import com.arisu.gallery.data.model.AppSettings
import com.arisu.gallery.data.model.MediaItem
import com.arisu.gallery.data.model.VaultEntry
import com.arisu.gallery.data.repository.GalleryRepository
import com.arisu.gallery.data.repository.VaultRepository
import com.arisu.gallery.ui.components.ConfirmDialog
import com.arisu.gallery.ui.components.GalleryEmptyState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

private enum class VaultPinMode { SETUP_FIRST, SETUP_CONFIRM, UNLOCK, CHANGE_VERIFY, CHANGE_NEW }

@Composable
fun PrivateVaultScreen(
    pinManager: PinManager,
    vaultRepository: VaultRepository,
    galleryRepository: GalleryRepository,
    settings: AppSettings,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var isUnlocked by remember { mutableStateOf(false) }
    var pinMode by remember {
        mutableStateOf(if (pinManager.isPinSet()) VaultPinMode.UNLOCK else VaultPinMode.SETUP_FIRST)
    }
    var enteredPin by remember { mutableStateOf("") }
    var firstSetupPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    var lockoutSeconds by remember { mutableIntStateOf(pinManager.remainingLockoutSeconds()) }

    val entries by vaultRepository.entriesFlow.collectAsState(initial = emptyList())
    val allMedia by galleryRepository.visibleMediaFlow.collectAsState(initial = emptyList())

    var showImportPicker by remember { mutableStateOf(false) }
    var isImporting by remember { mutableStateOf(false) }
    var selectedVaultEntry by remember { mutableStateOf<VaultEntry?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var previewTempFile by remember { mutableStateOf<File?>(null) }
    var entryToDelete by remember { mutableStateOf<VaultEntry?>(null) }
    var pendingOriginalToTrash by remember { mutableStateOf<MediaItem?>(null) }

    val trashOriginalLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            scope.launch {
                galleryRepository.refreshMedia()
                snackbarHostState.showSnackbar("Original removed from public gallery")
            }
        }
    }

    // Lock vault when app moves to background & clean decrypted temp files
    DisposableEffect(lifecycleOwner) {
        var backgroundedAt = 0L
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    backgroundedAt = System.currentTimeMillis()
                    vaultRepository.wipeTempPreviews()
                }
                Lifecycle.Event.ON_START -> {
                    if (isUnlocked && backgroundedAt > 0L) {
                        val elapsed = (System.currentTimeMillis() - backgroundedAt) / 1000L
                        if (elapsed >= settings.vaultAutoLockSeconds) {
                            isUnlocked = false
                            enteredPin = ""
                            pinMode = VaultPinMode.UNLOCK
                            selectedVaultEntry = null
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            vaultRepository.wipeTempPreviews()
        }
    }

    // Lockout countdown ticker
    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0) {
            delay(1000L)
            lockoutSeconds = pinManager.remainingLockoutSeconds()
        }
    }

    // Auto-show biometric prompt on unlock screen
    LaunchedEffect(isUnlocked, pinMode, settings.vaultBiometricEnabled) {
        if (!isUnlocked && pinMode == VaultPinMode.UNLOCK && settings.vaultBiometricEnabled &&
            activity != null && BiometricAuthHelper.canAuthenticate(context)
        ) {
            BiometricAuthHelper.showPrompt(
                activity = activity,
                onSuccess = {
                    isUnlocked = true
                    pinError = null
                    enteredPin = ""
                },
                onError = { /* User can fall back to PIN */ }
            )
        }
    }

    // Prevent screenshots & hide content from Recents while Private Vault is unlocked
    DisposableEffect(isUnlocked, activity) {
        if (isUnlocked) {
            activity?.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            activity?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    // Load decrypted full image when user opens a vault entry
    LaunchedEffect(selectedVaultEntry) {
        val previous = previewBitmap
        previewBitmap = null
        previewTempFile?.delete()
        previewTempFile = null
        val entry = selectedVaultEntry
        if (entry == null) {
            // Delay recycle slightly so Compose finishes detaching frame safely
            if (previous != null && !previous.isRecycled) previous.recycle()
            return@LaunchedEffect
        }
        val file = vaultRepository.decryptToTempFile(entry).getOrNull() ?: return@LaunchedEffect
        previewTempFile = file
        if (!entry.isVideo) {
            previewBitmap = BitmapFactory.decodeFile(file.absolutePath)
        }
        if (previous != null && !previous.isRecycled) previous.recycle()
    }

    // Confirm removing public original after encryption
    pendingOriginalToTrash?.let { original ->
        ConfirmDialog(
            title = "Remove original from gallery?",
            message = "An encrypted copy of \"${original.displayName}\" is now safe in Private Vault. Move the unencrypted original to Recently Deleted?",
            confirmLabel = "Move to Trash",
            onDismiss = { pendingOriginalToTrash = null },
            onConfirm = {
                pendingOriginalToTrash = null
                scope.launch {
                    when (val res = MediaOperations.moveToTrash(context, listOf(original))) {
                        is MediaOpResult.NeedsPermission -> {
                            trashOriginalLauncher.launch(
                                IntentSenderRequest.Builder(res.intentSender).build()
                            )
                        }
                        is MediaOpResult.Success -> galleryRepository.refreshMedia()
                        is MediaOpResult.Error -> snackbarHostState.showSnackbar(res.message)
                    }
                }
            }
        )
    }

    entryToDelete?.let { entry ->
        ConfirmDialog(
            title = "Permanently erase file?",
            message = "\"${entry.originalName}\" will be securely overwritten and deleted from Private Vault.",
            confirmLabel = "Erase",
            destructive = true,
            onDismiss = { entryToDelete = null },
            onConfirm = {
                entryToDelete = null
                selectedVaultEntry = null
                scope.launch {
                    vaultRepository.deleteEntry(entry)
                    snackbarHostState.showSnackbar("Securely erased")
                }
            }
        )
    }

    // Import Picker Modal Sheet
    if (showImportPicker) {
        ModalBottomSheet(
            onDismissRequest = { showImportPicker = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(460.dp)
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    "Import to Private Vault",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
                Text(
                    "Selected media is encrypted locally with Android Keystore AES-256-GCM.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(allMedia, key = { it.stableKey }) { media ->
                        val req = remember(media.uriString) {
                            coil.request.ImageRequest.Builder(context)
                                .data(media.uri)
                                .size(300, 300)
                                .build()
                        }
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    showImportPicker = false
                                    isImporting = true
                                    scope.launch {
                                        vaultRepository.importMediaItem(media)
                                            .onSuccess {
                                                snackbarHostState.showSnackbar("Encrypted in Private Vault")
                                                pendingOriginalToTrash = media
                                            }
                                            .onFailure {
                                                snackbarHostState.showSnackbar(it.message ?: "Import failed")
                                            }
                                        isImporting = false
                                    }
                                }
                        ) {
                            AsyncImage(
                                model = req,
                                contentDescription = media.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Decrypted full-screen preview dialog
    selectedVaultEntry?.let { entry ->
        Dialog(
            onDismissRequest = { selectedVaultEntry = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .statusBarsPadding()
            ) {
                if (entry.isVideo) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            entry.originalName,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Encrypted video (${FormatUtils.formatBytes(entry.sizeBytes)})\nExport to play externally or restore to Gallery.",
                            color = Color.White.copy(alpha = 0.7f),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    val bmp = previewBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = entry.originalName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }

                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { selectedVaultEntry = null }) {
                        Icon(Icons.Filled.Close, "Close", tint = Color.White)
                    }
                    Text(
                        entry.originalName,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        scope.launch {
                            vaultRepository.exportEntryToGallery(entry)
                                .onSuccess {
                                    galleryRepository.refreshMedia()
                                    snackbarHostState.showSnackbar("Exported to Pictures/Gallery Restored")
                                }
                                .onFailure {
                                    snackbarHostState.showSnackbar(it.message ?: "Export failed")
                                }
                        }
                    }) {
                        Icon(Icons.Outlined.FileUpload, "Export to Gallery", tint = Color.White)
                    }
                    IconButton(onClick = { entryToDelete = entry }) {
                        Icon(Icons.Outlined.DeleteOutline, "Delete permanently", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        if (!isUnlocked) {
            // PIN Setup / Unlock Screen
            VaultLockView(
                mode = pinMode,
                pinLength = enteredPin.length,
                errorMessage = if (lockoutSeconds > 0) "Too many attempts. Try again in ${lockoutSeconds}s." else pinError,
                biometricAvailable = pinMode == VaultPinMode.UNLOCK &&
                    settings.vaultBiometricEnabled &&
                    activity != null &&
                    BiometricAuthHelper.canAuthenticate(context),
                onDigit = { d ->
                    if (lockoutSeconds > 0 || enteredPin.length >= 4) return@VaultLockView
                    pinError = null
                    enteredPin += d
                    if (enteredPin.length == 4) {
                        val candidate = enteredPin
                        when (pinMode) {
                            VaultPinMode.SETUP_FIRST, VaultPinMode.CHANGE_NEW -> {
                                firstSetupPin = candidate
                                enteredPin = ""
                                pinMode = VaultPinMode.SETUP_CONFIRM
                            }
                            VaultPinMode.SETUP_CONFIRM -> {
                                if (candidate == firstSetupPin) {
                                    enteredPin = ""
                                    scope.launch {
                                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                                            pinManager.setPin(candidate)
                                        }
                                        isUnlocked = true
                                    }
                                } else {
                                    pinError = "PINs did not match. Try again."
                                    enteredPin = ""
                                    pinMode = VaultPinMode.SETUP_FIRST
                                }
                            }
                            VaultPinMode.UNLOCK -> {
                                enteredPin = ""
                                scope.launch {
                                    val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                                        pinManager.verifyPin(candidate)
                                    }
                                    if (ok) {
                                        isUnlocked = true
                                    } else {
                                        lockoutSeconds = pinManager.remainingLockoutSeconds()
                                        pinError = "Incorrect PIN"
                                    }
                                }
                            }
                            VaultPinMode.CHANGE_VERIFY -> {
                                enteredPin = ""
                                scope.launch {
                                    val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                                        pinManager.verifyPin(candidate)
                                    }
                                    if (ok) {
                                        pinMode = VaultPinMode.CHANGE_NEW
                                    } else {
                                        pinError = "Incorrect current PIN"
                                    }
                                }
                            }
                        }
                    }
                },
                onBackspace = {
                    if (enteredPin.isNotEmpty()) {
                        enteredPin = enteredPin.dropLast(1)
                    }
                },
                onBiometricClick = {
                    if (activity != null) {
                        BiometricAuthHelper.showPrompt(
                            activity = activity,
                            onSuccess = {
                                isUnlocked = true
                                enteredPin = ""
                                pinError = null
                            },
                            onError = { pinError = it }
                        )
                    }
                }
            )
        } else {
            // Unlocked Private Vault Gallery
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            androidx.compose.ui.res.stringResource(com.arisu.gallery.R.string.vault_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.Shield,
                                null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "AES-256-GCM Encrypted • ${entries.size} items",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = { showImportPicker = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = "Import media")
                    }
                    IconButton(onClick = {
                        isUnlocked = false
                        enteredPin = ""
                        pinMode = VaultPinMode.CHANGE_VERIFY
                    }) {
                        Icon(Icons.Outlined.Key, contentDescription = "Change PIN")
                    }
                    IconButton(onClick = {
                        isUnlocked = false
                        enteredPin = ""
                        pinMode = VaultPinMode.UNLOCK
                        vaultRepository.wipeTempPreviews()
                    }) {
                        Icon(Icons.Outlined.LockOpen, contentDescription = "Lock vault")
                    }
                }

                if (isImporting) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(12.dp))
                            Text("Encrypting file with Android Keystore…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (entries.isEmpty()) {
                    GalleryEmptyState(
                        icon = Icons.Outlined.Lock,
                        title = "Vault is empty",
                        subtitle = "Import sensitive photos or videos. Files are encrypted with hardware-backed AES-256-GCM and stored privately on this device.",
                        actionLabel = "Import media",
                        onAction = { showImportPicker = true }
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 104.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(entries, key = { it.id }) { entry ->
                            VaultThumbnailCell(
                                entry = entry,
                                vaultRepository = vaultRepository,
                                onClick = { selectedVaultEntry = entry }
                            )
                        }
                    }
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
private fun VaultThumbnailCell(
    entry: VaultEntry,
    vaultRepository: VaultRepository,
    onClick: () -> Unit
) {
    var thumb by remember(entry.id) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(entry.id) {
        thumb = vaultRepository.decryptThumbnail(entry)
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        val bmp = thumb
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = entry.originalName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                Icons.Outlined.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
        if (entry.isVideo) {
            Surface(
                color = Color.Black.copy(alpha = 0.55f),
                shape = CircleShape,
                modifier = Modifier.size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun VaultLockView(
    mode: VaultPinMode,
    pinLength: Int,
    errorMessage: String?,
    biometricAvailable: Boolean,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onBiometricClick: () -> Unit
) {
    val heading = when (mode) {
        VaultPinMode.SETUP_FIRST -> "Create Vault PIN"
        VaultPinMode.SETUP_CONFIRM -> "Confirm Vault PIN"
        VaultPinMode.UNLOCK -> androidx.compose.ui.res.stringResource(com.arisu.gallery.R.string.vault_title)
        VaultPinMode.CHANGE_VERIFY -> "Enter Current PIN"
        VaultPinMode.CHANGE_NEW -> "Enter New PIN"
    }
    val subtitle = when (mode) {
        VaultPinMode.SETUP_FIRST -> "Choose a 4-digit PIN to secure your AES-256 encrypted vault"
        VaultPinMode.SETUP_CONFIRM -> "Re-enter your PIN to confirm"
        VaultPinMode.UNLOCK -> "Enter your PIN or use biometrics to unlock"
        VaultPinMode.CHANGE_VERIFY -> "Verify your identity before changing PIN"
        VaultPinMode.CHANGE_NEW -> "Choose a new 4-digit PIN"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = CircleShape,
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(heading, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(28.dp))

        // 4 PIN dots
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            repeat(4) { idx ->
                val filled = idx < pinLength
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(
                            if (filled) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = errorMessage.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.height(20.dp)
        )

        Spacer(Modifier.height(20.dp))

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf(if (biometricAvailable) "BIO" else "", "0", "DEL")
        )

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    row.forEach { key ->
                        when (key) {
                            "" -> Spacer(Modifier.size(72.dp))
                            "BIO" -> {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onBiometricClick)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Outlined.Fingerprint,
                                            contentDescription = "Unlock with biometrics",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                            }
                            "DEL" -> {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onBackspace)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.AutoMirrored.Outlined.Backspace,
                                            contentDescription = "Backspace",
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            else -> {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .clickable { onDigit(key) }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = key,
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(52.dp))
    }
}
