package com.arisu.gallery.ui.settings

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Cached
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Gradient
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pinch
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.RoundedCorner
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Screenshot
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.SpaceBar
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.arisu.gallery.BuildConfig
import com.arisu.gallery.R
import com.arisu.gallery.core.common.AppStorageInfo
import com.arisu.gallery.core.common.CacheManager
import com.arisu.gallery.core.common.FormatUtils
import com.arisu.gallery.core.datastore.AppPreferencesDataStore
import com.arisu.gallery.core.theme.AccentColorOption
import com.arisu.gallery.core.theme.BackgroundStyleOption
import com.arisu.gallery.core.theme.GalleryRadii
import com.arisu.gallery.core.theme.GallerySpacing
import com.arisu.gallery.core.theme.LiquidGlass.glassPanel
import com.arisu.gallery.core.theme.ThemeModeOption
import com.arisu.gallery.core.theme.parseHexColorOrDefault
import com.arisu.gallery.core.theme.readableContentColorFor
import com.arisu.gallery.data.model.AppSettings
import com.arisu.gallery.data.model.MediaSortOrder
import com.arisu.gallery.data.repository.GalleryRepository
import com.arisu.gallery.ui.components.ConfirmDialog
import com.arisu.gallery.ui.components.GalleryEmptyState
import com.arisu.gallery.ui.components.SortSelectionSheet
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val GITHUB_RELEASES_URL = "https://github.com/dhammaedition/gallery-app/releases"

