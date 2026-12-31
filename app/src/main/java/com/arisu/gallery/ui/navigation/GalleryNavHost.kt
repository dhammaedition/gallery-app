package com.arisu.gallery.ui.navigation

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.arisu.gallery.GalleryApplication
import com.arisu.gallery.R
import com.arisu.gallery.core.theme.GalleryRadii
import com.arisu.gallery.core.theme.GlassBackdropBox
import com.arisu.gallery.core.theme.LiquidGlass
import com.arisu.gallery.core.theme.LocalGlassConfig
import com.arisu.gallery.data.model.AppSettings
import com.arisu.gallery.data.model.DiscoverCategoryType
import com.arisu.gallery.data.model.MediaItem
import com.arisu.gallery.ui.albums.AlbumDetailScreen
import com.arisu.gallery.ui.albums.AlbumsScreen
import com.arisu.gallery.ui.albums.AlbumsViewModel
import com.arisu.gallery.ui.discover.CalendarTimelineScreen
import com.arisu.gallery.ui.discover.DiscoverCollectionScreen
import com.arisu.gallery.ui.discover.DiscoverScreen
import com.arisu.gallery.ui.discover.DiscoverViewModel
import com.arisu.gallery.ui.discover.DuplicatesScreen
import com.arisu.gallery.ui.discover.SearchScreen
import com.arisu.gallery.ui.editor.PhotoEditorScreen
import com.arisu.gallery.ui.photos.PhotosScreen
import com.arisu.gallery.ui.photos.PhotosViewModel
import com.arisu.gallery.ui.settings.AboutScreen
import com.arisu.gallery.ui.settings.HiddenAlbumsScreen
import com.arisu.gallery.ui.settings.LicensesScreen
import com.arisu.gallery.ui.settings.SettingsScreen
import com.arisu.gallery.ui.timeline.TimelineScreen
import com.arisu.gallery.ui.trash.TrashScreen
import com.arisu.gallery.ui.utilities.CollageMakerScreen
import com.arisu.gallery.ui.utilities.ColorPickerScreen
import com.arisu.gallery.ui.utilities.ImageToolsScreen
import com.arisu.gallery.ui.utilities.StorageAnalyzerScreen
import com.arisu.gallery.ui.vault.PrivateVaultScreen
import com.arisu.gallery.ui.viewer.PhotoViewerScreen
import com.arisu.gallery.ui.viewer.VideoPlayerScreen
import com.arisu.gallery.ui.viewer.ViewerSession

object Routes {
    // 4 primary bottom-navigation tabs
    const val PHOTOS = "photos"
    const val ALBUMS = "albums"
    const val TIMELINE = "timeline"
    const val SETTINGS = "settings"

    // Full-featured secondary destinations
    const val DISCOVER = "discover"
    const val PRIVATE = "private"
    const val ALBUM_DETAIL = "album/{albumId}"
    const val VIEWER = "viewer"
    const val VIDEO_PLAYER = "video_player/{mediaId}"
    const val EDITOR = "editor/{mediaId}"
    const val SEARCH = "search"
    const val DISCOVER_CATEGORY = "discover_category/{categoryKey}"
    const val CALENDAR = "calendar"
    const val DUPLICATES = "duplicates"
    const val HIDDEN_ALBUMS = "hidden_albums"
    const val TRASH = "trash"
    const val ABOUT = "about"
    const val LICENSES = "licenses"
    const val STORAGE_ANALYZER = "storage_analyzer"
    const val IMAGE_TOOLS = "image_tools"
    const val COLLAGE_MAKER = "collage_maker"
    const val COLOR_PICKER = "color_picker"

    fun albumDetail(albumId: String) = "album/${Uri.encode(albumId)}"
    fun videoPlayer(mediaId: Long) = "video_player/$mediaId"
    fun editor(mediaId: Long) = "editor/$mediaId"
    fun discoverCategory(type: DiscoverCategoryType) = "discover_category/${type.key}"
}

private data class BottomNavItem(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector
)

