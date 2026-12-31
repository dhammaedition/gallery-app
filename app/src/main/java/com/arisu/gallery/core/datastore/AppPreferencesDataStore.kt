package com.arisu.gallery.core.datastore

import android.annotation.SuppressLint
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.arisu.gallery.core.common.AppLocaleHelper
import com.arisu.gallery.data.model.AlbumSortOrder
import com.arisu.gallery.data.model.AppSettings
import com.arisu.gallery.data.model.MediaSortOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val Context.galleryDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "gallery_preferences"
)

class AppPreferencesDataStore(private val context: Context) {

    private object Keys {
        // Appearance & Liquid Glass
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val CUSTOM_ACCENT_HEX = stringPreferencesKey("custom_accent_hex")
        val BACKGROUND_STYLE = stringPreferencesKey("background_style")
        val SURFACE_STYLE = stringPreferencesKey("surface_style")
        val GRADIENT_ENABLED = booleanPreferencesKey("gradient_enabled")
        val GLASS_INTENSITY = floatPreferencesKey("glass_intensity")
        val BLUR_INTENSITY_DP = intPreferencesKey("blur_intensity_dp")
        val THUMBNAIL_RADIUS_DP = intPreferencesKey("thumbnail_radius_dp")
        val NAV_STYLE = stringPreferencesKey("nav_style")
        val GRID_STYLE = stringPreferencesKey("grid_style")
        val ALBUM_STYLE = stringPreferencesKey("album_style")
        val ICON_STYLE = stringPreferencesKey("icon_style")
        val GRID_SPACING_MODE = stringPreferencesKey("grid_spacing_mode")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        // Typography
        val TEXT_SCALE = floatPreferencesKey("text_scale")
        val UI_SCALE = floatPreferencesKey("ui_scale")
        val FONT_FAMILY_KEY = stringPreferencesKey("font_family_key")
        val FONT_WEIGHT_KEY = stringPreferencesKey("font_weight_key")
        // Gallery
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val ALBUM_GRID_COLUMNS = intPreferencesKey("album_grid_columns")
        val DATE_GROUPING_ENABLED = booleanPreferencesKey("date_grouping_enabled")
        val SHOW_VIDEO_DURATION = booleanPreferencesKey("show_video_duration")
        val SHOW_FILE_NAMES = booleanPreferencesKey("show_file_names")
        val SHOW_VIDEOS_IN_PHOTOS = booleanPreferencesKey("show_videos_in_photos")
        val SHOW_SCREENSHOTS_IN_PHOTOS = booleanPreferencesKey("show_screenshots_in_photos")
        val DEFAULT_LANDING_TAB = stringPreferencesKey("default_landing_tab")
        val MEDIA_SORT_ORDER = stringPreferencesKey("media_sort_order")
        val ALBUM_SORT_ORDER = stringPreferencesKey("album_sort_order")
        val PINNED_ALBUM_IDS_JSON = stringPreferencesKey("pinned_album_ids_json")
        // Storage & Performance
        val HIGH_QUALITY_THUMBNAILS = booleanPreferencesKey("high_quality_thumbnails")
        val PINCH_TO_ZOOM = booleanPreferencesKey("pinch_to_zoom")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val AUTO_INDEX_DUPLICATES = booleanPreferencesKey("auto_index_duplicates")
        // Photo Viewer
        val VIEWER_BG_STYLE = stringPreferencesKey("viewer_bg_style")
        val VIEWER_PINCH_TO_ZOOM = booleanPreferencesKey("viewer_pinch_to_zoom")
        val VIEWER_DOUBLE_TAP_ZOOM = booleanPreferencesKey("viewer_double_tap_zoom")
        val VIEWER_IMMERSIVE_MODE = booleanPreferencesKey("viewer_immersive_mode")
        val VIEWER_SHOW_INFO_OVERLAY = booleanPreferencesKey("viewer_show_info_overlay")
        val VIEWER_TAP_CONTROLS = booleanPreferencesKey("viewer_tap_controls")
        val VIEWER_SWIPE_NAV = booleanPreferencesKey("viewer_swipe_nav")
        val VIEWER_FIT_MODE = stringPreferencesKey("viewer_fit_mode")
        val VIEWER_ROTATION_MODE = stringPreferencesKey("viewer_rotation_mode")
        val SLIDESHOW_INTERVAL_SECONDS = intPreferencesKey("slideshow_interval_seconds")
        // Privacy & Security
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val VAULT_AUTO_LOCK_SECONDS = intPreferencesKey("vault_auto_lock_seconds")
        val VAULT_BIOMETRIC_ENABLED = booleanPreferencesKey("vault_biometric_enabled")
        val STRIP_EXIF_ON_EXPORT = booleanPreferencesKey("strip_exif_on_export")
        val LOCAL_SMART_CATEGORIES = booleanPreferencesKey("local_smart_categories")
        // Local search history
        val RECENT_SEARCHES_JSON = stringPreferencesKey("recent_searches_json")
    }

