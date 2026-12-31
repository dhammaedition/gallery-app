package com.arisu.gallery.data.model

import android.net.Uri
import androidx.compose.runtime.Immutable

enum class MediaFilter(val label: String) {
    ALL("All"),
    PHOTOS("Photos"),
    VIDEOS("Videos"),
    RECENT("Recent"),
    MODIFIED("Modified"),
    FAVOURITES("Favourites")
}

enum class MediaSortOrder(val key: String, val label: String) {
    DATE_DESC("date_desc", "Newest first"),
    DATE_ASC("date_asc", "Oldest first"),
    MODIFIED_DESC("modified_desc", "Recently modified"),
    NAME_ASC("name_asc", "Name (A–Z)"),
    NAME_DESC("name_desc", "Name (Z–A)"),
    SIZE_DESC("size_desc", "Largest first"),
    SIZE_ASC("size_asc", "Smallest first");

    companion object {
        fun fromKey(key: String): MediaSortOrder =
            entries.firstOrNull { it.key == key } ?: DATE_DESC
    }
}

enum class AlbumSortOrder(val key: String, val label: String) {
    NAME_ASC("name_asc", "Name (A–Z)"),
    COUNT_DESC("count_desc", "Most items"),
    DATE_DESC("date_desc", "Recently updated"),
    FAVOURITES_FIRST("favourites_first", "Favourites first");

    companion object {
        fun fromKey(key: String): AlbumSortOrder =
            entries.firstOrNull { it.key == key } ?: DATE_DESC
    }
}

@Immutable
data class MediaItem(
    val id: Long,
    val uriString: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val dateAddedSeconds: Long,
    val dateModifiedSeconds: Long,
    val dateTakenMillis: Long,
    val width: Int,
    val height: Int,
    val durationMillis: Long = 0L,
    val bucketId: String,
    val bucketName: String,
    val relativePath: String,
    val isVideo: Boolean,
    val isFavourite: Boolean = false,
    val isTrashed: Boolean = false,
    val dateExpiresSeconds: Long = 0L
) {
    val uri: Uri
        get() = Uri.parse(uriString)

    /** Collision-free key for Compose LazyGrid/Pager even if image and video tables share an ID. */
    val stableKey: String
        get() = if (isVideo) "v_$id" else "i_$id"

    /** Effective timestamp in epoch milliseconds used for chronological grouping. */
    val effectiveDateMillis: Long
        get() = when {
            dateTakenMillis > 0L -> dateTakenMillis
            dateModifiedSeconds > 0L -> dateModifiedSeconds * 1000L
            else -> dateAddedSeconds * 1000L
        }

    val isCameraItem: Boolean
        get() = relativePath.contains("DCIM/Camera", ignoreCase = true) ||
            bucketName.equals("Camera", ignoreCase = true)

    val isDownloadItem: Boolean
        get() = relativePath.contains("Download", ignoreCase = true) ||
            bucketName.equals("Download", ignoreCase = true) ||
            bucketName.equals("Downloads", ignoreCase = true)

    val isScreenshot: Boolean
        get() = relativePath.contains("screenshot", ignoreCase = true) ||
            bucketName.contains("screenshot", ignoreCase = true) ||
            displayName.startsWith("Screenshot", ignoreCase = true)

    val isSelfieCandidate: Boolean
        get() = !isVideo && (
            displayName.contains("selfie", ignoreCase = true) ||
                relativePath.contains("selfie", ignoreCase = true) ||
                displayName.contains("_front", ignoreCase = true)
            )

    val isDocumentCandidate: Boolean
        get() = !isVideo && (
            relativePath.contains("document", ignoreCase = true) ||
                relativePath.contains("scan", ignoreCase = true) ||
                bucketName.contains("document", ignoreCase = true) ||
                bucketName.contains("scan", ignoreCase = true) ||
                displayName.contains("doc_", ignoreCase = true) ||
                displayName.contains("scan", ignoreCase = true) ||
                displayName.contains("receipt", ignoreCase = true) ||
                displayName.contains("invoice", ignoreCase = true)
            )

    val isLargeFile: Boolean
        get() = sizeBytes >= if (isVideo) 50L * 1024 * 1024 else 6L * 1024 * 1024
}

@Immutable
data class MediaDateGroup(
    val dateKey: String,
    val title: String,
    val items: List<MediaItem>
)

@Immutable
data class Album(
    val id: String,
    val name: String,
    val coverUri: Uri?,
    val itemCount: Int,
    val latestDateMillis: Long,
    val isCustom: Boolean = false,
    val isFavourite: Boolean = false,
    val isHidden: Boolean = false,
    val isPinned: Boolean = false,
    val relativePath: String = "",
    val totalSizeBytes: Long = 0L,
    val previewUris: List<Uri> = emptyList()
)

enum class DiscoverCategoryType(val key: String, val title: String, val subtitle: String) {
    CAMERA("camera", "Camera", "Captured on device"),
    SCREENSHOTS("screenshots", "Screenshots", "Screen captures"),
    DOWNLOADS("downloads", "Downloads", "Saved media files"),
    SELFIES("selfies", "Selfies", "Front-camera shots"),
    DOCUMENTS("documents", "Documents", "Scans & receipts"),
    VIDEOS("videos", "Videos", "Clips & recordings"),
    LARGE_FILES("large_files", "Large Files", "Free up storage"),
    RECENTLY_ADDED("recently_added", "Recently Added", "Last 30 days"),
    RECENTLY_VIEWED("recently_viewed", "Recently Viewed", "Viewing history"),
    FAVOURITES("favourites", "Favourites", "Starred items")
}

