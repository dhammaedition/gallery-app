package com.arisu.gallery

import com.arisu.gallery.core.common.DateGrouping
import com.arisu.gallery.core.common.FormatUtils
import com.arisu.gallery.core.media.CropRectNorm
import com.arisu.gallery.core.media.DuplicateDetector
import com.arisu.gallery.core.theme.AccentColorOption
import com.arisu.gallery.core.theme.ThemeModeOption
import com.arisu.gallery.data.model.MediaItem
import com.arisu.gallery.data.model.MediaSortOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class GalleryUnitTests {

    @Test
    fun formatBytes_scalesUnitsCorrectly() {
        assertEquals("0 B", FormatUtils.formatBytes(0L))
        assertEquals("512 B", FormatUtils.formatBytes(512L))
        assertEquals("1 KB", FormatUtils.formatBytes(1024L))
        assertEquals("1.5 MB", FormatUtils.formatBytes((1.5 * 1024 * 1024).toLong()))
        assertEquals("2 GB", FormatUtils.formatBytes(2L * 1024 * 1024 * 1024))
    }

    @Test
    fun formatDuration_formatsMinutesAndHours() {
        assertEquals("0:00", FormatUtils.formatDuration(0L))
        assertEquals("0:09", FormatUtils.formatDuration(9_000L))
        assertEquals("2:05", FormatUtils.formatDuration(125_000L))
        assertEquals("1:01:05", FormatUtils.formatDuration(3_665_000L))
    }

    @Test
    fun daysRemainingInTrash_clampsAndDefaultsSafely() {
        assertEquals(30, FormatUtils.daysRemainingInTrash(0L))
        assertEquals(0, FormatUtils.daysRemainingInTrash(1L))
        val tenDaysLater = (System.currentTimeMillis() / 1000L) + 10L * 86_400L + 60L
        assertEquals(10, FormatUtils.daysRemainingInTrash(tenDaysLater))
    }

    @Test
    fun hammingDistance_countsDifferingBitsAcross64Bits() {
        assertEquals(0, DuplicateDetector.hammingDistance(0b1010L, 0b1010L))
        assertEquals(1, DuplicateDetector.hammingDistance(0b1010L, 0b1011L))
        assertEquals(4, DuplicateDetector.hammingDistance(0b0000L, 0b1111L))
        assertEquals(64, DuplicateDetector.hammingDistance(0L, -1L))
    }

    @Test
    fun stableKey_preventsImageVideoIdCollisions() {
        val image = fakeMedia(id = 42L, name = "photo.jpg", dateMs = 1000L, isVideo = false)
        val video = fakeMedia(id = 42L, name = "clip.mp4", dateMs = 1000L, isVideo = true)
        assertNotEquals(image.stableKey, video.stableKey)
        assertEquals("i_42", image.stableKey)
        assertEquals("v_42", video.stableKey)
    }

    @Test
    fun dateGrouping_labelsTodayAndYesterday() {
        val nowCal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 30, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val yesterdayCal = (nowCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -1)
        }
        val olderCal = (nowCal.clone() as Calendar).apply {
            set(2025, Calendar.MARCH, 15, 10, 0, 0)
        }

        val items = listOf(
            fakeMedia(1, "today.jpg", nowCal.timeInMillis),
            fakeMedia(2, "yesterday.jpg", yesterdayCal.timeInMillis),
            fakeMedia(3, "old.jpg", olderCal.timeInMillis)
        )

        val groups = DateGrouping.groupByDate(items, nowMillis = nowCal.timeInMillis)
        assertEquals(3, groups.size)
        assertEquals("Today", groups[0].title)
        assertEquals("Yesterday", groups[1].title)
        assertTrue(groups[2].title.contains("2025"))
    }

    @Test
    fun sortMedia_ordersByDateNameAndSize() {
        val items = listOf(
            fakeMedia(1, "zeta.jpg", 100L, sizeBytes = 500),
            fakeMedia(2, "alpha.jpg", 200L, sizeBytes = 5000),
            fakeMedia(3, "mid.jpg", 300L, sizeBytes = 1000)
        )
        assertEquals(listOf("alpha.jpg", "mid.jpg", "zeta.jpg"),
            DateGrouping.sortMedia(items, MediaSortOrder.NAME_ASC).map { it.displayName })
        assertEquals(listOf("zeta.jpg", "mid.jpg", "alpha.jpg"),
            DateGrouping.sortMedia(items, MediaSortOrder.NAME_DESC).map { it.displayName })
        assertEquals(listOf(2L, 3L, 1L),
            DateGrouping.sortMedia(items, MediaSortOrder.SIZE_DESC).map { it.id })
        assertEquals(listOf(1L, 3L, 2L),
            DateGrouping.sortMedia(items, MediaSortOrder.SIZE_ASC).map { it.id })
        assertEquals(listOf(3L, 2L, 1L),
            DateGrouping.sortMedia(items, MediaSortOrder.DATE_DESC).map { it.id })
        assertEquals(listOf(1L, 2L, 3L),
            DateGrouping.sortMedia(items, MediaSortOrder.DATE_ASC).map { it.id })
    }

    @Test
    fun smartCategoryPredicates_detectScreenshotsSelfiesDocsAndLargeFiles() {
        val screenshot = fakeMedia(
            id = 10, name = "Screenshot_20261230.png", dateMs = 1000L, relPath = "Pictures/Screenshots/"
        )
        val selfie = fakeMedia(
            id = 11, name = "IMG_selfie_01.jpg", dateMs = 1000L, relPath = "DCIM/Camera/"
        )
        val doc = fakeMedia(
            id = 12, name = "receipt_grocery.jpg", dateMs = 1000L, relPath = "Pictures/Documents/"
        )
        val largeVideo = fakeMedia(
            id = 13, name = "clip.mp4", dateMs = 1000L, sizeBytes = 60L * 1024 * 1024, isVideo = true
        )
        assertTrue(screenshot.isScreenshot)
        assertFalse(screenshot.isDocumentCandidate)
        assertTrue(selfie.isSelfieCandidate)
        assertTrue(doc.isDocumentCandidate)
        assertTrue(largeVideo.isLargeFile)
    }

    @Test
    fun cropRectNorm_detectsFullAndCropped() {
        assertTrue(CropRectNorm().isFull)
        assertFalse(CropRectNorm(left = 0.1f, top = 0.1f, right = 0.9f, bottom = 0.9f).isFull)
    }

    @Test
    fun themeAndAccentLookup_fallbackSafely() {
        assertEquals(ThemeModeOption.AMOLED_DARK, ThemeModeOption.fromKey("unknown"))
        assertEquals(ThemeModeOption.LIGHT, ThemeModeOption.fromKey("light"))
        assertEquals(ThemeModeOption.SYSTEM, ThemeModeOption.fromKey("system"))
        assertEquals(AccentColorOption.PURPLE, AccentColorOption.fromKey("invalid"))
        assertEquals(AccentColorOption.EMERALD, AccentColorOption.fromKey("emerald"))
        assertEquals(AccentColorOption.SILVER, AccentColorOption.fromKey("silver"))
    }

    @Test
    fun timelineGrouping_handlesMonthsDaysAndUnknownDatesWithoutInventing() {
        val decCal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 30, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val novCal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 10, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val items = listOf(
            fakeMedia(1, "dec.jpg", decCal.timeInMillis),
            fakeMedia(2, "nov.jpg", novCal.timeInMillis),
            fakeMedia(3, "missing_date.jpg", 0L)
        )

        val sections = DateGrouping.groupByMonthAndDay(items, nowMillis = decCal.timeInMillis)
        assertEquals(3, sections.size)
        assertEquals("2026-12", sections[0].monthKey)
        assertEquals("2026-11", sections[1].monthKey)
        assertEquals("unknown", sections[2].monthKey)
        assertEquals("Unknown Date", sections[2].monthLabel)
    }

    @Test
    fun appSettings_defaultsToAmoledIrisAndPhotosTab() {
        val defaults = com.arisu.gallery.data.model.AppSettings()
        assertEquals("amoled_dark", defaults.themeMode)
        assertEquals("iris", defaults.accentColor)
        assertEquals("photos", defaults.defaultLandingTab)
        assertEquals(12, defaults.thumbnailCornerRadiusDp)
        assertEquals("compact", defaults.gridSpacingMode)
        assertEquals("floating_glass", defaults.navStyle)
        assertEquals("glass", defaults.surfaceStyle)
        assertTrue(defaults.dateGroupingEnabled)
        assertTrue(defaults.showVideosInPhotos)
        assertTrue(defaults.showScreenshotsInPhotos)
        assertTrue(defaults.viewerPinchToZoomEnabled)
        assertTrue(defaults.viewerDoubleTapZoomEnabled)
        assertTrue(defaults.viewerImmersiveMode)
        assertTrue(defaults.viewerTapControlsToggle)
        assertTrue(defaults.viewerSwipeNavigation)
        assertFalse(defaults.appLockEnabled)
        assertFalse(defaults.stripExifOnExport)
    }

    @Test
    fun sortMedia_ordersByModifiedDateDescending() {
        val older = fakeMedia(1, "old_mod.jpg", dateMs = 500_000L).copy(dateModifiedSeconds = 100L)
        val newer = fakeMedia(2, "new_mod.jpg", dateMs = 100_000L).copy(dateModifiedSeconds = 900L)
        val sorted = DateGrouping.sortMedia(listOf(older, newer), MediaSortOrder.MODIFIED_DESC)
        assertEquals(listOf(2L, 1L), sorted.map { it.id })
    }

    @Test
    fun collectionPredicates_detectCameraAndDownloads() {
        val cam = fakeMedia(1, "IMG_001.jpg", dateMs = 1000L, relPath = "DCIM/Camera/").copy(bucketName = "Camera")
        val dl = fakeMedia(2, "wall.png", dateMs = 1000L, relPath = "Download/").copy(bucketName = "Download")
        assertTrue(cam.isCameraItem)
        assertFalse(cam.isDownloadItem)
        assertTrue(dl.isDownloadItem)
        assertFalse(dl.isCameraItem)
    }

    @Test
    fun colorAndThemeTokens_parseHexAndLookupSafely() {
        val fallback = com.arisu.gallery.core.theme.BrandPurplePrimary
        assertEquals(
            androidx.compose.ui.graphics.Color(0xFF38BDF8L),
            com.arisu.gallery.core.theme.parseHexColorOrDefault("#38BDF8", fallback)
        )
        assertEquals(
            fallback,
            com.arisu.gallery.core.theme.parseHexColorOrDefault("not-a-color", fallback)
        )
        assertEquals(
            com.arisu.gallery.core.theme.BackgroundStyleOption.OBSIDIAN,
            com.arisu.gallery.core.theme.BackgroundStyleOption.fromKey("obsidian")
        )
        assertEquals(
            com.arisu.gallery.core.theme.BackgroundStyleOption.PURE_BLACK,
            com.arisu.gallery.core.theme.BackgroundStyleOption.fromKey("unknown")
        )
        assertEquals(AccentColorOption.PURPLE, AccentColorOption.fromKey("iris"))
        assertEquals(AccentColorOption.CUSTOM, AccentColorOption.fromKey("custom"))
    }

    @Test
    fun typographyBuilder_clampsScaleAndSupportsLocalFamilies() {
        val scaledUp = com.arisu.gallery.core.theme.buildGalleryTypography("serif", "bold", 2.0f)
        val clampedMax = com.arisu.gallery.core.theme.buildGalleryTypography("serif", "bold", 1.30f)
        assertEquals(clampedMax.bodyMedium.fontSize, scaledUp.bodyMedium.fontSize)
        assertEquals(androidx.compose.ui.text.font.FontFamily.Serif, scaledUp.bodyMedium.fontFamily)

        val mono = com.arisu.gallery.core.theme.buildGalleryTypography("mono", "normal", 0.5f)
        val clampedMin = com.arisu.gallery.core.theme.buildGalleryTypography("mono", "normal", 0.85f)
        assertEquals(clampedMin.titleMedium.fontSize, mono.titleMedium.fontSize)
        assertEquals(androidx.compose.ui.text.font.FontFamily.Monospace, mono.titleMedium.fontFamily)
    }

    @Test
    fun editorAdjustmentsAndSnapshot_defaultsCleanly() {
        val adj = com.arisu.gallery.core.media.ImageAdjustments()
        assertEquals(0f, adj.exposure, 0.0001f)
        assertEquals(0f, adj.highlights, 0.0001f)
        assertEquals(0f, adj.shadows, 0.0001f)
        assertEquals(0f, adj.temperature, 0.0001f)
        assertEquals(0f, adj.tint, 0.0001f)
        assertEquals(0f, adj.hueDegrees, 0.0001f)
        assertEquals(0f, adj.blur, 0.0001f)
        assertEquals(0f, adj.vignette, 0.0001f)
        assertFalse(adj.grayscale)
        assertEquals("", adj.watermarkText)
        val snap = com.arisu.gallery.core.media.EditorSnapshot(adj, "Full", emptyList(), emptyList())
        assertEquals("Full", snap.selectedCropLabel)
    }

    @Test
    fun themeContrast_meetsWcagAcrossAllThemesBackgroundsAndAccents() {
        // Check every dark/AMOLED background × every accent preset
        for (nonAmoled in listOf(false, true)) {
            for (bg in com.arisu.gallery.core.theme.BackgroundStyleOption.entries) {
                for (accent in AccentColorOption.entries) {
                    val scheme = com.arisu.gallery.core.theme.galleryDarkColorScheme(
                        accent.darkPrimary,
                        accent.darkSecondary,
                        accent.darkContainer,
                        bg,
                        nonAmoled
                    )
                    assertTrue(
                        "onBackground vs background failed for $bg / $accent",
                        com.arisu.gallery.core.theme.contrastRatio(scheme.onBackground, scheme.background) >= 4.5f
                    )
                    assertTrue(
                        "onSurface vs surface failed for $bg / $accent",
                        com.arisu.gallery.core.theme.contrastRatio(scheme.onSurface, scheme.surface) >= 4.5f
                    )
                    assertTrue(
                        "onSurfaceVariant vs surface failed for $bg / $accent",
                        com.arisu.gallery.core.theme.contrastRatio(scheme.onSurfaceVariant, scheme.surface) >= 4.5f
                    )
                    assertTrue(
                        "primary vs surface failed for $bg / $accent",
                        com.arisu.gallery.core.theme.contrastRatio(scheme.primary, scheme.surface) >= 4.5f
                    )
                    assertTrue(
                        "onPrimary vs primary failed for $bg / $accent",
                        com.arisu.gallery.core.theme.contrastRatio(scheme.onPrimary, scheme.primary) >= 4.5f
                    )
                    assertTrue(
                        "onPrimaryContainer vs primaryContainer failed for $bg / $accent",
                        com.arisu.gallery.core.theme.contrastRatio(scheme.onPrimaryContainer, scheme.primaryContainer) >= 4.5f
                    )
                }
            }
        }

        // Check Light theme across all accent presets
        for (accent in AccentColorOption.entries) {
            val scheme = com.arisu.gallery.core.theme.galleryLightColorScheme(accent.lightPrimary, accent.lightContainer)
            assertTrue(com.arisu.gallery.core.theme.contrastRatio(scheme.onBackground, scheme.background) >= 4.5f)
            assertTrue(com.arisu.gallery.core.theme.contrastRatio(scheme.onSurface, scheme.surface) >= 4.5f)
            assertTrue(com.arisu.gallery.core.theme.contrastRatio(scheme.onSurfaceVariant, scheme.surface) >= 4.5f)
            assertTrue(com.arisu.gallery.core.theme.contrastRatio(scheme.primary, scheme.surface) >= 4.5f)
            assertTrue(com.arisu.gallery.core.theme.contrastRatio(scheme.onPrimary, scheme.primary) >= 4.5f)
            assertTrue(com.arisu.gallery.core.theme.contrastRatio(scheme.onPrimaryContainer, scheme.primaryContainer) >= 4.5f)
        }

        // Extreme custom HEX colours must stay readable in both dark and light modes
        for (hex in listOf("#000000", "#050505", "#FFFFFF", "#FACC15", "#1E3A8A", "#FF00FF")) {
            val c = com.arisu.gallery.core.theme.parseHexColorOrDefault(hex)
            val dark = com.arisu.gallery.core.theme.galleryDarkColorScheme(
                c,
                c,
                com.arisu.gallery.core.theme.BrandPurpleContainer,
                com.arisu.gallery.core.theme.BackgroundStyleOption.PURE_BLACK,
                false
            )
            assertTrue("dark primary vs surface for $hex", com.arisu.gallery.core.theme.contrastRatio(dark.primary, dark.surface) >= 4.5f)
            assertTrue("dark onPrimary vs primary for $hex", com.arisu.gallery.core.theme.contrastRatio(dark.onPrimary, dark.primary) >= 4.5f)
            assertTrue("dark onPrimaryContainer for $hex", com.arisu.gallery.core.theme.contrastRatio(dark.onPrimaryContainer, dark.primaryContainer) >= 4.5f)

            val light = com.arisu.gallery.core.theme.galleryLightColorScheme(c, com.arisu.gallery.core.theme.LightSurfaceVariant)
            assertTrue("light primary vs surface for $hex", com.arisu.gallery.core.theme.contrastRatio(light.primary, light.surface) >= 4.5f)
            assertTrue("light onPrimary vs primary for $hex", com.arisu.gallery.core.theme.contrastRatio(light.onPrimary, light.primary) >= 4.5f)
            assertTrue("light onPrimaryContainer for $hex", com.arisu.gallery.core.theme.contrastRatio(light.onPrimaryContainer, light.primaryContainer) >= 4.5f)
        }
    }

    @Test
    fun localeHelper_normalizesLanguageAndLandingTabSafely() {
        val helper = com.arisu.gallery.core.common.AppLocaleHelper
        assertEquals("system", helper.normalizeLanguage(null))
        assertEquals("system", helper.normalizeLanguage(""))
        assertEquals("system", helper.normalizeLanguage("fr"))
        assertEquals("en", helper.normalizeLanguage(" EN "))
        assertEquals("hi", helper.normalizeLanguage("Hi"))

        assertEquals("photos", helper.normalizeLandingTab(null))
        assertEquals("photos", helper.normalizeLandingTab("invalid"))
        assertEquals("albums", helper.normalizeLandingTab("Albums"))
        assertEquals("timeline", helper.normalizeLandingTab(" timeline "))
        assertEquals("settings", helper.normalizeLandingTab("SETTINGS"))
    }

    @Test
    fun localeHelper_switchesEnglishHindiSystemEnglishWithoutStaleDefault() {
        val helper = com.arisu.gallery.core.common.AppLocaleHelper
        val originalDefault = java.util.Locale.getDefault()
        try {
            val deviceSystem = java.util.Locale.forLanguageTag("en-IN")
            val frenchSystem = java.util.Locale.forLanguageTag("fr-FR")

            // English -> Hindi -> System -> English sequence
            val enLocale = helper.resolveLocale("en", deviceSystem)
            assertEquals("en", enLocale.language)
            java.util.Locale.setDefault(enLocale)

            val hiLocale = helper.resolveLocale("hi", deviceSystem)
            assertEquals("hi", hiLocale.language)
            java.util.Locale.setDefault(hiLocale)

            // Even with JVM default polluted to Hindi, "system" must return true device locale
            val backToSystem = helper.resolveLocale("system", deviceSystem)
            assertEquals(deviceSystem, backToSystem)
            java.util.Locale.setDefault(backToSystem)
            assertEquals("en", java.util.Locale.getDefault().language)
            assertEquals("IN", java.util.Locale.getDefault().country)

            // Verify non-English device locale is also preserved when returning to "system"
            java.util.Locale.setDefault(hiLocale)
            assertEquals(frenchSystem, helper.resolveLocale("system", frenchSystem))

            val backToEn = helper.resolveLocale("en", deviceSystem)
            assertEquals("en", backToEn.language)
        } finally {
            java.util.Locale.setDefault(originalDefault)
        }
    }

    @Test
    fun bootSync_resolvesImportedAndBackwardCompatibleSettings() {
        val helper = com.arisu.gallery.core.common.AppLocaleHelper

        // Full v2 import overrides both values
        assertEquals(
            "hi" to "timeline",
            helper.resolveBootSyncValues(
                importedLanguage = "hi",
                importedLandingTab = "timeline",
                existingLanguage = "en",
                existingLandingTab = "photos"
            )
        )

        // Legacy v1 import omitting both fields preserves existing DataStore values
        assertEquals(
            "hi" to "albums",
            helper.resolveBootSyncValues(
                importedLanguage = null,
                importedLandingTab = null,
                existingLanguage = "hi",
                existingLandingTab = "albums"
            )
        )

        // Partial import updates only provided field and preserves the other
        assertEquals(
            "en" to "settings",
            helper.resolveBootSyncValues(
                importedLanguage = "en",
                importedLandingTab = null,
                existingLanguage = "hi",
                existingLandingTab = "settings"
            )
        )

        // Unsupported values normalize safely instead of causing DataStore/SharedPrefs drift
        assertEquals(
            "system" to "photos",
            helper.resolveBootSyncValues(
                importedLanguage = "xx-unsupported",
                importedLandingTab = "discover_removed",
                existingLanguage = "hi",
                existingLandingTab = "albums"
            )
        )
    }

    @Test
    fun permissionHelper_requestsCorrectPermissionsForApi26Through37() {
        val helper = com.arisu.gallery.core.common.PermissionHelper

        val api26 = helper.requiredMediaPermissionsForSdk(26).toSet()
        assertEquals(
            setOf(
                android.Manifest.permission.READ_EXTERNAL_STORAGE,
                android.Manifest.permission.WRITE_EXTERNAL_STORAGE
            ),
            api26
        )

        val api29 = helper.requiredMediaPermissionsForSdk(29).toSet()
        assertEquals(setOf(android.Manifest.permission.READ_EXTERNAL_STORAGE), api29)

        val api33 = helper.requiredMediaPermissionsForSdk(33).toSet()
        assertEquals(
            setOf(
                android.Manifest.permission.READ_MEDIA_IMAGES,
                android.Manifest.permission.READ_MEDIA_VIDEO
            ),
            api33
        )

        listOf(34, 35, 36, 37).forEach { sdk ->
            val perms = helper.requiredMediaPermissionsForSdk(sdk).toSet()
            assertEquals(
                "API $sdk should request images, video & selected visual access",
                setOf(
                    android.Manifest.permission.READ_MEDIA_IMAGES,
                    android.Manifest.permission.READ_MEDIA_VIDEO,
                    android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
                ),
                perms
            )
        }
    }

    @Test
    fun permissionHelper_resolvesFullPartialAndNoneAccessLevels() {
        val helper = com.arisu.gallery.core.common.PermissionHelper

        // Android 14–17 partial access (Selected Photos)
        assertEquals(
            com.arisu.gallery.core.common.MediaAccessLevel.PARTIAL,
            helper.resolveAccessLevel(37, imagesGranted = false, videosGranted = false, partialGranted = true, legacyReadGranted = false)
        )
        assertEquals(
            com.arisu.gallery.core.common.MediaAccessLevel.PARTIAL,
            helper.resolveAccessLevel(35, imagesGranted = true, videosGranted = false, partialGranted = false, legacyReadGranted = false)
        )
        assertEquals(
            com.arisu.gallery.core.common.MediaAccessLevel.FULL,
            helper.resolveAccessLevel(37, imagesGranted = true, videosGranted = true, partialGranted = false, legacyReadGranted = false)
        )
        assertEquals(
            com.arisu.gallery.core.common.MediaAccessLevel.NONE,
            helper.resolveAccessLevel(37, imagesGranted = false, videosGranted = false, partialGranted = false, legacyReadGranted = false)
        )

        // Android 13 (no READ_MEDIA_VISUAL_USER_SELECTED)
        assertEquals(
            com.arisu.gallery.core.common.MediaAccessLevel.NONE,
            helper.resolveAccessLevel(33, imagesGranted = false, videosGranted = false, partialGranted = true, legacyReadGranted = false)
        )
        assertEquals(
            com.arisu.gallery.core.common.MediaAccessLevel.FULL,
            helper.resolveAccessLevel(33, imagesGranted = true, videosGranted = true, partialGranted = false, legacyReadGranted = false)
        )

        // Android 12 and below
        assertEquals(
            com.arisu.gallery.core.common.MediaAccessLevel.FULL,
            helper.resolveAccessLevel(32, imagesGranted = false, videosGranted = false, partialGranted = false, legacyReadGranted = true)
        )
        assertEquals(
            com.arisu.gallery.core.common.MediaAccessLevel.NONE,
            helper.resolveAccessLevel(32, imagesGranted = false, videosGranted = false, partialGranted = false, legacyReadGranted = false)
        )
    }

    @Test
    fun pinManager_validatesPinFormatProperly() {
        val pin = com.arisu.gallery.core.security.PinManager.Companion
        assertTrue(pin.isValidPinFormat("1234"))
        assertTrue(pin.isValidPinFormat("98765432"))
        assertFalse(pin.isValidPinFormat(""))
        assertFalse(pin.isValidPinFormat("123"))
        assertFalse(pin.isValidPinFormat("123456789"))
        assertFalse(pin.isValidPinFormat("12a4"))
        assertFalse(pin.isValidPinFormat("12 4"))
    }

    @Test
    fun cacheManager_rejectsPathsOutsideCacheDirectory() {
        val root = java.nio.file.Files.createTempDirectory("gallery_cache_test").toFile()
        try {
            val cacheDir = java.io.File(root, "cache").apply { mkdirs() }
            val siblingCache = java.io.File(root, "cache2").apply { mkdirs() }
            val filesDir = java.io.File(root, "files").apply { mkdirs() }
            val vaultDir = java.io.File(filesDir, "private_vault").apply { mkdirs() }
            val validThumb = java.io.File(cacheDir, "coil_thumb_cache")
            val validTemp = java.io.File(cacheDir, "vault_preview/preview_1.jpg")
            val traversal = java.io.File(cacheDir, "../files/private_vault/secret.gvl")

            assertTrue(com.arisu.gallery.core.common.CacheManager.isSafeCacheChild(cacheDir, validThumb))
            assertTrue(com.arisu.gallery.core.common.CacheManager.isSafeCacheChild(cacheDir, validTemp))
            assertFalse(com.arisu.gallery.core.common.CacheManager.isSafeCacheChild(cacheDir, cacheDir))
            assertFalse(com.arisu.gallery.core.common.CacheManager.isSafeCacheChild(cacheDir, siblingCache))
            assertFalse(com.arisu.gallery.core.common.CacheManager.isSafeCacheChild(cacheDir, filesDir))
            assertFalse(com.arisu.gallery.core.common.CacheManager.isSafeCacheChild(cacheDir, vaultDir))
            assertFalse(com.arisu.gallery.core.common.CacheManager.isSafeCacheChild(cacheDir, traversal))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun largeLibrary_sortsAndGroups5000ItemsFast() {
        val baseMs = 1_767_000_000_000L
        val largeList = List(5_000) { idx ->
            fakeMedia(
                id = idx.toLong(),
                name = "IMG_${idx.toString().padStart(5, '0')}.jpg",
                dateMs = baseMs - (idx * 3_600_000L),
                sizeBytes = (idx % 10 + 1) * 1024L * 1024L,
                isVideo = idx % 15 == 0
            )
        }
        val startMs = System.currentTimeMillis()
        val sorted = DateGrouping.sortMedia(largeList, MediaSortOrder.DATE_DESC)
        val groups = DateGrouping.groupByDate(sorted, nowMillis = baseMs)
        val elapsedMs = System.currentTimeMillis() - startMs

        assertEquals(5_000, sorted.size)
        assertTrue(groups.size > 100)
        assertTrue("Expected < 2000ms for 5000 items, took ${elapsedMs}ms", elapsedMs < 2_000L)
    }

    private fun fakeMedia(
        id: Long,
        name: String,
        dateMs: Long,
        sizeBytes: Long = 1024L,
        relPath: String = "DCIM/Camera/",
        isVideo: Boolean = false
    ) = MediaItem(
        id = id,
        uriString = "content://media/external/${if (isVideo) "video" else "images"}/media/$id",
        displayName = name,
        mimeType = if (isVideo) "video/mp4" else "image/jpeg",
        sizeBytes = sizeBytes,
        dateAddedSeconds = dateMs / 1000L,
        dateModifiedSeconds = dateMs / 1000L,
        dateTakenMillis = dateMs,
        width = 1920,
        height = 1080,
        bucketId = "1",
        bucketName = "Camera",
        relativePath = relPath,
        isVideo = isVideo
    )
}