    private val bootPrefs = context.getSharedPreferences(AppLocaleHelper.BOOT_PREFS_NAME, Context.MODE_PRIVATE)

    val settingsFlow: Flow<AppSettings> = context.galleryDataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[Keys.THEME_MODE] ?: "amoled_dark",
            accentColor = prefs[Keys.ACCENT_COLOR] ?: "iris",
            customAccentHex = prefs[Keys.CUSTOM_ACCENT_HEX] ?: "#8B7CFF",
            backgroundStyle = prefs[Keys.BACKGROUND_STYLE] ?: "pure_black",
            surfaceStyle = prefs[Keys.SURFACE_STYLE] ?: "glass",
            gradientEnabled = prefs[Keys.GRADIENT_ENABLED] ?: true,
            glassIntensity = (prefs[Keys.GLASS_INTENSITY] ?: 0.65f).coerceIn(0.15f, 1.0f),
            blurIntensityDp = (prefs[Keys.BLUR_INTENSITY_DP] ?: 18).coerceIn(0, 32),
            thumbnailCornerRadiusDp = (prefs[Keys.THUMBNAIL_RADIUS_DP] ?: 12).coerceIn(0, 24),
            navStyle = prefs[Keys.NAV_STYLE] ?: "floating_glass",
            gridStyle = prefs[Keys.GRID_STYLE] ?: "rounded",
            albumStyle = prefs[Keys.ALBUM_STYLE] ?: "cards",
            iconStyle = prefs[Keys.ICON_STYLE] ?: "outlined",
            gridSpacingMode = prefs[Keys.GRID_SPACING_MODE] ?: "compact",
            appLanguage = AppLocaleHelper.normalizeLanguage(prefs[Keys.APP_LANGUAGE]),
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
            textScale = (prefs[Keys.TEXT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.30f),
            uiScale = (prefs[Keys.UI_SCALE] ?: 1.0f).coerceIn(0.90f, 1.15f),
            fontFamilyKey = prefs[Keys.FONT_FAMILY_KEY] ?: "system",
            fontWeightKey = prefs[Keys.FONT_WEIGHT_KEY] ?: "normal",
            gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 3).coerceIn(2, 5),
            albumGridColumns = (prefs[Keys.ALBUM_GRID_COLUMNS] ?: 2).coerceIn(2, 3),
            dateGroupingEnabled = prefs[Keys.DATE_GROUPING_ENABLED] ?: true,
            showVideoDuration = prefs[Keys.SHOW_VIDEO_DURATION] ?: true,
            showFileNames = prefs[Keys.SHOW_FILE_NAMES] ?: false,
            showVideosInPhotos = prefs[Keys.SHOW_VIDEOS_IN_PHOTOS] ?: true,
            showScreenshotsInPhotos = prefs[Keys.SHOW_SCREENSHOTS_IN_PHOTOS] ?: true,
            defaultLandingTab = AppLocaleHelper.normalizeLandingTab(prefs[Keys.DEFAULT_LANDING_TAB]),
            mediaSortOrder = prefs[Keys.MEDIA_SORT_ORDER] ?: MediaSortOrder.DATE_DESC.key,
            albumSortOrder = prefs[Keys.ALBUM_SORT_ORDER] ?: AlbumSortOrder.DATE_DESC.key,
            pinnedAlbumIds = decodeStringList(prefs[Keys.PINNED_ALBUM_IDS_JSON]).toSet(),
            highQualityThumbnails = prefs[Keys.HIGH_QUALITY_THUMBNAILS] ?: false,
            pinchToZoomEnabled = prefs[Keys.PINCH_TO_ZOOM] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            autoIndexDuplicates = prefs[Keys.AUTO_INDEX_DUPLICATES] ?: true,
            viewerBgStyle = prefs[Keys.VIEWER_BG_STYLE] ?: "black",
            viewerPinchToZoomEnabled = prefs[Keys.VIEWER_PINCH_TO_ZOOM] ?: true,
            viewerDoubleTapZoomEnabled = prefs[Keys.VIEWER_DOUBLE_TAP_ZOOM] ?: true,
            viewerImmersiveMode = prefs[Keys.VIEWER_IMMERSIVE_MODE] ?: true,
            viewerShowInfoOverlay = prefs[Keys.VIEWER_SHOW_INFO_OVERLAY] ?: false,
            viewerTapControlsToggle = prefs[Keys.VIEWER_TAP_CONTROLS] ?: true,
            viewerSwipeNavigation = prefs[Keys.VIEWER_SWIPE_NAV] ?: true,
            viewerFitMode = prefs[Keys.VIEWER_FIT_MODE] ?: "fit",
            viewerRotationMode = prefs[Keys.VIEWER_ROTATION_MODE] ?: "system",
            slideshowIntervalSeconds = (prefs[Keys.SLIDESHOW_INTERVAL_SECONDS] ?: 3).coerceIn(1, 15),
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            vaultAutoLockSeconds = (prefs[Keys.VAULT_AUTO_LOCK_SECONDS] ?: 30).coerceIn(5, 300),
            vaultBiometricEnabled = prefs[Keys.VAULT_BIOMETRIC_ENABLED] ?: true,
            stripExifOnExport = prefs[Keys.STRIP_EXIF_ON_EXPORT] ?: false,
            localSmartCategoriesEnabled = prefs[Keys.LOCAL_SMART_CATEGORIES] ?: true,
            recentSearches = decodeStringList(prefs[Keys.RECENT_SEARCHES_JSON])
        )
    }

    // Appearance & Liquid Glass setters
    suspend fun setThemeMode(mode: String) = edit { it[Keys.THEME_MODE] = mode }
    suspend fun setAccentColor(color: String) = edit { it[Keys.ACCENT_COLOR] = color }
    suspend fun setCustomAccentHex(hex: String) = edit { it[Keys.CUSTOM_ACCENT_HEX] = hex }
    suspend fun setBackgroundStyle(style: String) = edit { it[Keys.BACKGROUND_STYLE] = style }
    suspend fun setSurfaceStyle(style: String) = edit { it[Keys.SURFACE_STYLE] = style }
    suspend fun setGradientEnabled(enabled: Boolean) = edit { it[Keys.GRADIENT_ENABLED] = enabled }
    suspend fun setGlassIntensity(value: Float) = edit { it[Keys.GLASS_INTENSITY] = value.coerceIn(0.15f, 1.0f) }
    suspend fun setBlurIntensityDp(dp: Int) = edit { it[Keys.BLUR_INTENSITY_DP] = dp.coerceIn(0, 32) }
    suspend fun setThumbnailCornerRadiusDp(dp: Int) = edit { it[Keys.THUMBNAIL_RADIUS_DP] = dp.coerceIn(0, 24) }
    suspend fun setNavStyle(style: String) = edit { it[Keys.NAV_STYLE] = style }
    suspend fun setGridStyle(style: String) = edit { it[Keys.GRID_STYLE] = style }
    suspend fun setAlbumStyle(style: String) = edit { it[Keys.ALBUM_STYLE] = style }
    suspend fun setIconStyle(style: String) = edit { it[Keys.ICON_STYLE] = style }
    suspend fun setGridSpacingMode(mode: String) = edit { it[Keys.GRID_SPACING_MODE] = mode }
    suspend fun setAnimationsEnabled(enabled: Boolean) = edit { it[Keys.ANIMATIONS_ENABLED] = enabled }

    // Typography setters
    suspend fun setTextScale(scale: Float) = edit { it[Keys.TEXT_SCALE] = scale.coerceIn(0.85f, 1.30f) }
    suspend fun setUiScale(scale: Float) = edit { it[Keys.UI_SCALE] = scale.coerceIn(0.90f, 1.15f) }
    suspend fun setFontFamilyKey(family: String) = edit { it[Keys.FONT_FAMILY_KEY] = family }
    suspend fun setFontWeightKey(weight: String) = edit { it[Keys.FONT_WEIGHT_KEY] = weight }

    // Language & boot prefs
    @SuppressLint("ApplySharedPref")
    suspend fun setAppLanguage(lang: String) {
        val normalized = AppLocaleHelper.normalizeLanguage(lang)
        edit { it[Keys.APP_LANGUAGE] = normalized }
        withContext(Dispatchers.IO) {
            bootPrefs.edit().putString(AppLocaleHelper.KEY_BOOT_LANGUAGE, normalized).commit()
        }
    }

    @SuppressLint("ApplySharedPref")
    suspend fun setDefaultLandingTab(tab: String) {
        val normalized = AppLocaleHelper.normalizeLandingTab(tab)
        edit { it[Keys.DEFAULT_LANDING_TAB] = normalized }
        withContext(Dispatchers.IO) {
            bootPrefs.edit().putString(AppLocaleHelper.KEY_BOOT_LANDING_TAB, normalized).commit()
        }
    }

    @SuppressLint("ApplySharedPref")
    suspend fun syncBootPrefsIfNeeded(settings: AppSettings) = withContext(Dispatchers.IO) {
        val expectedLang = AppLocaleHelper.normalizeLanguage(settings.appLanguage)
        val expectedTab = AppLocaleHelper.normalizeLandingTab(settings.defaultLandingTab)
        val storedLang = bootPrefs.getString(AppLocaleHelper.KEY_BOOT_LANGUAGE, null)
        val storedTab = bootPrefs.getString(AppLocaleHelper.KEY_BOOT_LANDING_TAB, null)
        if (storedLang != expectedLang || storedTab != expectedTab) {
            bootPrefs.edit()
                .putString(AppLocaleHelper.KEY_BOOT_LANGUAGE, expectedLang)
                .putString(AppLocaleHelper.KEY_BOOT_LANDING_TAB, expectedTab)
                .commit()
        }
    }

    // Gallery setters
    suspend fun setGridColumns(cols: Int) = edit { it[Keys.GRID_COLUMNS] = cols.coerceIn(2, 5) }
    suspend fun setAlbumGridColumns(cols: Int) = edit { it[Keys.ALBUM_GRID_COLUMNS] = cols.coerceIn(2, 3) }
    suspend fun setDateGroupingEnabled(enabled: Boolean) = edit { it[Keys.DATE_GROUPING_ENABLED] = enabled }
    suspend fun setShowVideoDuration(show: Boolean) = edit { it[Keys.SHOW_VIDEO_DURATION] = show }
    suspend fun setShowFileNames(show: Boolean) = edit { it[Keys.SHOW_FILE_NAMES] = show }
    suspend fun setShowVideosInPhotos(show: Boolean) = edit { it[Keys.SHOW_VIDEOS_IN_PHOTOS] = show }
    suspend fun setShowScreenshotsInPhotos(show: Boolean) = edit { it[Keys.SHOW_SCREENSHOTS_IN_PHOTOS] = show }
    suspend fun setMediaSortOrder(order: String) = edit { it[Keys.MEDIA_SORT_ORDER] = order }
    suspend fun setAlbumSortOrder(order: String) = edit { it[Keys.ALBUM_SORT_ORDER] = order }

    suspend fun togglePinnedAlbum(albumId: String) {
        edit { prefs ->
            val current = decodeStringList(prefs[Keys.PINNED_ALBUM_IDS_JSON]).toMutableSet()
            if (!current.add(albumId)) current.remove(albumId)
            prefs[Keys.PINNED_ALBUM_IDS_JSON] = encodeStringList(current.toList())
        }
    }

    // Performance & Viewer setters
    suspend fun setHighQualityThumbnails(enabled: Boolean) = edit { it[Keys.HIGH_QUALITY_THUMBNAILS] = enabled }
    suspend fun setPinchToZoomEnabled(enabled: Boolean) = edit { it[Keys.PINCH_TO_ZOOM] = enabled }
    suspend fun setHapticsEnabled(enabled: Boolean) = edit { it[Keys.HAPTICS_ENABLED] = enabled }
    suspend fun setAutoIndexDuplicates(enabled: Boolean) = edit { it[Keys.AUTO_INDEX_DUPLICATES] = enabled }
    suspend fun setViewerBgStyle(style: String) = edit { it[Keys.VIEWER_BG_STYLE] = style }
    suspend fun setViewerPinchToZoomEnabled(enabled: Boolean) = edit { it[Keys.VIEWER_PINCH_TO_ZOOM] = enabled }
    suspend fun setViewerDoubleTapZoomEnabled(enabled: Boolean) = edit { it[Keys.VIEWER_DOUBLE_TAP_ZOOM] = enabled }
    suspend fun setViewerImmersiveMode(enabled: Boolean) = edit { it[Keys.VIEWER_IMMERSIVE_MODE] = enabled }
    suspend fun setViewerShowInfoOverlay(show: Boolean) = edit { it[Keys.VIEWER_SHOW_INFO_OVERLAY] = show }
    suspend fun setViewerTapControlsToggle(enabled: Boolean) = edit { it[Keys.VIEWER_TAP_CONTROLS] = enabled }
    suspend fun setViewerSwipeNavigation(enabled: Boolean) = edit { it[Keys.VIEWER_SWIPE_NAV] = enabled }
    suspend fun setViewerFitMode(mode: String) = edit { it[Keys.VIEWER_FIT_MODE] = mode }
    suspend fun setViewerRotationMode(mode: String) = edit { it[Keys.VIEWER_ROTATION_MODE] = mode }
    suspend fun setSlideshowIntervalSeconds(seconds: Int) = edit { it[Keys.SLIDESHOW_INTERVAL_SECONDS] = seconds.coerceIn(1, 15) }

    // Privacy & Security setters
    suspend fun setAppLockEnabled(enabled: Boolean) = edit { it[Keys.APP_LOCK_ENABLED] = enabled }
    suspend fun setVaultAutoLockSeconds(seconds: Int) = edit { it[Keys.VAULT_AUTO_LOCK_SECONDS] = seconds.coerceIn(5, 300) }
    suspend fun setVaultBiometricEnabled(enabled: Boolean) = edit { it[Keys.VAULT_BIOMETRIC_ENABLED] = enabled }
    suspend fun setStripExifOnExport(enabled: Boolean) = edit { it[Keys.STRIP_EXIF_ON_EXPORT] = enabled }
    suspend fun setLocalSmartCategoriesEnabled(enabled: Boolean) = edit { it[Keys.LOCAL_SMART_CATEGORIES] = enabled }

    // Recent searches
    suspend fun addRecentSearch(rawQuery: String) {
        val cleaned = rawQuery.trim()
        if (cleaned.length < 2) return
        edit { prefs ->
            val current = decodeStringList(prefs[Keys.RECENT_SEARCHES_JSON])
                .filterNot { it.equals(cleaned, ignoreCase = true) }
            prefs[Keys.RECENT_SEARCHES_JSON] = encodeStringList((listOf(cleaned) + current).take(8))
        }
    }

    suspend fun removeRecentSearch(query: String) {
        edit { prefs ->
            val updated = decodeStringList(prefs[Keys.RECENT_SEARCHES_JSON]).filterNot { it == query }
            prefs[Keys.RECENT_SEARCHES_JSON] = encodeStringList(updated)
        }
    }

    suspend fun clearRecentSearches() = edit { it.remove(Keys.RECENT_SEARCHES_JSON) }

    suspend fun exportSettingsJson(): String {
        val s = settingsFlow.first()
        return JSONObject().apply {
            put("app", "com.arisu.gallery")
            put("version", 3)
            put("exportedAt", System.currentTimeMillis())
            put("themeMode", s.themeMode)
            put("accentColor", s.accentColor)
            put("customAccentHex", s.customAccentHex)
            put("backgroundStyle", s.backgroundStyle)
            put("surfaceStyle", s.surfaceStyle)
            put("gradientEnabled", s.gradientEnabled)
            put("glassIntensity", s.glassIntensity.toDouble())
            put("blurIntensityDp", s.blurIntensityDp)
            put("thumbnailCornerRadiusDp", s.thumbnailCornerRadiusDp)
            put("navStyle", s.navStyle)
            put("gridStyle", s.gridStyle)
            put("albumStyle", s.albumStyle)
            put("iconStyle", s.iconStyle)
            put("gridSpacingMode", s.gridSpacingMode)
            put("appLanguage", s.appLanguage)
            put("animationsEnabled", s.animationsEnabled)
            put("textScale", s.textScale.toDouble())
            put("uiScale", s.uiScale.toDouble())
            put("fontFamilyKey", s.fontFamilyKey)
            put("fontWeightKey", s.fontWeightKey)
            put("gridColumns", s.gridColumns)
            put("albumGridColumns", s.albumGridColumns)
            put("dateGroupingEnabled", s.dateGroupingEnabled)
            put("showVideoDuration", s.showVideoDuration)
            put("showFileNames", s.showFileNames)
            put("showVideosInPhotos", s.showVideosInPhotos)
            put("showScreenshotsInPhotos", s.showScreenshotsInPhotos)
            put("defaultLandingTab", s.defaultLandingTab)
            put("mediaSortOrder", s.mediaSortOrder)
            put("albumSortOrder", s.albumSortOrder)
            put("highQualityThumbnails", s.highQualityThumbnails)
            put("pinchToZoomEnabled", s.pinchToZoomEnabled)
            put("hapticsEnabled", s.hapticsEnabled)
            put("autoIndexDuplicates", s.autoIndexDuplicates)
            put("viewerBgStyle", s.viewerBgStyle)
            put("viewerPinchToZoomEnabled", s.viewerPinchToZoomEnabled)
            put("viewerDoubleTapZoomEnabled", s.viewerDoubleTapZoomEnabled)
            put("viewerImmersiveMode", s.viewerImmersiveMode)
            put("viewerShowInfoOverlay", s.viewerShowInfoOverlay)
            put("viewerTapControlsToggle", s.viewerTapControlsToggle)
            put("viewerSwipeNavigation", s.viewerSwipeNavigation)
            put("viewerFitMode", s.viewerFitMode)
            put("viewerRotationMode", s.viewerRotationMode)
            put("slideshowIntervalSeconds", s.slideshowIntervalSeconds)
            put("appLockEnabled", s.appLockEnabled)
            put("vaultAutoLockSeconds", s.vaultAutoLockSeconds)
            put("vaultBiometricEnabled", s.vaultBiometricEnabled)
            put("stripExifOnExport", s.stripExifOnExport)
            put("localSmartCategoriesEnabled", s.localSmartCategoriesEnabled)
        }.toString(2)
    }

    @SuppressLint("ApplySharedPref")
    suspend fun importSettingsJson(jsonString: String): Boolean {
        return runCatching {
            val obj = JSONObject(jsonString)
            val appId = obj.optString("app")
            if (appId != "com.arisu.gallery") return false
            val importedLanguage = if (obj.has("appLanguage") && !obj.isNull("appLanguage")) {
                AppLocaleHelper.normalizeLanguage(obj.getString("appLanguage"))
            } else null
            val importedLandingTab = if (obj.has("defaultLandingTab") && !obj.isNull("defaultLandingTab")) {
                AppLocaleHelper.normalizeLandingTab(obj.getString("defaultLandingTab"))
            } else null

            var syncPair: Pair<String, String> = "system" to "photos"
            context.galleryDataStore.edit { prefs ->
                if (obj.has("themeMode")) prefs[Keys.THEME_MODE] = obj.getString("themeMode")
                if (obj.has("accentColor")) prefs[Keys.ACCENT_COLOR] = obj.getString("accentColor")
                if (obj.has("customAccentHex")) prefs[Keys.CUSTOM_ACCENT_HEX] = obj.getString("customAccentHex")
                if (obj.has("backgroundStyle")) prefs[Keys.BACKGROUND_STYLE] = obj.getString("backgroundStyle")
                if (obj.has("surfaceStyle")) prefs[Keys.SURFACE_STYLE] = obj.getString("surfaceStyle")
                if (obj.has("gradientEnabled")) prefs[Keys.GRADIENT_ENABLED] = obj.getBoolean("gradientEnabled")
                if (obj.has("glassIntensity")) prefs[Keys.GLASS_INTENSITY] = obj.getDouble("glassIntensity").toFloat().coerceIn(0.15f, 1.0f)
                if (obj.has("blurIntensityDp")) prefs[Keys.BLUR_INTENSITY_DP] = obj.getInt("blurIntensityDp").coerceIn(0, 32)
                if (obj.has("thumbnailCornerRadiusDp")) prefs[Keys.THUMBNAIL_RADIUS_DP] = obj.getInt("thumbnailCornerRadiusDp").coerceIn(0, 24)
                if (obj.has("navStyle")) prefs[Keys.NAV_STYLE] = obj.getString("navStyle")
                if (obj.has("gridStyle")) prefs[Keys.GRID_STYLE] = obj.getString("gridStyle")
                if (obj.has("albumStyle")) prefs[Keys.ALBUM_STYLE] = obj.getString("albumStyle")
                if (obj.has("iconStyle")) prefs[Keys.ICON_STYLE] = obj.getString("iconStyle")
                if (obj.has("gridSpacingMode")) prefs[Keys.GRID_SPACING_MODE] = obj.getString("gridSpacingMode")
                if (obj.has("animationsEnabled")) prefs[Keys.ANIMATIONS_ENABLED] = obj.getBoolean("animationsEnabled")
                if (obj.has("textScale")) prefs[Keys.TEXT_SCALE] = obj.getDouble("textScale").toFloat().coerceIn(0.85f, 1.30f)
                if (obj.has("uiScale")) prefs[Keys.UI_SCALE] = obj.getDouble("uiScale").toFloat().coerceIn(0.90f, 1.15f)
                if (obj.has("fontFamilyKey")) prefs[Keys.FONT_FAMILY_KEY] = obj.getString("fontFamilyKey")
                if (obj.has("fontWeightKey")) prefs[Keys.FONT_WEIGHT_KEY] = obj.getString("fontWeightKey")
                if (obj.has("gridColumns")) prefs[Keys.GRID_COLUMNS] = obj.getInt("gridColumns").coerceIn(2, 5)
                if (obj.has("albumGridColumns")) prefs[Keys.ALBUM_GRID_COLUMNS] = obj.getInt("albumGridColumns").coerceIn(2, 3)

                val (effectiveLang, effectiveTab) = AppLocaleHelper.resolveBootSyncValues(
                    importedLanguage = importedLanguage,
                    importedLandingTab = importedLandingTab,
                    existingLanguage = prefs[Keys.APP_LANGUAGE],
                    existingLandingTab = prefs[Keys.DEFAULT_LANDING_TAB]
                )
                if (importedLanguage != null) prefs[Keys.APP_LANGUAGE] = effectiveLang
                if (importedLandingTab != null) prefs[Keys.DEFAULT_LANDING_TAB] = effectiveTab
                syncPair = effectiveLang to effectiveTab

                if (obj.has("dateGroupingEnabled")) prefs[Keys.DATE_GROUPING_ENABLED] = obj.getBoolean("dateGroupingEnabled")
                if (obj.has("showVideoDuration")) prefs[Keys.SHOW_VIDEO_DURATION] = obj.getBoolean("showVideoDuration")
                if (obj.has("showFileNames")) prefs[Keys.SHOW_FILE_NAMES] = obj.getBoolean("showFileNames")
                if (obj.has("showVideosInPhotos")) prefs[Keys.SHOW_VIDEOS_IN_PHOTOS] = obj.getBoolean("showVideosInPhotos")
                if (obj.has("showScreenshotsInPhotos")) prefs[Keys.SHOW_SCREENSHOTS_IN_PHOTOS] = obj.getBoolean("showScreenshotsInPhotos")
                if (obj.has("mediaSortOrder")) prefs[Keys.MEDIA_SORT_ORDER] = obj.getString("mediaSortOrder")
                if (obj.has("albumSortOrder")) prefs[Keys.ALBUM_SORT_ORDER] = obj.getString("albumSortOrder")
                if (obj.has("highQualityThumbnails")) prefs[Keys.HIGH_QUALITY_THUMBNAILS] = obj.getBoolean("highQualityThumbnails")
                if (obj.has("pinchToZoomEnabled")) prefs[Keys.PINCH_TO_ZOOM] = obj.getBoolean("pinchToZoomEnabled")
                if (obj.has("hapticsEnabled")) prefs[Keys.HAPTICS_ENABLED] = obj.getBoolean("hapticsEnabled")
                if (obj.has("autoIndexDuplicates")) prefs[Keys.AUTO_INDEX_DUPLICATES] = obj.getBoolean("autoIndexDuplicates")
                if (obj.has("viewerBgStyle")) prefs[Keys.VIEWER_BG_STYLE] = obj.getString("viewerBgStyle")
                if (obj.has("viewerPinchToZoomEnabled")) prefs[Keys.VIEWER_PINCH_TO_ZOOM] = obj.getBoolean("viewerPinchToZoomEnabled")
                if (obj.has("viewerDoubleTapZoomEnabled")) prefs[Keys.VIEWER_DOUBLE_TAP_ZOOM] = obj.getBoolean("viewerDoubleTapZoomEnabled")
                if (obj.has("viewerImmersiveMode")) prefs[Keys.VIEWER_IMMERSIVE_MODE] = obj.getBoolean("viewerImmersiveMode")
                if (obj.has("viewerShowInfoOverlay")) prefs[Keys.VIEWER_SHOW_INFO_OVERLAY] = obj.getBoolean("viewerShowInfoOverlay")
                if (obj.has("viewerTapControlsToggle")) prefs[Keys.VIEWER_TAP_CONTROLS] = obj.getBoolean("viewerTapControlsToggle")
                if (obj.has("viewerSwipeNavigation")) prefs[Keys.VIEWER_SWIPE_NAV] = obj.getBoolean("viewerSwipeNavigation")
                if (obj.has("viewerFitMode")) prefs[Keys.VIEWER_FIT_MODE] = obj.getString("viewerFitMode")
                if (obj.has("viewerRotationMode")) prefs[Keys.VIEWER_ROTATION_MODE] = obj.getString("viewerRotationMode")
                if (obj.has("slideshowIntervalSeconds")) prefs[Keys.SLIDESHOW_INTERVAL_SECONDS] = obj.getInt("slideshowIntervalSeconds").coerceIn(1, 15)
                if (obj.has("appLockEnabled")) prefs[Keys.APP_LOCK_ENABLED] = obj.getBoolean("appLockEnabled")
                if (obj.has("vaultAutoLockSeconds")) prefs[Keys.VAULT_AUTO_LOCK_SECONDS] = obj.getInt("vaultAutoLockSeconds").coerceIn(5, 300)
                if (obj.has("vaultBiometricEnabled")) prefs[Keys.VAULT_BIOMETRIC_ENABLED] = obj.getBoolean("vaultBiometricEnabled")
                if (obj.has("stripExifOnExport")) prefs[Keys.STRIP_EXIF_ON_EXPORT] = obj.getBoolean("stripExifOnExport")
                if (obj.has("localSmartCategoriesEnabled")) prefs[Keys.LOCAL_SMART_CATEGORIES] = obj.getBoolean("localSmartCategoriesEnabled")
            }
            withContext(Dispatchers.IO) {
                bootPrefs.edit()
                    .putString(AppLocaleHelper.KEY_BOOT_LANGUAGE, syncPair.first)
                    .putString(AppLocaleHelper.KEY_BOOT_LANDING_TAB, syncPair.second)
                    .commit()
            }
            true
        }.getOrDefault(false)
    }

    private fun decodeStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotEmpty()) add(v)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeStringList(list: List<String>): String =
        JSONArray().apply { list.forEach { put(it) } }.toString()

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.galleryDataStore.edit(block)
    }
}
