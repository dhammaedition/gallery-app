package com.iarisu.gallery

import com.iarisu.gallery.core.common.DateGrouping
import com.iarisu.gallery.core.common.FormatUtils
import com.iarisu.gallery.core.media.CropRectNorm
import com.iarisu.gallery.core.media.DuplicateDetector
import com.iarisu.gallery.core.theme.AccentColorOption
import com.iarisu.gallery.core.theme.ThemeModeOption
import com.iarisu.gallery.data.model.MediaItem
import com.iarisu.gallery.data.model.MediaSortOrder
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