private val bottomTabs = listOf(
    BottomNavItem(Routes.PHOTOS, R.string.nav_photos, Icons.Outlined.PhotoLibrary, Icons.Filled.PhotoLibrary),
    BottomNavItem(Routes.ALBUMS, R.string.nav_albums, Icons.Outlined.Collections, Icons.Filled.Collections),
    BottomNavItem(Routes.TIMELINE, R.string.nav_timeline, Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth),
    BottomNavItem(Routes.SETTINGS, R.string.nav_settings, Icons.Outlined.Settings, Icons.Filled.Settings)
)

@Composable
fun GalleryNavHost(
    app: GalleryApplication,
    initialLandingTab: String = Routes.PHOTOS,
    externalViewTrigger: Int = 0,
    onRequestPermissions: () -> Unit,
    onOpenAppSettings: () -> Unit = {},
    isPermissionPermanentlyDenied: Boolean = false
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val settings by app.preferences.settingsFlow.collectAsState(initial = AppSettings())
    val glassCfg = LocalGlassConfig.current

    val startDest = remember(initialLandingTab) {
        when (initialLandingTab) {
            Routes.ALBUMS -> Routes.ALBUMS
            Routes.TIMELINE -> Routes.TIMELINE
            else -> Routes.PHOTOS
        }
    }

    LaunchedEffect(externalViewTrigger) {
        if (externalViewTrigger > 0) {
            navController.navigate(Routes.VIEWER) {
                launchSingleTop = true
            }
        }
    }

    val photosViewModel: PhotosViewModel = viewModel(
        factory = PhotosViewModel.Factory(app.galleryRepository, app.preferences)
    )
    val albumsViewModel: AlbumsViewModel = viewModel(
        factory = AlbumsViewModel.Factory(app.galleryRepository, app.preferences)
    )
    val discoverViewModel: DiscoverViewModel = viewModel(
        factory = DiscoverViewModel.Factory(app.galleryRepository)
    )

    val showBottomBar = currentRoute in setOf(
        Routes.PHOTOS, Routes.ALBUMS, Routes.TIMELINE, Routes.SETTINGS
    )

    fun openMedia(item: MediaItem, list: List<MediaItem>) {
        ViewerSession.open(item, list)
        navController.navigate(Routes.VIEWER)
    }

    GlassBackdropBox(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = startDest,
            enterTransition = { fadeIn(tween(220)) },
            exitTransition = { fadeOut(tween(180)) },
            modifier = Modifier.fillMaxSize()
        ) {
            composable(Routes.PHOTOS) {
                PhotosScreen(
                    viewModel = photosViewModel,
                    onRequestPermissions = onRequestPermissions,
                    onOpenAppSettings = onOpenAppSettings,
                    isPermissionPermanentlyDenied = isPermissionPermanentlyDenied,
                    onOpenMedia = ::openMedia,
                    onOpenSearch = { navController.navigate(Routes.SEARCH) },
                    onOpenDiscover = { navController.navigate(Routes.DISCOVER) },
                    onOpenPrivateVault = { navController.navigate(Routes.PRIVATE) },
                    onOpenFavourites = {
                        navController.navigate(Routes.discoverCategory(DiscoverCategoryType.FAVOURITES))
                    },
                    onOpenTrash = { navController.navigate(Routes.TRASH) },
                    onOpenHiddenAlbums = { navController.navigate(Routes.HIDDEN_ALBUMS) }
                )
            }

            composable(Routes.ALBUMS) {
                AlbumsScreen(
                    viewModel = albumsViewModel,
                    onRequestPermissions = onRequestPermissions,
                    onOpenAlbum = { id -> navController.navigate(Routes.albumDetail(id)) },
                    onOpenTrash = { navController.navigate(Routes.TRASH) },
                    onOpenHiddenAlbums = { navController.navigate(Routes.HIDDEN_ALBUMS) }
                )
            }

            composable(Routes.TIMELINE) {
                TimelineScreen(
                    repository = app.galleryRepository,
                    settings = settings,
                    onRequestPermissions = onRequestPermissions,
                    onOpenMedia = ::openMedia,
                    onOpenSearch = { navController.navigate(Routes.SEARCH) }
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    preferences = app.preferences,
                    showBackButton = false,
                    isVaultPinSet = app.pinManager.isPinSet(),
                    onOpenHiddenAlbums = { navController.navigate(Routes.HIDDEN_ALBUMS) },
                    onOpenPrivateVault = { navController.navigate(Routes.PRIVATE) },
                    onOpenStorageAnalyzer = { navController.navigate(Routes.STORAGE_ANALYZER) },
                    onOpenDiscover = { navController.navigate(Routes.DISCOVER) },
                    onOpenAbout = { navController.navigate(Routes.ABOUT) }
                )
            }

            composable(
                route = Routes.ALBUM_DETAIL,
                arguments = listOf(navArgument("albumId") { type = NavType.StringType })
            ) { entry ->
                val albumId = Uri.decode(entry.arguments?.getString("albumId").orEmpty())
                AlbumDetailScreen(
                    albumId = albumId,
                    viewModel = albumsViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenMedia = ::openMedia
                )
            }

            composable(Routes.DISCOVER) {
                DiscoverScreen(
                    viewModel = discoverViewModel,
                    onRequestPermissions = onRequestPermissions,
                    onOpenSearch = { navController.navigate(Routes.SEARCH) },
                    onOpenCategory = { type -> navController.navigate(Routes.discoverCategory(type)) },
                    onOpenCalendar = { navController.navigate(Routes.CALENDAR) },
                    onOpenDuplicates = { navController.navigate(Routes.DUPLICATES) },
                    onOpenStorageAnalyzer = { navController.navigate(Routes.STORAGE_ANALYZER) },
                    onOpenImageTools = { navController.navigate(Routes.IMAGE_TOOLS) },
                    onOpenCollageMaker = { navController.navigate(Routes.COLLAGE_MAKER) },
                    onOpenColorPicker = { navController.navigate(Routes.COLOR_PICKER) },
                    onOpenTrash = { navController.navigate(Routes.TRASH) }
                )
            }

            composable(Routes.PRIVATE) {
                PrivateVaultScreen(
                    pinManager = app.pinManager,
                    vaultRepository = app.vaultRepository,
                    galleryRepository = app.galleryRepository,
                    settings = settings
                )
            }

            composable(Routes.VIEWER) {
                PhotoViewerScreen(
                    repository = app.galleryRepository,
                    vaultRepository = app.vaultRepository,
                    settings = settings,
                    onBack = { navController.popBackStack() },
                    onOpenVideo = { media -> navController.navigate(Routes.videoPlayer(media.id)) },
                    onOpenEditor = { media -> navController.navigate(Routes.editor(media.id)) }
                )
            }

            composable(
                route = Routes.VIDEO_PLAYER,
                arguments = listOf(navArgument("mediaId") { type = NavType.LongType })
            ) { entry ->
                val mediaId = entry.arguments?.getLong("mediaId") ?: -1L
                val sessionItems by ViewerSession.items.collectAsState()
                val media = sessionItems.firstOrNull { it.id == mediaId }
                if (media != null) {
                    VideoPlayerScreen(
                        mediaItem = media,
                        repository = app.galleryRepository,
                        onBack = { navController.popBackStack() }
                    )
                } else {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                }
            }

            composable(
                route = Routes.EDITOR,
                arguments = listOf(navArgument("mediaId") { type = NavType.LongType })
            ) { entry ->
                val mediaId = entry.arguments?.getLong("mediaId") ?: -1L
                val sessionItems by ViewerSession.items.collectAsState()
                val media = sessionItems.firstOrNull { it.id == mediaId }
                if (media != null) {
                    PhotoEditorScreen(
                        mediaItem = media,
                        repository = app.galleryRepository,
                        onBack = { navController.popBackStack() }
                    )
                } else {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                }
            }

            composable(Routes.SEARCH) {
                SearchScreen(
                    viewModel = discoverViewModel,
                    preferences = app.preferences,
                    onBack = { navController.popBackStack() },
                    onOpenMedia = ::openMedia
                )
            }

            composable(
                route = Routes.DISCOVER_CATEGORY,
                arguments = listOf(navArgument("categoryKey") { type = NavType.StringType })
            ) { entry ->
                val key = entry.arguments?.getString("categoryKey").orEmpty()
                val type = DiscoverCategoryType.entries.firstOrNull { it.key == key }
                    ?: DiscoverCategoryType.SCREENSHOTS
                DiscoverCollectionScreen(
                    categoryType = type,
                    viewModel = discoverViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenMedia = ::openMedia
                )
            }

            composable(Routes.CALENDAR) {
                CalendarTimelineScreen(
                    viewModel = discoverViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenMedia = ::openMedia
                )
            }

            composable(Routes.DUPLICATES) {
                DuplicatesScreen(
                    viewModel = discoverViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenMedia = ::openMedia
                )
            }

            composable(Routes.HIDDEN_ALBUMS) {
                HiddenAlbumsScreen(
                    repository = app.galleryRepository,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.TRASH) {
                TrashScreen(
                    repository = app.galleryRepository,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.ABOUT) {
                AboutScreen(
                    onBack = { navController.popBackStack() },
                    onOpenLicenses = { navController.navigate(Routes.LICENSES) }
                )
            }

            composable(Routes.LICENSES) {
                LicensesScreen(onBack = { navController.popBackStack() })
            }

            composable(Routes.STORAGE_ANALYZER) {
                StorageAnalyzerScreen(
                    repository = app.galleryRepository,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.IMAGE_TOOLS) {
                ImageToolsScreen(
                    repository = app.galleryRepository,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.COLLAGE_MAKER) {
                CollageMakerScreen(
                    repository = app.galleryRepository,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.COLOR_PICKER) {
                ColorPickerScreen(
                    repository = app.galleryRepository,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        // Liquid Glass Navigation Bar (Photos, Albums, Timeline, Settings)
        AnimatedVisibility(
            visible = showBottomBar,
            enter = fadeIn(tween(200)) + slideInVertically(tween(240)) { it / 2 },
            exit = fadeOut(tween(150)) + slideOutVertically(tween(200)) { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            when (glassCfg.navStyle) {
                "docked" -> {
                    Surface(
                        color = LiquidGlass.surfaceColor(elevated = false),
                        tonalElevation = 0.dp,
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                    ) {
                        Box {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                thickness = 0.7.dp,
                                modifier = Modifier.align(Alignment.TopCenter)
                            )
                            NavigationBar(
                                containerColor = Color.Transparent,
                                tonalElevation = 0.dp
                            ) {
                                bottomTabs.forEach { tab ->
                                    val selected = navBackStackEntry?.destination?.hierarchy
                                        ?.any { it.route == tab.route } == true
                                    val label = stringResource(tab.labelRes)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(tab.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.icon,
                                                contentDescription = label
                                            )
                                        },
                                        label = {
                                            Text(text = label, style = MaterialTheme.typography.labelSmall)
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
                "minimal" -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.94f))
                            .navigationBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            bottomTabs.forEach { tab ->
                                val selected = navBackStackEntry?.destination?.hierarchy
                                    ?.any { it.route == tab.route } == true
                                val label = stringResource(tab.labelRes)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            navController.navigate(tab.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.icon,
                                        contentDescription = label,
                                        tint = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    // Default: iOS-inspired Android Liquid Glass floating capsule
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val pillShape = RoundedCornerShape(30.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(
                                    elevation = if (glassCfg.isDark) 14.dp else 10.dp,
                                    shape = pillShape,
                                    ambientColor = glassCfg.accentColor.copy(alpha = 0.22f),
                                    spotColor = Color.Black.copy(alpha = 0.45f)
                                )
                                .clip(pillShape)
                                .background(LiquidGlass.surfaceColor(elevated = true), pillShape)
                                .border(LiquidGlass.borderStroke(0.95.dp), pillShape)
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            bottomTabs.forEach { tab ->
                                val selected = navBackStackEntry?.destination?.hierarchy
                                    ?.any { it.route == tab.route } == true
                                val label = stringResource(tab.labelRes)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .then(
                                            if (selected) {
                                                Modifier
                                                    .background(
                                                        MaterialTheme.colorScheme.primary.copy(
                                                            alpha = if (glassCfg.isDark) 0.20f else 0.14f
                                                        ),
                                                        CircleShape
                                                    )
                                                    .border(
                                                        0.7.dp,
                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                                        CircleShape
                                                    )
                                            } else Modifier
                                        )
                                        .clickable {
                                            navController.navigate(tab.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.icon,
                                            contentDescription = label,
                                            tint = if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(21.dp)
                                        )
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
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
}
