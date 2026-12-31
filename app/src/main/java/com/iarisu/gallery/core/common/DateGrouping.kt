package com.iarisu.gallery.core.common

import com.iarisu.gallery.data.model.MediaDateGroup
import com.iarisu.gallery.data.model.MediaItem
import com.iarisu.gallery.data.model.MediaSortOrder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateGrouping {

    fun sortMedia(items: List<MediaItem>, sortOrder: MediaSortOrder): List<MediaItem> = when (sortOrder) {
        MediaSortOrder.DATE_DESC -> items.sortedByDescending { it.effectiveDateMillis }
        MediaSortOrder.DATE_ASC -> items.sortedBy { it.effectiveDateMillis }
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
            val date = Date(item.effectiveDateMillis)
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
}