@Composable
fun SettingsScreen(
    preferences: AppPreferencesDataStore,
    showBackButton: Boolean = false,
    isVaultPinSet: Boolean = false,
    onBack: () -> Unit = {},
    onOpenHiddenAlbums: () -> Unit,
    onOpenPrivateVault: () -> Unit,
    onOpenStorageAnalyzer: () -> Unit,
    onOpenDiscover: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val settings by preferences.settingsFlow.collectAsState(initial = AppSettings())
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var storageInfo by remember { mutableStateOf<AppStorageInfo?>(null) }
    var confirmClearThumb by remember { mutableStateOf(false) }
    var confirmClearTemp by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var showCustomHexDialog by remember { mutableStateOf(false) }
    var showChangelogDialog by remember { mutableStateOf(false) }
    var hexDraft by remember(settings.customAccentHex) { mutableStateOf(settings.customAccentHex) }

    suspend fun refreshStorage() {
        storageInfo = CacheManager.inspect(context)
    }

    LaunchedEffect(Unit) { refreshStorage() }

    fun openExternalUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            scope.launch {
                snackbarHostState.showSnackbar("Open in browser: $url")
            }
        }
    }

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
                    snackbarHostState.showSnackbar(context.getString(R.string.msg_backup_exported))
                }.onFailure {
                    snackbarHostState.showSnackbar(it.message ?: context.getString(R.string.msg_export_failed))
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
                    val previousLang = settings.appLanguage
                    val ok = preferences.importSettingsJson(text)
                    val updatedLang = if (ok) preferences.settingsFlow.first().appLanguage else previousLang
                    ok to (ok && updatedLang != previousLang)
                }.onSuccess { (ok, languageChanged) ->
                    if (languageChanged) {
                        (context as? Activity)?.recreate()
                    } else {
                        snackbarHostState.showSnackbar(
                            context.getString(
                                if (ok) R.string.msg_backup_restored else R.string.msg_backup_invalid
                            )
                        )
                    }
                }.onFailure {
                    snackbarHostState.showSnackbar(it.message ?: context.getString(R.string.msg_import_failed))
                }
            }
        }
    }

    if (showCustomHexDialog) {
        val previewColor = parseHexColorOrDefault(hexDraft, MaterialTheme.colorScheme.primary)
        AlertDialog(
            onDismissRequest = { showCustomHexDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Custom accent colour") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(previewColor)
                                .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        )
                        OutlinedTextField(
                            value = hexDraft,
                            onValueChange = { input ->
                                hexDraft = input.take(9)
                            },
                            label = { Text("HEX code") },
                            placeholder = { Text("#8B7CFF") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("#8B7CFF", "#38BDF8", "#34D399", "#F59E0B", "#FB7185", "#A855F7").forEach { preset ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColorOrDefault(preset))
                                    .clickable { hexDraft = preset }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val cleaned = hexDraft.trim().let { if (it.startsWith("#")) it else "#$it" }
                    showCustomHexDialog = false
                    scope.launch {
                        preferences.setCustomAccentHex(cleaned)
                        preferences.setAccentColor(AccentColorOption.CUSTOM.key)
                    }
                }) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomHexDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    if (showChangelogDialog) {
        AlertDialog(
            onDismissRequest = { showChangelogDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("${stringResource(R.string.about_changelog)} — v${BuildConfig.VERSION_NAME}") },
            text = {
                Text(
                    stringResource(R.string.about_changelog_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = { showChangelogDialog = false }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }

    if (showSortSheet) {
        SortSelectionSheet(
            title = stringResource(R.string.settings_default_sorting),
            options = MediaSortOrder.entries,
            selected = MediaSortOrder.fromKey(settings.mediaSortOrder),
            labelOf = { it.label },
            onSelect = { scope.launch { preferences.setMediaSortOrder(it.key) } },
            onDismiss = { showSortSheet = false }
        )
    }

    if (confirmClearThumb) {
        ConfirmDialog(
            title = stringResource(R.string.dialog_clear_thumb_title),
            message = stringResource(
                R.string.dialog_clear_thumb_msg_fmt,
                FormatUtils.formatBytes(storageInfo?.thumbnailCacheBytes ?: 0L)
            ),
            confirmLabel = stringResource(R.string.action_clear_cache),
            onDismiss = { confirmClearThumb = false },
            onConfirm = {
                confirmClearThumb = false
                scope.launch {
                    val freed = CacheManager.clearThumbnailCache(context)
                    refreshStorage()
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.msg_thumb_cleared_fmt, FormatUtils.formatBytes(freed))
                    )
                }
            }
        )
    }

    if (confirmClearTemp) {
        ConfirmDialog(
            title = stringResource(R.string.dialog_clear_temp_title),
            message = stringResource(
                R.string.dialog_clear_temp_msg_fmt,
                FormatUtils.formatBytes(storageInfo?.tempCacheBytes ?: 0L)
            ),
            confirmLabel = stringResource(R.string.action_clear_temp),
            onDismiss = { confirmClearTemp = false },
            onConfirm = {
                confirmClearTemp = false
                scope.launch {
                    val freed = CacheManager.clearTemporaryCache(context)
                    refreshStorage()
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.msg_temp_cleared_fmt, FormatUtils.formatBytes(freed))
                    )
                }
            }
        )
    }

    val currentTheme = ThemeModeOption.fromKey(settings.themeMode)
    val currentAccent = AccentColorOption.fromKey(settings.accentColor)
    val currentSort = MediaSortOrder.fromKey(settings.mediaSortOrder)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .padding(start = if (showBackButton) 4.dp else GallerySpacing.lg, end = GallerySpacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBackButton) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                }
                Text(
                    text = stringResource(R.string.nav_settings),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            LazyColumn(
                contentPadding = PaddingValues(
                    start = GallerySpacing.lg,
                    end = GallerySpacing.lg,
                    top = GallerySpacing.xs,
                    bottom = 118.dp
                ),
                verticalArrangement = Arrangement.spacedBy(GallerySpacing.lg),
                modifier = Modifier.fillMaxSize()
            ) {
                // A. Appearance & Liquid Glass
                item {
                    SettingsSectionHeader(stringResource(R.string.settings_section_appearance))
                    SettingsCard {
                        Column(modifier = Modifier.padding(GallerySpacing.cardPadding)) {
                            OptionLabelRow(Icons.Outlined.Palette, stringResource(R.string.settings_theme))
                            Spacer(Modifier.height(GallerySpacing.sm))
                            SegmentedOptionRow(
                                options = listOf(
                                    ThemeModeOption.AMOLED_DARK.key to stringResource(R.string.label_amoled),
                                    ThemeModeOption.DARK.key to "Dark",
                                    ThemeModeOption.LIGHT.key to stringResource(R.string.label_light),
                                    ThemeModeOption.SYSTEM.key to stringResource(R.string.label_system)
                                ),
                                selectedKey = currentTheme.key,
                                onSelect = { scope.launch { preferences.setThemeMode(it) } }
                            )

                            Spacer(Modifier.height(GallerySpacing.lg))
                            OptionLabelRow(Icons.Outlined.ColorLens, stringResource(R.string.settings_accent_colour_fmt, currentAccent.label))
                            Spacer(Modifier.height(GallerySpacing.sm))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AccentColorOption.entries.forEach { accent ->
                                    val selected = accent == currentAccent
                                    val swatchColor = if (accent == AccentColorOption.CUSTOM) {
                                        parseHexColorOrDefault(settings.customAccentHex)
                                    } else {
                                        accent.darkPrimary
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.onBackground
                                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                if (accent == AccentColorOption.CUSTOM) {
                                                    showCustomHexDialog = true
                                                } else {
                                                    scope.launch { preferences.setAccentColor(accent.key) }
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                Icons.Filled.Check,
                                                contentDescription = accent.label,
                                                tint = readableContentColorFor(swatchColor),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(GallerySpacing.lg))
                            OptionLabelRow(Icons.Outlined.Layers, "Background style")
                            Spacer(Modifier.height(GallerySpacing.sm))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BackgroundStyleOption.entries.forEach { bg ->
                                    val selected = bg.key == settings.backgroundStyle
                                    Surface(
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { scope.launch { preferences.setBackgroundStyle(bg.key) } }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(bg.darkBg)
                                                    .border(1.dp, bg.glowTop, CircleShape)
                                            )
                                            Text(
                                                text = bg.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(GallerySpacing.lg))
                            OptionLabelRow(Icons.Outlined.AutoAwesomeMosaic, "Surface style")
                            Spacer(Modifier.height(GallerySpacing.sm))
                            SegmentedOptionRow(
                                options = listOf("glass" to "Glass", "elevated" to "Elevated", "minimal" to "Minimal"),
                                selectedKey = settings.surfaceStyle,
                                onSelect = { scope.launch { preferences.setSurfaceStyle(it) } }
                            )

                            Spacer(Modifier.height(GallerySpacing.lg))
                            OptionLabelRow(Icons.Outlined.Opacity, "Glass opacity: ${(settings.glassIntensity * 100).toInt()}%")
                            Slider(
                                value = settings.glassIntensity,
                                onValueChange = { scope.launch { preferences.setGlassIntensity(it) } },
                                valueRange = 0.15f..1.0f
                            )

                            Spacer(Modifier.height(GallerySpacing.xs))
                            val blurSuffix = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "" else " (Android 12+)"
                            OptionLabelRow(Icons.Outlined.BlurOn, "Backdrop blur: ${settings.blurIntensityDp} dp$blurSuffix")
                            Slider(
                                value = settings.blurIntensityDp.toFloat(),
                                onValueChange = { scope.launch { preferences.setBlurIntensityDp(it.toInt()) } },
                                valueRange = 0f..32f,
                                enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                            )

                            Spacer(Modifier.height(GallerySpacing.xs))
                            OptionLabelRow(Icons.Outlined.RoundedCorner, stringResource(R.string.settings_corner_radius_fmt, settings.thumbnailCornerRadiusDp))
                            Slider(
                                value = settings.thumbnailCornerRadiusDp.toFloat(),
                                onValueChange = { scope.launch { preferences.setThumbnailCornerRadiusDp(it.toInt()) } },
                                valueRange = 0f..24f
                            )

                            Spacer(Modifier.height(GallerySpacing.sm))
                            OptionLabelRow(Icons.Outlined.Home, "Navigation bar style")
                            Spacer(Modifier.height(GallerySpacing.sm))
                            SegmentedOptionRow(
                                options = listOf("floating_glass" to "Floating", "docked" to "Docked", "minimal" to "Minimal"),
                                selectedKey = settings.navStyle,
                                onSelect = { scope.launch { preferences.setNavStyle(it) } }
                            )

                            Spacer(Modifier.height(GallerySpacing.lg))
                            OptionLabelRow(Icons.Outlined.GridView, "Album appearance")
                            Spacer(Modifier.height(GallerySpacing.sm))
                            SegmentedOptionRow(
                                options = listOf("cards" to "Cards", "grid" to "Grid", "compact" to "Compact"),
                                selectedKey = settings.albumStyle,
                                onSelect = { scope.launch { preferences.setAlbumStyle(it) } }
                            )

                            Spacer(Modifier.height(GallerySpacing.lg))
                            OptionLabelRow(Icons.Outlined.SpaceBar, stringResource(R.string.settings_grid_spacing))
                            Spacer(Modifier.height(GallerySpacing.sm))
                            SegmentedOptionRow(
                                options = listOf(
                                    "compact" to stringResource(R.string.label_compact),
                                    "comfortable" to stringResource(R.string.label_comfortable)
                                ),
                                selectedKey = settings.gridSpacingMode,
                                onSelect = { scope.launch { preferences.setGridSpacingMode(it) } }
                            )

                            Spacer(Modifier.height(GallerySpacing.lg))
                            OptionLabelRow(Icons.Outlined.Language, stringResource(R.string.settings_app_language))
                            Spacer(Modifier.height(GallerySpacing.sm))
                            SegmentedOptionRow(
                                options = listOf(
                                    "system" to stringResource(R.string.label_system),
                                    "en" to stringResource(R.string.label_english),
                                    "hi" to stringResource(R.string.label_hindi)
                                ),
                                selectedKey = settings.appLanguage,
                                onSelect = { lang ->
                                    if (lang != settings.appLanguage) {
                                        scope.launch {
                                            preferences.setAppLanguage(lang)
                                            (context as? Activity)?.recreate()
                                        }
                                    }
                                }
                            )
                        }
                        SettingsDivider()
                        SettingsSwitchRow(
                            icon = Icons.Outlined.Gradient,
                            title = "Ambient glass tint",
                            subtitle = "Subtle colour glow behind translucent panels",
                            checked = settings.gradientEnabled,
                            onCheckedChange = { scope.launch { preferences.setGradientEnabled(it) } }
                        )
                    }
                }

                // B. Typography (with live preview)
                item {
                    SettingsSectionHeader("Typography")
                    SettingsCard {
                        Column(modifier = Modifier.padding(GallerySpacing.cardPadding)) {
                            // Live preview panel
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .glassPanel(RoundedCornerShape(14.dp), elevated = true)
                                    .padding(14.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Live Preview — Gallery",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "December 31, 2026 • 24 photos in Camera",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(Modifier.height(GallerySpacing.lg))
                            OptionLabelRow(Icons.Outlined.TextFields, "Font family (offline)")
                            Spacer(Modifier.height(GallerySpacing.sm))
                            SegmentedOptionRow(
                                options = listOf("system" to "System", "sans" to "Sans", "serif" to "Serif", "mono" to "Mono"),
                                selectedKey = settings.fontFamilyKey,
                                onSelect = { scope.launch { preferences.setFontFamilyKey(it) } }
                            )

                            Spacer(Modifier.height(GallerySpacing.lg))
                            OptionLabelRow(Icons.Outlined.TextFields, "Font weight")
                            Spacer(Modifier.height(GallerySpacing.sm))
                            SegmentedOptionRow(
                                options = listOf("normal" to "Regular", "medium" to "Medium", "bold" to "Bold"),
                                selectedKey = settings.fontWeightKey,
                                onSelect = { scope.launch { preferences.setFontWeightKey(it) } }
                            )

                            Spacer(Modifier.height(GallerySpacing.lg))
                            OptionLabelRow(Icons.Outlined.FormatSize, "Text size: ${(settings.textScale * 100).toInt()}%")
                            Slider(
                                value = settings.textScale,
                                onValueChange = { scope.launch { preferences.setTextScale(it) } },
                                valueRange = 0.85f..1.30f
                            )

                            Spacer(Modifier.height(GallerySpacing.xs))
                            OptionLabelRow(Icons.Outlined.ZoomIn, "Overall UI scale: ${(settings.uiScale * 100).toInt()}%")
                            Slider(
                                value = settings.uiScale,
                                onValueChange = { scope.launch { preferences.setUiScale(it) } },
                                valueRange = 0.90f..1.15f
                            )
                        }
                    }
                }

                // C. Gallery
                item {
                    SettingsSectionHeader(stringResource(R.string.settings_section_gallery))
                    SettingsCard {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Column(modifier = Modifier.padding(GallerySpacing.cardPadding)) {
                                OptionLabelRow(Icons.Outlined.GridView, stringResource(R.string.settings_grid_columns))
                                Spacer(Modifier.height(GallerySpacing.sm))
                                SegmentedOptionRow(
                                    options = listOf("2" to "2", "3" to "3", "4" to "4", "5" to "5"),
                                    selectedKey = settings.gridColumns.toString(),
                                    onSelect = { scope.launch { preferences.setGridColumns(it.toInt()) } }
                                )
                            }
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Outlined.DateRange,
                                title = stringResource(R.string.settings_date_grouping),
                                subtitle = stringResource(R.string.settings_date_grouping_sub),
                                checked = settings.dateGroupingEnabled,
                                onCheckedChange = { scope.launch { preferences.setDateGroupingEnabled(it) } }
                            )
                            SettingsDivider()
                            SettingsLinkRow(
                                icon = Icons.Outlined.DateRange,
                                title = stringResource(R.string.settings_default_sorting),
                                subtitle = currentSort.label,
                                onClick = { showSortSheet = true }
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Outlined.Videocam,
                                title = stringResource(R.string.settings_show_videos),
                                subtitle = stringResource(R.string.settings_show_videos_sub),
                                checked = settings.showVideosInPhotos,
                                onCheckedChange = { scope.launch { preferences.setShowVideosInPhotos(it) } }
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Outlined.Screenshot,
                                title = stringResource(R.string.settings_show_screenshots),
                                subtitle = stringResource(R.string.settings_show_screenshots_sub),
                                checked = settings.showScreenshotsInPhotos,
                                onCheckedChange = { scope.launch { preferences.setShowScreenshotsInPhotos(it) } }
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Outlined.Slideshow,
                                title = stringResource(R.string.settings_video_badges),
                                subtitle = stringResource(R.string.settings_video_badges_sub),
                                checked = settings.showVideoDuration,
                                onCheckedChange = { scope.launch { preferences.setShowVideoDuration(it) } }
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Outlined.Info,
                                title = stringResource(R.string.settings_show_filenames),
                                subtitle = stringResource(R.string.settings_show_filenames_sub),
                                checked = settings.showFileNames,
                                onCheckedChange = { scope.launch { preferences.setShowFileNames(it) } }
                            )
                            SettingsDivider()
                            Column(modifier = Modifier.padding(GallerySpacing.cardPadding)) {
                                OptionLabelRow(Icons.Outlined.Home, stringResource(R.string.settings_default_landing))
                                Spacer(Modifier.height(GallerySpacing.sm))
                                SegmentedOptionRow(
                                    options = listOf(
                                        "photos" to stringResource(R.string.nav_photos),
                                        "albums" to stringResource(R.string.nav_albums),
                                        "timeline" to stringResource(R.string.nav_timeline)
                                    ),
                                    selectedKey = settings.defaultLandingTab,
                                    onSelect = { scope.launch { preferences.setDefaultLandingTab(it) } }
                                )
                            }
                            SettingsDivider()
                            SettingsLinkRow(
                                icon = Icons.Outlined.VisibilityOff,
                                title = stringResource(R.string.settings_album_exclusions),
                                subtitle = stringResource(R.string.settings_album_exclusions_sub),
                                onClick = onOpenHiddenAlbums
                            )
                        }
                    }
                }

                // D. Photo Viewer
                item {
                    SettingsSectionHeader(stringResource(R.string.settings_section_viewer))
                    SettingsCard {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Column(modifier = Modifier.padding(GallerySpacing.cardPadding)) {
                                OptionLabelRow(Icons.Outlined.Palette, "Viewer background")
                                Spacer(Modifier.height(GallerySpacing.sm))
                                SegmentedOptionRow(
                                    options = listOf("black" to "Black", "charcoal" to "Charcoal", "white" to "Light"),
                                    selectedKey = settings.viewerBgStyle,
                                    onSelect = { scope.launch { preferences.setViewerBgStyle(it) } }
                                )
                                Spacer(Modifier.height(GallerySpacing.lg))
                                OptionLabelRow(Icons.Outlined.Fullscreen, "Image fit mode")
                                Spacer(Modifier.height(GallerySpacing.sm))
                                SegmentedOptionRow(
                                    options = listOf("fit" to "Fit", "fill" to "Fill", "original" to "1:1"),
                                    selectedKey = settings.viewerFitMode,
                                    onSelect = { scope.launch { preferences.setViewerFitMode(it) } }
                                )
                            }
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Outlined.Pinch,
                                title = stringResource(R.string.settings_viewer_pinch),
                                subtitle = stringResource(R.string.settings_viewer_pinch_sub),
                                checked = settings.viewerPinchToZoomEnabled,
                                onCheckedChange = { scope.launch { preferences.setViewerPinchToZoomEnabled(it) } }
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Outlined.TouchApp,
                                title = stringResource(R.string.settings_viewer_double_tap),
                                subtitle = stringResource(R.string.settings_viewer_double_tap_sub),
                                checked = settings.viewerDoubleTapZoomEnabled,
                                onCheckedChange = { scope.launch { preferences.setViewerDoubleTapZoomEnabled(it) } }
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Outlined.TouchApp,
                                title = "Tap to toggle controls",
                                subtitle = "Show or hide viewer buttons when tapping a photo",
                                checked = settings.viewerTapControlsToggle,
                                onCheckedChange = { scope.launch { preferences.setViewerTapControlsToggle(it) } }
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Outlined.Swipe,
                                title = "Swipe between items",
                                subtitle = "Horizontal pager gestures in full-screen view",
                                checked = settings.viewerSwipeNavigation,
                                onCheckedChange = { scope.launch { preferences.setViewerSwipeNavigation(it) } }
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Outlined.Fullscreen,
                                title = stringResource(R.string.settings_viewer_immersive),
                                subtitle = stringResource(R.string.settings_viewer_immersive_sub),
                                checked = settings.viewerImmersiveMode,
                                onCheckedChange = { scope.launch { preferences.setViewerImmersiveMode(it) } }
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Outlined.Info,
                                title = stringResource(R.string.settings_viewer_info_overlay),
                                subtitle = stringResource(R.string.settings_viewer_info_overlay_sub),
                                checked = settings.viewerShowInfoOverlay,
                                onCheckedChange = { scope.launch { preferences.setViewerShowInfoOverlay(it) } }
                            )
                            SettingsDivider()
                            Column(modifier = Modifier.padding(GallerySpacing.cardPadding)) {
                                OptionLabelRow(Icons.Outlined.ScreenRotation, stringResource(R.string.settings_viewer_rotation))
                                Spacer(Modifier.height(GallerySpacing.sm))
                                SegmentedOptionRow(
                                    options = listOf(
                                        "system" to stringResource(R.string.label_auto),
                                        "portrait" to stringResource(R.string.label_portrait),
                                        "landscape" to stringResource(R.string.label_landscape)
                                    ),
                                    selectedKey = settings.viewerRotationMode,
                                    onSelect = { scope.launch { preferences.setViewerRotationMode(it) } }
                                )
                                Spacer(Modifier.height(GallerySpacing.lg))
                                OptionLabelRow(Icons.Outlined.Slideshow, "Slideshow interval: ${settings.slideshowIntervalSeconds}s")
                                Slider(
                                    value = settings.slideshowIntervalSeconds.toFloat(),
                                    onValueChange = { scope.launch { preferences.setSlideshowIntervalSeconds(it.toInt()) } },
                                    valueRange = 1f..15f
                                )
                            }
                        }
                    }
                }

                // E. Privacy & Security
                item {
                    SettingsSectionHeader(stringResource(R.string.settings_section_privacy))
                    SettingsCard {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            SettingsLinkRow(
                                icon = Icons.Outlined.Lock,
                                title = stringResource(R.string.settings_private_vault),
                                subtitle = stringResource(R.string.settings_private_vault_sub),
                                onClick = onOpenPrivateVault
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Outlined.Security,
                                title = "App lock",
                                subtitle = if (isVaultPinSet) "Require your Private Vault PIN or biometric to open Gallery" else "Set a PIN in Private Vault first",
                                checked = settings.appLockEnabled && isVaultPinSet,
                                onCheckedChange = { enabled ->
                                    if (enabled && !isVaultPinSet) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Set a PIN inside Private Vault first")
                                        }
                                    } else {
                                        scope.launch { preferences.setAppLockEnabled(enabled) }
                                    }
                                }
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Outlined.Fingerprint,
                                title = stringResource(R.string.settings_biometric_unlock),
                                subtitle = stringResource(R.string.settings_biometric_unlock_sub),
                                checked = settings.vaultBiometricEnabled,
                                onCheckedChange = { scope.launch { preferences.setVaultBiometricEnabled(it) } }
                            )
                            SettingsDivider()
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                OptionLabelRow(Icons.Outlined.Timer, stringResource(R.string.settings_vault_autolock_fmt, settings.vaultAutoLockSeconds))
                                Slider(
                                    value = settings.vaultAutoLockSeconds.toFloat().coerceIn(5f, 120f),
                                    onValueChange = { scope.launch { preferences.setVaultAutoLockSeconds(it.toInt()) } },
                                    valueRange = 5f..120f
                                )
                            }
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Outlined.Shield,
                                title = "Strip EXIF on export",
                                subtitle = "Remove camera & location metadata when saving edited copies",
                                checked = settings.stripExifOnExport,
                                onCheckedChange = { scope.launch { preferences.setStripExifOnExport(it) } }
                            )
                            SettingsDivider()
                            SettingsLinkRow(
                                icon = Icons.Outlined.VisibilityOff,
                                title = stringResource(R.string.settings_hidden_albums),
                                subtitle = stringResource(R.string.settings_hidden_albums_sub),
                                onClick = onOpenHiddenAlbums
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(GalleryRadii.md),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        Icons.Outlined.Shield,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        stringResource(R.string.settings_hidden_warning),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // F. Storage & Performance
                item {
                    SettingsSectionHeader(stringResource(R.string.settings_section_storage))
                    SettingsCard {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            SettingsLinkRow(
                                icon = Icons.Outlined.DataUsage,
                                title = stringResource(R.string.settings_storage_analyser),
                                subtitle = stringResource(R.string.settings_storage_analyser_sub),
                                onClick = onOpenStorageAnalyzer
                            )
                            SettingsDivider()
                            SettingsLinkRow(
                                icon = Icons.Outlined.Cached,
                                title = stringResource(R.string.settings_clear_thumb),
                                subtitle = stringResource(
                                    R.string.settings_clear_thumb_sub_fmt,
                                    FormatUtils.formatBytes(storageInfo?.thumbnailCacheBytes ?: 0L)
                                ),
                                onClick = { confirmClearThumb = true }
                            )
                            SettingsDivider()
                            SettingsLinkRow(
                                icon = Icons.Outlined.CleaningServices,
                                title = stringResource(R.string.settings_clear_temp),
                                subtitle = stringResource(
                                    R.string.settings_clear_temp_sub_fmt,
                                    FormatUtils.formatBytes(storageInfo?.tempCacheBytes ?: 0L),
                                    FormatUtils.formatBytes(storageInfo?.appPrivateDataBytes ?: 0L)
                                ),
                                onClick = { confirmClearTemp = true }
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Outlined.HighQuality,
                                title = stringResource(R.string.settings_hq_thumbs),
                                subtitle = stringResource(R.string.settings_hq_thumbs_sub),
                                checked = settings.highQualityThumbnails,
                                onCheckedChange = { scope.launch { preferences.setHighQualityThumbnails(it) } }
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Outlined.Pinch,
                                title = stringResource(R.string.settings_pinch_grid),
                                subtitle = stringResource(R.string.settings_pinch_grid_sub),
                                checked = settings.pinchToZoomEnabled,
                                onCheckedChange = { scope.launch { preferences.setPinchToZoomEnabled(it) } }
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Outlined.FileCopy,
                                title = "Background duplicate indexing",
                                subtitle = "Hash photos locally for faster duplicate checks",
                                checked = settings.autoIndexDuplicates,
                                onCheckedChange = { scope.launch { preferences.setAutoIndexDuplicates(it) } }
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Outlined.Animation,
                                title = stringResource(R.string.settings_animations),
                                subtitle = stringResource(R.string.settings_animations_sub),
                                checked = settings.animationsEnabled,
                                onCheckedChange = { scope.launch { preferences.setAnimationsEnabled(it) } }
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Outlined.Vibration,
                                title = stringResource(R.string.settings_haptics),
                                subtitle = stringResource(R.string.settings_haptics_sub),
                                checked = settings.hapticsEnabled,
                                onCheckedChange = { scope.launch { preferences.setHapticsEnabled(it) } }
                            )
                            SettingsDivider()
                            SettingsLinkRow(
                                icon = Icons.Outlined.Backup,
                                title = stringResource(R.string.settings_export_backup),
                                subtitle = stringResource(R.string.settings_export_backup_sub),
                                onClick = { exportLauncher.launch("gallery_settings_backup.json") }
                            )
                            SettingsDivider()
                            SettingsLinkRow(
                                icon = Icons.Outlined.Restore,
                                title = stringResource(R.string.settings_restore_backup),
                                subtitle = stringResource(R.string.settings_restore_backup_sub),
                                onClick = { importLauncher.launch(arrayOf("application/json")) }
                            )
                            SettingsDivider()
                            SettingsLinkRow(
                                icon = Icons.Outlined.Info,
                                title = stringResource(R.string.settings_discover_utils),
                                subtitle = stringResource(R.string.settings_discover_utils_sub),
                                onClick = onOpenDiscover
                            )
                        }
                    }
                }

                // G. Updates (100% offline — opens GitHub Releases in external browser)
                item {
                    SettingsSectionHeader("Updates")
                    SettingsCard {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            SettingsLinkRow(
                                icon = Icons.Outlined.History,
                                title = "Current version",
                                subtitle = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) — View changelog",
                                onClick = { showChangelogDialog = true }
                            )
                            SettingsDivider()
                            SettingsLinkRow(
                                icon = Icons.Outlined.SystemUpdate,
                                title = "Check for updates",
                                subtitle = "Opens GitHub Releases in your browser (app stays offline)",
                                trailingIcon = Icons.AutoMirrored.Outlined.OpenInNew,
                                onClick = { openExternalUrl(GITHUB_RELEASES_URL) }
                            )
                            SettingsDivider()
                            SettingsLinkRow(
                                icon = Icons.Outlined.Description,
                                title = "Licence",
                                subtitle = "Apache License 2.0 • Original code by ARISU",
                                onClick = onOpenAbout
                            )
                        }
                    }
                }

                // H. About
                item {
                    SettingsSectionHeader(stringResource(R.string.settings_section_about))
                    SettingsCard {
                        SettingsLinkRow(
                            icon = Icons.Outlined.Info,
                            title = stringResource(R.string.settings_about_gallery),
                            subtitle = "ARISU • dhammaedition • ${BuildConfig.APPLICATION_ID}",
                            onClick = onOpenAbout
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 96.dp)
        )
    }
}

