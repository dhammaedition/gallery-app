package com.arisu.gallery.ui.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.arisu.gallery.R
import com.arisu.gallery.core.common.DateGrouping
import com.arisu.gallery.core.theme.GalleryRadii
import com.arisu.gallery.core.theme.GallerySpacing
import com.arisu.gallery.data.model.AppSettings
import com.arisu.gallery.data.model.MediaItem
import com.arisu.gallery.data.repository.GalleryRepository
import com.arisu.gallery.ui.components.GalleryEmptyState
import com.arisu.gallery.ui.components.MediaThumbnailCell
import com.arisu.gallery.ui.components.PermissionRequestScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Dedicated Timeline tab featuring Month & Year navigation, daily photo sections,
 * jump-to-month chips/sheet, and honest handling of missing media dates ("Unknown Date").
 */
@Composable
fun TimelineScreen(
    repository: GalleryRepository,
    settings: AppSettings,
    onRequestPermissions: () -> Unit,
    onOpenMedia: (MediaItem, List<MediaItem>) -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasPermission by repository.hasPermission.collectAsState()
    val permissionResolved by repository.permissionResolved.collectAsState()
    val media by repository.visibleMediaFlow.collectAsState(initial = emptyList())
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()

    var showJumpSheet by remember { mutableStateOf(false) }

    val monthSections = remember(media) {
        DateGrouping.groupByMonthAndDay(media)
    }

    // Build flat item list & grid index mapping for accurate Jump-to-Month scrolling
    val (flatItems, monthStartIndexMap) = remember(monthSections) {
        val itemsList = mutableListOf<MediaItem>()
        val startMap = LinkedHashMap<String, Int>()
        var cursor = 0
        for (month in monthSections) {
            startMap[month.monthKey] = cursor
            cursor += 1 // month header row
            for (day in month.days) {
                cursor += 1 // day header row
                itemsList.addAll(day.items)
                cursor += day.items.size
            }
        }
        itemsList to startMap
    }

    fun jumpToMonth(monthKey: String) {
        val targetIndex = monthStartIndexMap[monthKey] ?: return
        scope.launch {
            gridState.animateScrollToItem(targetIndex)
        }
    }

    if (showJumpSheet) {
        ModalBottomSheet(
            onDismissRequest = { showJumpSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = GallerySpacing.xl)
                    .padding(bottom = GallerySpacing.xxxl)
            ) {
                Text(
                    text = "Jump to month",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = GallerySpacing.md)
                )
                monthSections.forEach { month ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(GalleryRadii.md))
                            .clickable {
                                showJumpSheet = false
                                jumpToMonth(month.monthKey)
                            }
                            .padding(horizontal = GallerySpacing.md, vertical = GallerySpacing.md),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = month.monthLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${month.totalCount} items",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }

    val spacing = if (settings.gridSpacingMode == "comfortable") {
        GallerySpacing.gridComfortable
    } else {
        GallerySpacing.gridCompact
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        if (!permissionResolved) {
            return@Column
        }
        if (!hasPermission) {
            PermissionRequestScreen(onGrantClick = onRequestPermissions)
            return@Column
        }

        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(start = GallerySpacing.lg, end = GallerySpacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.nav_timeline),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${monthSections.size} month(s) • ${flatItems.size} items",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (monthSections.isNotEmpty()) {
                IconButton(onClick = { showJumpSheet = true }) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = "Jump to month",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            IconButton(onClick = onOpenSearch) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = stringResource(R.string.action_search),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        if (monthSections.isEmpty()) {
            GalleryEmptyState(
                icon = Icons.Outlined.CalendarMonth,
                title = stringResource(R.string.empty_timeline_title),
                subtitle = stringResource(R.string.empty_timeline_sub)
            )
            return@Column
        }

        // Horizontal quick Jump-to-Month pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = GallerySpacing.lg, vertical = GallerySpacing.xs),
            horizontalArrangement = Arrangement.spacedBy(GallerySpacing.sm)
        ) {
            monthSections.forEach { month ->
                FilterChip(
                    selected = false,
                    onClick = { jumpToMonth(month.monthKey) },
                    label = {
                        Text(
                            text = month.monthLabel,
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    shape = RoundedCornerShape(GalleryRadii.pill),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = null
                )
            }
        }

        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(settings.gridColumns),
            contentPadding = PaddingValues(
                start = spacing,
                end = spacing,
                top = GallerySpacing.xs,
                bottom = 104.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalArrangement = Arrangement.spacedBy(spacing),
            modifier = Modifier.fillMaxSize()
        ) {
            monthSections.forEach { month ->
                item(
                    key = "month_${month.monthKey}",
                    span = { GridItemSpan(maxLineSpan) }
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = GallerySpacing.md,
                                end = GallerySpacing.md,
                                top = GallerySpacing.xl,
                                bottom = GallerySpacing.xs
                            )
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = month.monthLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${month.totalCount} items",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                month.days.forEach { day ->
                    item(
                        key = "day_${month.monthKey}_${day.dateKey}",
                        span = { GridItemSpan(maxLineSpan) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = GallerySpacing.md,
                                    end = GallerySpacing.md,
                                    top = GallerySpacing.sm,
                                    bottom = GallerySpacing.xs
                                ),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = day.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${day.items.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    items(
                        items = day.items,
                        key = { it.stableKey },
                        contentType = { if (it.isVideo) "video" else "photo" }
                    ) { item ->
                        MediaThumbnailCell(
                            item = item,
                            isSelected = false,
                            selectionMode = false,
                            showVideoDuration = settings.showVideoDuration,
                            showFileName = settings.showFileNames,
                            highQuality = settings.highQualityThumbnails,
                            cornerRadius = settings.thumbnailCornerRadiusDp.dp,
                            onClick = { onOpenMedia(item, flatItems) },
                            onLongClick = { onOpenMedia(item, flatItems) }
                        )
                    }
                }
            }
        }
    }
}
