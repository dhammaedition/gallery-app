package com.arisu.gallery.ui.discover

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Colorize
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Portrait
import androidx.compose.material.icons.outlined.Screenshot
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.arisu.gallery.core.common.FormatUtils
import com.arisu.gallery.core.theme.LiquidGlass.glassPanel
import com.arisu.gallery.data.model.DiscoverCategorySummary
import com.arisu.gallery.data.model.DiscoverCategoryType
import com.arisu.gallery.ui.components.PermissionRequestScreen

@Composable
fun DiscoverScreen(
    viewModel: DiscoverViewModel,
    onRequestPermissions: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCategory: (DiscoverCategoryType) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenDuplicates: () -> Unit,
    onOpenStorageAnalyzer: () -> Unit,
    onOpenImageTools: () -> Unit,
    onOpenCollageMaker: () -> Unit,
    onOpenColorPicker: () -> Unit,
    onOpenTrash: () -> Unit,
    modifier: Modifier = Modifier
) {
    val categories by viewModel.categories.collectAsState()
    val hasPermission by viewModel.hasPermission.collectAsState()
    val permissionResolved by viewModel.permissionResolved.collectAsState()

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

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Column {
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.arisu.gallery.R.string.discover_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Organized collections & offline tools",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Search bar trigger
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassPanel(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenSearch)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Search photos, folders, dates…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Categories 2-column grid
            item {
                SectionTitle("Collections")
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    categories.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { cat ->
                                CategoryCard(
                                    summary = cat,
                                    onClick = { onOpenCategory(cat.type) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Storage & Cleanup
            item {
                Spacer(Modifier.height(4.dp))
                SectionTitle("Organization & Cleanup")
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassPanel(RoundedCornerShape(20.dp))
                ) {
                    Column {
                        ToolRow(
                            icon = Icons.Outlined.CalendarMonth,
                            title = androidx.compose.ui.res.stringResource(com.arisu.gallery.R.string.calendar_title),
                            subtitle = "Browse memories month by month",
                            onClick = onOpenCalendar
                        )
                        ToolRow(
                            icon = Icons.Outlined.FileCopy,
                            title = androidx.compose.ui.res.stringResource(com.arisu.gallery.R.string.duplicates_title),
                            subtitle = "Find similar or duplicate photos offline",
                            onClick = onOpenDuplicates
                        )
                        ToolRow(
                            icon = Icons.Outlined.DataUsage,
                            title = androidx.compose.ui.res.stringResource(com.arisu.gallery.R.string.storage_title),
                            subtitle = "Breakdown of photos, videos & albums",
                            onClick = onOpenStorageAnalyzer
                        )
                        ToolRow(
                            icon = Icons.Outlined.DeleteOutline,
                            title = androidx.compose.ui.res.stringResource(com.arisu.gallery.R.string.trash_title),
                            subtitle = "Restore or permanently delete trashed items",
                            onClick = onOpenTrash,
                            showDivider = false
                        )
                    }
                }
            }

            // Creative Utilities
            item {
                Spacer(Modifier.height(4.dp))
                SectionTitle("Editing & Privacy Tools")
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassPanel(RoundedCornerShape(20.dp))
                ) {
                    Column {
                        ToolRow(
                            icon = Icons.Outlined.Compress,
                            title = androidx.compose.ui.res.stringResource(com.arisu.gallery.R.string.tools_title),
                            subtitle = "Save smaller or metadata-free copies safely",
                            onClick = onOpenImageTools
                        )
                        ToolRow(
                            icon = Icons.Outlined.GridOn,
                            title = androidx.compose.ui.res.stringResource(com.arisu.gallery.R.string.collage_title),
                            subtitle = "Combine 2–4 photos into clean rounded layouts",
                            onClick = onOpenCollageMaker
                        )
                        ToolRow(
                            icon = Icons.Outlined.Colorize,
                            title = androidx.compose.ui.res.stringResource(com.arisu.gallery.R.string.color_picker_title),
                            subtitle = "Sample HEX, RGB & HSL values from any photo",
                            onClick = onOpenColorPicker,
                            showDivider = false
                        )
                    }
                }
            }

            // Offline badge
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassPanel(RoundedCornerShape(16.dp), elevated = true)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "All folder grouping, duplicate checks, and photo editing run offline on your device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
private fun CategoryCard(
    summary: DiscoverCategorySummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val icon = when (summary.type) {
        DiscoverCategoryType.CAMERA -> Icons.Outlined.PhotoCamera
        DiscoverCategoryType.SCREENSHOTS -> Icons.Outlined.Screenshot
        DiscoverCategoryType.DOWNLOADS -> Icons.Outlined.Download
        DiscoverCategoryType.SELFIES -> Icons.Outlined.Portrait
        DiscoverCategoryType.DOCUMENTS -> Icons.Outlined.Description
        DiscoverCategoryType.VIDEOS -> Icons.Outlined.Videocam
        DiscoverCategoryType.LARGE_FILES -> Icons.Outlined.Storage
        DiscoverCategoryType.RECENTLY_ADDED -> Icons.Outlined.NewReleases
        DiscoverCategoryType.RECENTLY_VIEWED -> Icons.Outlined.History
        DiscoverCategoryType.FAVOURITES -> Icons.Outlined.FavoriteBorder
    }

    Box(
        modifier = modifier
            .height(104.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
    ) {
        if (summary.coverUri != null) {
            AsyncImage(
                model = summary.coverUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.25f),
                                Color.Black.copy(alpha = 0.78f)
                            )
                        )
                    )
            )
        }

        val contentColor = if (summary.coverUri != null) Color.White else MaterialTheme.colorScheme.onSurface
        val subColor = if (summary.coverUri != null) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant

        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (summary.coverUri != null) Color.White else MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
                .size(20.dp)
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
        ) {
            Text(
                text = summary.type.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (summary.type == DiscoverCategoryType.LARGE_FILES && summary.count > 0) {
                    "${summary.count} • ${FormatUtils.formatBytes(summary.totalSizeBytes)}"
                } else {
                    "${summary.count} items"
                },
                style = MaterialTheme.typography.bodySmall,
                color = subColor
            )
        }
    }
}

@Composable
private fun ToolRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    showDivider: Boolean = true
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                shape = CircleShape,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (showDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 70.dp, end = 16.dp)
                    .height(0.6.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        }
    }
}
