package com.iarisu.gallery.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.iarisu.gallery.data.model.AlbumSortOrder
import com.iarisu.gallery.data.model.AppSettings
import com.iarisu.gallery.data.model.MediaSortOrder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.galleryDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "gallery_preferences"
)

class AppPreferencesDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val ALBUM_GRID_COLUMNS = intPreferencesKey("album_grid_columns")
        val SHOW_VIDEO_DURATION = booleanPreferencesKey("show_video_duration")
        val SHOW_FILE_NAMES = booleanPreferencesKey("show_file_names")
        val HIGH_QUALITY_THUMBNAILS = booleanPreferencesKey("high_quality_thumbnails")
        val PINCH_TO_ZOOM = booleanPreferencesKey("pinch_to_zoom")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val MEDIA_SORT_ORDER = stringPreferencesKey("media_sort_order")
        val ALBUM_SORT_ORDER = stringPreferencesKey("album_sort_order")
        val VAULT_AUTO_LOCK_SECONDS = intPreferencesKey("vault_auto_lock_seconds")
        val VAULT_BIOMETRIC_ENABLED = booleanPreferencesKey("vault_biometric_enabled")
        val LOCAL_SMART_CATEGORIES = booleanPreferencesKey("local_smart_categories")
        val SLIDESHOW_INTERVAL_SECONDS = intPreferencesKey("slideshow_interval_seconds")
    }

    val settingsFlow: Flow<AppSettings> = context.galleryDataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[Keys.THEME_MODE] ?: "amoled_dark",
            accentColor = prefs[Keys.ACCENT_COLOR] ?: "purple",
            gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 3).coerceIn(2, 5),
            albumGridColumns = (prefs[Keys.ALBUM_GRID_COLUMNS] ?: 2).coerceIn(2, 3),
            showVideoDuration = prefs[Keys.SHOW_VIDEO_DURATION] ?: true,
            showFileNames = prefs[Keys.SHOW_FILE_NAMES] ?: false,
            highQualityThumbnails = prefs[Keys.HIGH_QUALITY_THUMBNAILS] ?: false,
            pinchToZoomEnabled = prefs[Keys.PINCH_TO_ZOOM] ?: true,
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            mediaSortOrder = prefs[Keys.MEDIA_SORT_ORDER] ?: MediaSortOrder.DATE_DESC.key,
            albumSortOrder = prefs[Keys.ALBUM_SORT_ORDER] ?: AlbumSortOrder.DATE_DESC.key,
            vaultAutoLockSeconds = prefs[Keys.VAULT_AUTO_LOCK_SECONDS] ?: 30,
            vaultBiometricEnabled = prefs[Keys.VAULT_BIOMETRIC_ENABLED] ?: true,
            localSmartCategoriesEnabled = prefs[Keys.LOCAL_SMART_CATEGORIES] ?: true,
            slideshowIntervalSeconds = (prefs[Keys.SLIDESHOW_INTERVAL_SECONDS] ?: 3).coerceIn(1, 15)
        )
    }

    suspend fun setThemeMode(mode: String) = edit { it[Keys.THEME_MODE] = mode }
    suspend fun setAccentColor(color: String) = edit { it[Keys.ACCENT_COLOR] = color }
    suspend fun setGridColumns(cols: Int) = edit { it[Keys.GRID_COLUMNS] = cols.coerceIn(2, 5) }
    suspend fun setAlbumGridColumns(cols: Int) = edit { it[Keys.ALBUM_GRID_COLUMNS] = cols.coerceIn(2, 3) }
    suspend fun setShowVideoDuration(show: Boolean) = edit { it[Keys.SHOW_VIDEO_DURATION] = show }
    suspend fun setShowFileNames(show: Boolean) = edit { it[Keys.SHOW_FILE_NAMES] = show }
    suspend fun setHighQualityThumbnails(enabled: Boolean) = edit { it[Keys.HIGH_QUALITY_THUMBNAILS] = enabled }
    suspend fun setPinchToZoomEnabled(enabled: Boolean) = edit { it[Keys.PINCH_TO_ZOOM] = enabled }
    suspend fun setAnimationsEnabled(enabled: Boolean) = edit { it[Keys.ANIMATIONS_ENABLED] = enabled }
    suspend fun setHapticsEnabled(enabled: Boolean) = edit { it[Keys.HAPTICS_ENABLED] = enabled }
    suspend fun setMediaSortOrder(order: String) = edit { it[Keys.MEDIA_SORT_ORDER] = order }
    suspend fun setAlbumSortOrder(order: String) = edit { it[Keys.ALBUM_SORT_ORDER] = order }
    suspend fun setVaultAutoLockSeconds(seconds: Int) = edit { it[Keys.VAULT_AUTO_LOCK_SECONDS] = seconds }
    suspend fun setVaultBiometricEnabled(enabled: Boolean) = edit { it[Keys.VAULT_BIOMETRIC_ENABLED] = enabled }
    suspend fun setLocalSmartCategoriesEnabled(enabled: Boolean) = edit { it[Keys.LOCAL_SMART_CATEGORIES] = enabled }
    suspend fun setSlideshowIntervalSeconds(seconds: Int) = edit { it[Keys.SLIDESHOW_INTERVAL_SECONDS] = seconds.coerceIn(1, 15) }

    suspend fun exportSettingsJson(): String {
        val s = settingsFlow.first()
        return JSONObject().apply {
            put("app", "com.iarisu.gallery")
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())
            put("themeMode", s.themeMode)
            put("accentColor", s.accentColor)
            put("gridColumns", s.gridColumns)
            put("albumGridColumns", s.albumGridColumns)
            put("showVideoDuration", s.showVideoDuration)
            put("showFileNames", s.showFileNames)
            put("highQualityThumbnails", s.highQualityThumbnails)
            put("pinchToZoomEnabled", s.pinchToZoomEnabled)
            put("animationsEnabled", s.animationsEnabled)
            put("hapticsEnabled", s.hapticsEnabled)
            put("mediaSortOrder", s.mediaSortOrder)
            put("albumSortOrder", s.albumSortOrder)
            put("vaultAutoLockSeconds", s.vaultAutoLockSeconds)
            put("vaultBiometricEnabled", s.vaultBiometricEnabled)
            put("localSmartCategoriesEnabled", s.localSmartCategoriesEnabled)
            put("slideshowIntervalSeconds", s.slideshowIntervalSeconds)
        }.toString(2)
    }

    suspend fun importSettingsJson(jsonString: String): Boolean {
        return runCatching {
            val obj = JSONObject(jsonString)
            if (obj.optString("app") != "com.iarisu.gallery") return false
            context.galleryDataStore.edit { prefs ->
                if (obj.has("themeMode")) prefs[Keys.THEME_MODE] = obj.getString("themeMode")
                if (obj.has("accentColor")) prefs[Keys.ACCENT_COLOR] = obj.getString("accentColor")
                if (obj.has("gridColumns")) prefs[Keys.GRID_COLUMNS] = obj.getInt("gridColumns").coerceIn(2, 5)
                if (obj.has("albumGridColumns")) prefs[Keys.ALBUM_GRID_COLUMNS] = obj.getInt("albumGridColumns").coerceIn(2, 3)
                if (obj.has("showVideoDuration")) prefs[Keys.SHOW_VIDEO_DURATION] = obj.getBoolean("showVideoDuration")
                if (obj.has("showFileNames")) prefs[Keys.SHOW_FILE_NAMES] = obj.getBoolean("showFileNames")
                if (obj.has("highQualityThumbnails")) prefs[Keys.HIGH_QUALITY_THUMBNAILS] = obj.getBoolean("highQualityThumbnails")
                if (obj.has("pinchToZoomEnabled")) prefs[Keys.PINCH_TO_ZOOM] = obj.getBoolean("pinchToZoomEnabled")
                if (obj.has("animationsEnabled")) prefs[Keys.ANIMATIONS_ENABLED] = obj.getBoolean("animationsEnabled")
                if (obj.has("hapticsEnabled")) prefs[Keys.HAPTICS_ENABLED] = obj.getBoolean("hapticsEnabled")
                if (obj.has("mediaSortOrder")) prefs[Keys.MEDIA_SORT_ORDER] = obj.getString("mediaSortOrder")
                if (obj.has("albumSortOrder")) prefs[Keys.ALBUM_SORT_ORDER] = obj.getString("albumSortOrder")
                if (obj.has("vaultAutoLockSeconds")) prefs[Keys.VAULT_AUTO_LOCK_SECONDS] = obj.getInt("vaultAutoLockSeconds")
                if (obj.has("vaultBiometricEnabled")) prefs[Keys.VAULT_BIOMETRIC_ENABLED] = obj.getBoolean("vaultBiometricEnabled")
                if (obj.has("localSmartCategoriesEnabled")) prefs[Keys.LOCAL_SMART_CATEGORIES] = obj.getBoolean("localSmartCategoriesEnabled")
                if (obj.has("slideshowIntervalSeconds")) prefs[Keys.SLIDESHOW_INTERVAL_SECONDS] = obj.getInt("slideshowIntervalSeconds").coerceIn(1, 15)
            }
            true
        }.getOrDefault(false)
    }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.galleryDataStore.edit(block)
    }
}
