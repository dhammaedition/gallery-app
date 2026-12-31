package com.arisu.gallery.core.common

import androidx.compose.runtime.Immutable
import com.arisu.gallery.data.model.MediaDateGroup
import com.arisu.gallery.data.model.MediaItem
import com.arisu.gallery.data.model.MediaSortOrder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Immutable
data class TimelineMonthSection(
    val monthKey: String,
    val monthLabel: String,
    val totalCount: Int,
    val days: List<MediaDateGroup>
)

object DateGrouping {

    fun sortMedia(items: List<MediaItem>, sortOrder: MediaSortOrder): List<MediaItem> = when (sortOrder) {
        MediaSortOrder.DATE_DESC -> items.sortedByDescending { it.effectiveDateMillis }
        MediaSortOrder.DATE_ASC -> items.sortedBy { it.effectiveDateMillis }
        MediaSortOrder.MODIFIED_DESC -> items.sortedByDescending { it.dateModifiedSeconds }
        MediaSortOrder.NAME_ASC -> items.sortedBy { it.displayName.lowercase(Locale.ROOT) }
        MediaSortOrder.NAME_DESC -> items.sortedByDescending { it.displayName.lowercase(Locale.ROOT) }
        MediaSortOrder.SIZE_DESC -> items.sortedByDescending { it.sizeBytes }
        MediaSortOrder.SIZE_ASC -> items.sortedBy { it.sizeBytes }
    }

    fun groupByDate(
        items: List<MediaItem>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<MediaDateGroup> {
        if (items.isEmpty()) return emptyList()

        val keyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val sameYearFormat = SimpleDateFormat("EEE, d MMM", Locale.getDefault())
        val otherYearFormat = SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault())

        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val todayKey = keyFormat.format(nowCal.time)
        val currentYear = nowCal.get(Calendar.YEAR)

        val yesterdayCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -1)
        }
        val yesterdayKey = keyFormat.format(yesterdayCal.time)

        val grouped = LinkedHashMap<String, MutableList<MediaItem>>()
        val labelMap = HashMap<String, String>()

        for (item in items) {
            val rawMs = item.effectiveDateMillis
            if (rawMs <= 0L) {
                val unknownKey = "unknown"
                labelMap.putIfAbsent(unknownKey, "Unknown Date")
                grouped.getOrPut(unknownKey) { mutableListOf() }.add(item)
                continue
            }
            val date = Date(rawMs)
            val key = keyFormat.format(date)
            if (!labelMap.containsKey(key)) {
                val itemCal = Calendar.getInstance().apply { time = date }
                val label = when (key) {
                    todayKey -> "Today"
                    yesterdayKey -> "Yesterday"
                    else -> if (itemCal.get(Calendar.YEAR) == currentYear) {
                        sameYearFormat.format(date)
                    } else {
                        otherYearFormat.format(date)
                    }
                }
                labelMap[key] = label
            }
            grouped.getOrPut(key) { mutableListOf() }.add(item)
        }

        return grouped.entries.map { (key, list) ->
            MediaDateGroup(
                dateKey = key,
                title = labelMap[key] ?: key,
                items = list
            )
        }
    }

    /**
     * Groups chronologically ordered media by Month+Year and nested Day sections.
     * Items with missing/invalid timestamps (<= 0) are placed under "Unknown Date"
     * instead of inventing dates.
     */
    fun groupByMonthAndDay(
        items: List<MediaItem>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<TimelineMonthSection> {
        if (items.isEmpty()) return emptyList()

        val sorted = items.sortedByDescending { it.effectiveDateMillis }
        val monthKeyFmt = SimpleDateFormat("yyyy-MM", Locale.US)
        val monthLabelFmt = SimpleDateFormat("MMMM yyyy", Locale.getDefault())

        val buckets = LinkedHashMap<String, Pair<String, MutableList<MediaItem>>>()
        for (item in sorted) {
            val ms = item.effectiveDateMillis
            val (key, label) = if (ms <= 0L) {
                "unknown" to "Unknown Date"
            } else {
                val d = Date(ms)
                monthKeyFmt.format(d) to monthLabelFmt.format(d)
            }
            val entry = buckets.getOrPut(key) { label to mutableListOf() }
            entry.second.add(item)
        }

        return buckets.entries.map { (monthKey, pair) ->
            TimelineMonthSection(
                monthKey = monthKey,
                monthLabel = pair.first,
                totalCount = pair.second.size,
                days = groupByDate(pair.second, nowMillis = nowMillis)
            )
        }
    }
}