@Composable
private fun OptionLabelRow(icon: ImageVector, label: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(GallerySpacing.sm))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SegmentedOptionRow(
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(GallerySpacing.sm)
    ) {
        options.forEach { (key, label) ->
            val selected = key == selectedKey
            Surface(
                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                shape = RoundedCornerShape(GalleryRadii.md),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(GalleryRadii.md))
                    .clickable { onSelect(key) }
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp, horizontal = 6.dp)
                )
            }
        }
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
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                stringResource(R.string.hidden_albums_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = GallerySpacing.lg, vertical = GallerySpacing.xs)
                .glassPanel(RoundedCornerShape(GalleryRadii.lg))
        ) {
            Text(
                stringResource(R.string.settings_hidden_warning),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(14.dp)
            )
        }

        if (hiddenAlbums.isEmpty()) {
            GalleryEmptyState(
                icon = Icons.Outlined.VisibilityOff,
                title = stringResource(R.string.hidden_albums_empty_title),
                subtitle = stringResource(R.string.hidden_albums_empty_sub)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(GallerySpacing.lg),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(hiddenAlbums, key = { it.id }) { album ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassPanel(RoundedCornerShape(GalleryRadii.lg))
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
                                    .clip(RoundedCornerShape(GalleryRadii.md))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    album.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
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
                                Text(stringResource(R.string.action_unhide))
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
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassPanel(RoundedCornerShape(GalleryRadii.xl)),
            content = content
        )
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
        modifier = Modifier.padding(start = 52.dp, end = 16.dp)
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
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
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
    trailingIcon: ImageVector = Icons.Outlined.ChevronRight,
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
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            trailingIcon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}
