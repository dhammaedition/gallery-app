package com.iarisu.gallery.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.iarisu.gallery.BuildConfig
import com.iarisu.gallery.core.datastore.AppPreferencesDataStore
import com.iarisu.gallery.core.theme.AccentColorOption
import com.iarisu.gallery.core.theme.ThemeModeOption
import com.iarisu.gallery.data.model.AppSettings
import com.iarisu.gallery.data.repository.GalleryRepository
import com.iarisu.gallery.ui.components.GalleryEmptyState
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    preferences: AppPreferencesDataStore,
    onBack: () -> Unit,
    onOpenHiddenAlbums: () -> Unit,
    onOpenStorageAnalyzer: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val settings by preferences.settingsFlow.collectAsState(initial = AppSettings())
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = preferences.exportSettingsJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    snackbarHostState.showSnackbar("Settings backup exported")
                }.onFailure {
                    snackbarHostState.showSnackbar(it.message ?: "Export failed")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: throw IllegalStateException("Cannot read backup file")
                    preferences.importSettingsJson(text)
                }.onSuccess { ok ->
                    snackbarHostState.showSnackbar(
                        if (ok) "Settings restored successfully" else "Invalid Gallery settings backup file"
                    )
                }.onFailure {
                    snackbarHostState.showSnackbar(it.message ?: "Import failed")
                }
            }
        }
    }

    val currentTheme = ThemeModeOption.fromKey(settings.themeMode)
    val currentAccent = AccentColorOption.fromKey(settings.accentColor)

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
                Text("Settings", style = MaterialTheme.typography.titleLarge)
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Appearance
                item {
                    SettingsSectionHeader("Appearance")
                    SettingsCard {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Palette, null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(12.dp))
                                Text("Theme", style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ThemeModeOption.entries.forEach { option ->
                                    val selected = option == currentTheme
                                    Surface(
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                scope.launch { preferences.setThemeMode(option.key) }
                                            }
                                    ) {
                                        Text(
                                            text = when (option) {
                                                ThemeModeOption.AMOLED_DARK -> "AMOLED"
                                                ThemeModeOption.LIGHT -> "Light"
                                                ThemeModeOption.SYSTEM -> "System"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                            color = if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 10.dp, horizontal = 8.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(
                                "Accent colour (${currentAccent.label})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                AccentColorOption.entries.forEach { accent ->
                                    val selected = accent == currentAccent
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(accent.darkPrimary)
                                            .border(
                                                width = if (selected) 3.dp else 0.dp,
                                                color = MaterialTheme.colorScheme.onBackground,
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                scope.launch { preferences.setAccentColor(accent.key) }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                Icons.Filled.Check,
                                                contentDescription = accent.label,
                                                tint = androidx.compose.ui.graphics.Color.Black,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Grid & Display
                item {
                    SettingsSectionHeader("Grid & Display")
                    SettingsCard {
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.GridView, null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        "Photos grid columns: ${settings.gridColumns}",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Slider(
                                    value = settings.gridColumns.toFloat(),
                                    onValueChange = {
                                        scope.launch { preferences.setGridColumns(it.toInt()) }
                                    },
                                    valueRange = 2f..5f,
                                    steps = 2
                                )
                            }
                            SettingsSwitchRow(
                                icon = Icons.Outlined.HighQuality,
                                title = "High-resolution thumbnails",
                                subtitle = "Sharper previews on OLED displays (uses more memory)",
                                checked = settings.highQualityThumbnails,
                                onCheckedChange = { scope.launch { preferences.setHighQualityThumbnails(it) } }
                            )
                            SettingsSwitchRow(
                                icon = Icons.Outlined.GridView,
                                title = "Pinch-to-zoom grid",
                                subtitle = "Resize photo columns using two fingers",
                                checked = settings.pinchToZoomEnabled,
                                onCheckedChange = { scope.launch { preferences.setPinchToZoomEnabled(it) } }
                            )
                            SettingsSwitchRow(
                                icon = Icons.Outlined.Slideshow,
                                title = "Show video duration badges",
                                subtitle = "Display clip lengths on thumbnails",
                                checked = settings.showVideoDuration,
                                onCheckedChange = { scope.launch { preferences.setShowVideoDuration(it) } }
                            )
                            SettingsSwitchRow(
                                icon = Icons.Outlined.Info,
                                title = "Show file names on grid",
                                subtitle = "Overlay filenames on photo thumbnails",
                                checked = settings.showFileNames,
                                onCheckedChange = { scope.launch { preferences.setShowFileNames(it) } }
                            )
                        }
                    }
                }

                // Interaction & Motion
                item {
                    SettingsSectionHeader("Motion & Haptics")
                    SettingsCard {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            SettingsSwitchRow(
                                icon = Icons.Outlined.Animation,
                                title = "Smooth animations",
                                subtitle = "Subtle transitions and crossfades",
                                checked = settings.animationsEnabled,
                                onCheckedChange = { scope.launch { preferences.setAnimationsEnabled(it) } }
                            )
                            SettingsSwitchRow(
                                icon = Icons.Outlined.Vibration,
                                title = "Haptic feedback",
                                subtitle = "Subtle tactile confirmation during selection",
                                checked = settings.hapticsEnabled,
                                onCheckedChange = { scope.launch { preferences.setHapticsEnabled(it) } }
                            )
                        }
                    }
                }

                // Privacy & Vault
                item {
                    SettingsSectionHeader("Privacy & Vault")
                    SettingsCard {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            SettingsSwitchRow(
                                icon = Icons.Outlined.Fingerprint,
                                title = "Biometric vault unlock",
                                subtitle = "Allow fingerprint or face unlock in Private Vault",
                                checked = settings.vaultBiometricEnabled,
                                onCheckedChange = { scope.launch { preferences.setVaultBiometricEnabled(it) } }
                            )
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Timer, null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        "Auto-lock timeout: ${settings.vaultAutoLockSeconds}s",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Slider(
                                    value = settings.vaultAutoLockSeconds.toFloat().coerceIn(5f, 120f),
                                    onValueChange = {
                                        scope.launch { preferences.setVaultAutoLockSeconds(it.toInt()) }
                                    },
                                    valueRange = 5f..120f
                                )
                            }
                            SettingsLinkRow(
                                icon = Icons.Outlined.VisibilityOff,
                                title = "Hidden albums",
                                subtitle = "Manage folders hidden from normal browsing",
                                onClick = onOpenHiddenAlbums
                            )
                        }
                    }
                }

                // Storage & Backup
                item {
                    SettingsSectionHeader("Storage & Backup")
                    SettingsCard {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            SettingsLinkRow(
                                icon = Icons.Outlined.DataUsage,
                                title = "Storage analyser",
                                subtitle = "Inspect space used by photos, videos & folders",
                                onClick = onOpenStorageAnalyzer
                            )
                            SettingsLinkRow(
                                icon = Icons.Outlined.Backup,
                                title = "Export settings backup",
                                subtitle = "Save preferences locally as JSON",
                                onClick = { exportLauncher.launch("gallery_settings_backup.json") }
                            )
                            SettingsLinkRow(
                                icon = Icons.Outlined.Restore,
                                title = "Restore settings backup",
                                subtitle = "Load a previously exported JSON backup",
                                onClick = { importLauncher.launch(arrayOf("application/json")) }
                            )
                        }
                    }
                }

                // About
                item {
                    SettingsSectionHeader("About")
                    SettingsCard {
                        SettingsLinkRow(
                            icon = Icons.Outlined.Info,
                            title = "About Gallery",
                            subtitle = "Version ${BuildConfig.VERSION_NAME} • Designed & Developed by Amit Rao",
                            onClick = onOpenAbout
                        )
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

@Composable
fun HiddenAlbumsScreen(
    repository: GalleryRepository,
    onBack: () -> Unit
) {
    val allAlbums by repository.allAlbumsFlow.collectAsState(initial = emptyList())
    val hiddenAlbums = remember(allAlbums) { allAlbums.filter { it.isHidden } }
    val scope = rememberCoroutineScope()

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
            Text("Hidden Albums", style = MaterialTheme.typography.titleLarge)
        }

        if (hiddenAlbums.isEmpty()) {
            GalleryEmptyState(
                icon = Icons.Outlined.VisibilityOff,
                title = "No hidden albums",
                subtitle = "Long-press any album on the Albums tab to hide it from normal browsing. For encrypted storage, use Private Vault."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(hiddenAlbums, key = { it.id }) { album ->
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
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(album.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${album.itemCount} items",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = {
                                scope.launch {
                                    repository.setAlbumHidden(album.id, album.isCustom, false)
                                }
                            }) {
                                Icon(Icons.Outlined.Visibility, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Unhide")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
        content = content
    )
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