@Immutable
data class DiscoverCategorySummary(
    val type: DiscoverCategoryType,
    val count: Int,
    val coverUri: Uri?,
    val totalSizeBytes: Long
)

@Immutable
data class ExifMetadata(
    val fileName: String,
    val filePath: String,
    val fileSizeBytes: Long,
    val mimeType: String,
    val dimensions: String,
    val dateTaken: String,
    val cameraMake: String?,
    val cameraModel: String?,
    val focalLength: String?,
    val aperture: String?,
    val iso: String?,
    val exposureTime: String?,
    val flash: String?,
    val orientation: String?,
    val whiteBalance: String?,
    val colorSpace: String?,
    val latitude: Double?,
    val longitude: Double?,
    val durationFormatted: String? = null
)

@Immutable
data class DuplicateGroup(
    val groupId: Int,
    val items: List<MediaItem>,
    val totalReclaimableBytes: Long
)

@Immutable
data class StorageBreakdown(
    val totalMediaBytes: Long,
    val photoBytes: Long,
    val photoCount: Int,
    val videoBytes: Long,
    val videoCount: Int,
    val screenshotBytes: Long,
    val screenshotCount: Int,
    val largeFileBytes: Long,
    val largeFileCount: Int,
    val deviceTotalBytes: Long,
    val deviceFreeBytes: Long,
    val topAlbums: List<Album>
)

@Immutable
data class VaultEntry(
    val id: String,
    val originalName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val isVideo: Boolean,
    val durationMillis: Long,
    val width: Int,
    val height: Int,
    val encryptedFileName: String,
    val thumbnailFileName: String?,
    val dateAddedMillis: Long
)

@Immutable
data class AppSettings(
    // Appearance & Liquid Glass
    val themeMode: String = "amoled_dark",      // "amoled_dark" | "dark" | "light" | "system"
    val accentColor: String = "iris",           // "iris" | "ocean" | "emerald" | "amber" | "coral" | "silver" | "custom"
    val customAccentHex: String = "#8B7CFF",
    val backgroundStyle: String = "pure_black", // "pure_black" | "obsidian" | "midnight" | "plum" | "slate"
    val surfaceStyle: String = "glass",         // "glass" | "elevated" | "minimal"
    val gradientEnabled: Boolean = true,
    val glassIntensity: Float = 0.65f,          // 0.15f..1.0f
    val blurIntensityDp: Int = 18,              // 0..32 (API 31+)
    val thumbnailCornerRadiusDp: Int = 12,      // 0..24
    val navStyle: String = "floating_glass",    // "floating_glass" | "docked" | "minimal"
    val gridStyle: String = "rounded",          // "rounded" | "flush" | "framed"
    val albumStyle: String = "cards",           // "cards" | "grid" | "compact"
    val iconStyle: String = "outlined",         // "outlined" | "rounded"
    val gridSpacingMode: String = "compact",    // "compact" | "comfortable"
    val appLanguage: String = "system",         // "system" | "en" | "hi"
    val animationsEnabled: Boolean = true,
    // Typography
    val textScale: Float = 1.0f,                // 0.85f..1.30f
    val uiScale: Float = 1.0f,                  // 0.90f..1.15f
    val fontFamilyKey: String = "system",       // "system" | "sans" | "serif" | "mono"
    val fontWeightKey: String = "normal",       // "normal" | "medium" | "bold"
    // Gallery
    val gridColumns: Int = 3,
    val albumGridColumns: Int = 2,
    val dateGroupingEnabled: Boolean = true,
    val showVideoDuration: Boolean = true,
    val showFileNames: Boolean = false,
    val showVideosInPhotos: Boolean = true,
    val showScreenshotsInPhotos: Boolean = true,
    val defaultLandingTab: String = "photos",   // "photos" | "albums" | "timeline"
    val mediaSortOrder: String = MediaSortOrder.DATE_DESC.key,
    val albumSortOrder: String = AlbumSortOrder.DATE_DESC.key,
    val pinnedAlbumIds: Set<String> = emptySet(),
    // Storage & Performance
    val highQualityThumbnails: Boolean = false,
    val pinchToZoomEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val autoIndexDuplicates: Boolean = true,
    // Photo Viewer
    val viewerBgStyle: String = "black",        // "black" | "charcoal" | "white"
    val viewerPinchToZoomEnabled: Boolean = true,
    val viewerDoubleTapZoomEnabled: Boolean = true,
    val viewerImmersiveMode: Boolean = true,
    val viewerShowInfoOverlay: Boolean = false,
    val viewerTapControlsToggle: Boolean = true,
    val viewerSwipeNavigation: Boolean = true,
    val viewerFitMode: String = "fit",          // "fit" | "fill" | "original"
    val viewerRotationMode: String = "system",  // "system" | "portrait" | "landscape"
    val slideshowIntervalSeconds: Int = 3,
    // Privacy & Security
    val appLockEnabled: Boolean = false,
    val vaultAutoLockSeconds: Int = 30,
    val vaultBiometricEnabled: Boolean = true,
    val stripExifOnExport: Boolean = false,
    val localSmartCategoriesEnabled: Boolean = true,
    // Local search history
    val recentSearches: List<String> = emptyList()
)

enum class FilterPreset(val label: String) {
    NONE("Original"),
    VIVID("Vivid"),
    WARM("Warm"),
    COOL("Cool"),
    NOIR("Noir"),
    FADE("Fade"),
    DRAMATIC("Dramatic"),
    SEPIA("Sepia"),
    EMERALD("Mint")
}
