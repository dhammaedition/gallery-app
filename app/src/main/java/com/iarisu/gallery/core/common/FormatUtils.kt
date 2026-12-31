package com.iarisu.gallery.core.common

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.log10
import kotlin.math.pow

object FormatUtils {
    private val sizeUnits = arrayOf("B", "KB", "MB", "GB", "TB")
    private val decimalFormat = DecimalFormat("#,##0.#")

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt()
            .coerceIn(0, sizeUnits.lastIndex)
        return "${decimalFormat.format(bytes / 1024.0.pow(digitGroups.toDouble()))} ${sizeUnits[digitGroups]}"
    }

    fun formatDuration(durationMillis: Long): String {
        if (durationMillis <= 0L) return "0:00"
        val totalSeconds = TimeUnit.MILLISECONDS.toSeconds(durationMillis)
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    fun formatDateTime(epochMillis: Long): String {
        if (epochMillis <= 0L) return "Unknown"
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        return sdf.format(Date(epochMillis))
    }

    fun formatDateShort(epochMillis: Long): String {
        if (epochMillis <= 0L) return "Unknown"
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return sdf.format(Date(epochMillis))
    }

    fun formatMonthYear(epochMillis: Long): String {
        if (epochMillis <= 0L) return "Unknown"
        val sdf = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        return sdf.format(Date(epochMillis))
    }

    fun formatTimeOnly(epochMillis: Long): String {
        if (epochMillis <= 0L) return ""
        val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
        return sdf.format(Date(epochMillis))
    }

    fun daysRemainingInTrash(expiresAtSeconds: Long): Int {
        if (expiresAtSeconds <= 0L) return 30
        val nowSeconds = System.currentTimeMillis() / 1000L
        val diff = expiresAtSeconds - nowSeconds
        return (diff / 86_400L).toInt().coerceAtLeast(0)
    }
}
