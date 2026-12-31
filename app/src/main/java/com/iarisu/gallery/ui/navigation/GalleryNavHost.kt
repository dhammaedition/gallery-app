package com.iarisu.gallery.ui.navigation

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.iarisu.gallery.GalleryApplication
import com.iarisu.gallery.data.model.AppSettings
import com.iarisu.gallery.data.model.DiscoverCategoryType
import com.iarisu.gallery.data.model.MediaItem
import com.iarisu.gallery.ui.albums.AlbumDetailScreen
import com.iarisu.gallery.ui.albums.AlbumsScreen
import com.iarisu.gallery.ui.albums.AlbumsViewModel
import com.iarisu.gallery.ui.discover.CalendarTimelineScreen
import com.iarisu.gallery.ui.discover.DiscoverCollectionScreen
import com.iarisu.gallery.ui.discover.DiscoverScreen
import com.iarisu.gallery.ui.discover.DiscoverViewModel
import com.iarisu.gallery.ui.discover.DuplicatesScreen
import com.iarisu.gallery.ui.discover.SearchScreen
import com.iarisu.gallery.ui.editor.PhotoEditorScreen
import com.iarisu.gallery.ui.photos.PhotosScreen
import com.iarisu.gallery.ui.photos.PhotosViewModel
import com.iarisu.gallery.ui.settings.AboutScreen
import com.iarisu.gallery.ui.settings.HiddenAlbumsScreen
import com.iarisu.gallery.ui.settings.LicensesScreen
import com.iarisu.gallery.ui.settings.SettingsScreen
import com.iarisu.gallery.ui.trash.TrashScreen
import com.iarisu.gallery.ui.utilities.CollageMakerScreen
import com.iarisu.gallery.ui.utilities.ColorPickerScreen
import com.iarisu.gallery.ui.utilities.ImageToolsScreen
import com.iarisu.gallery.ui.utilities.StorageAnalyzerScreen
import com.iarisu.gallery.ui.vault.PrivateVaultScreen
import com.iarisu.gallery.ui.viewer.PhotoViewerScreen
import com.iarisu.gallery.ui.viewer.VideoPlayerScreen
import com.iarisu.gallery.ui.viewer.ViewerSession

object Routes {
    const val PHOTOS = "photos"
    const val ALBUMS = "albums"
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
    const val SETTINGS = "settings"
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
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
)

private val bottomTabs = listOf(
    BottomNavItem(Routes.PHOTOS, "Photos", Icons.Outlined.PhotoLibrary, Icons.Filled.PhotoLibrary),
    BottomNavItem(Routes.ALBUMS, "Albums", Icons.Outlined.Collections, Icons.Filled.Collections),
    BottomNavItem(Routes.DISCOVER, "Discover", Icons.Outlined.AutoAwesome, Icons.Filled.AutoAwesome),
    BottomNavItem(Routes.PRIVATE, "Private", Icons.Outlined.Lock, Icons.Filled.Lock)
)

@Composable
fun GalleryNavHost(
    app: GalleryApplication,
    externalViewTrigger: Int = 0,
    onRequestPermissions: () -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val settings by app.preferences.settingsFlow.collectAsState(initial = AppSettings())

    androidx.compose.runtime.LaunchedEffect(externalViewTrigger) {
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
        Routes.PHOTOS, Routes.ALBUMS, Routes.DISCOVER, Routes.PRIVATE
    )

    fun openMedia(item: MediaItem, list: List<MediaItem>) {
        ViewerSession.open(item, list)
        navController.navigate(Routes.VIEWER)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Routes.PHOTOS,
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() },
            modifier = Modifier.fillMaxSize()
        ) {
            composable(Routes.PHOTOS) {
                PhotosScreen(
                    viewModel = photosViewModel,
                    onRequestPermissions = onRequestPermissions,
                    onOpenMedia = ::openMedia,
                    onOpenSearch = { navController.navigate(Routes.SEARCH) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) }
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
                    slideshowIntervalSeconds = settings.slideshowIntervalSeconds,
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
                    androidx.compose.runtime.LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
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
                    androidx.compose.runtime.LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                }
            }

            composable(Routes.SEARCH) {
                SearchScreen(
                    viewModel = discoverViewModel,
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

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    preferences = app.preferences,
                    onBack = { navController.popBackStack() },
                    onOpenHiddenAlbums = { navController.navigate(Routes.HIDDEN_ALBUMS) },
                    onOpenStorageAnalyzer = { navController.navigate(Routes.STORAGE_ANALYZER) },
                    onOpenAbout = { navController.navigate(Routes.ABOUT) }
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

        // Sleek AMOLED Bottom Navigation Bar
        AnimatedVisibility(
            visible = showBottomBar,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                tonalElevation = 0.dp,
                shadowElevation = 12.dp,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            ) {
                NavigationBar(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    tonalElevation = 0.dp
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = navBackStackEntry?.destination?.hierarchy
                            ?.any { it.route == tab.route } == true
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
                                    contentDescription = tab.label
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    }
}
