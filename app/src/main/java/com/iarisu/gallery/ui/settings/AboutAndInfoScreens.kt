package com.iarisu.gallery.ui.settings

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iarisu.gallery.BuildConfig
import com.iarisu.gallery.R

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onOpenLicenses: () -> Unit
) {
    var dialogContent by remember { mutableStateOf<Pair<String, String>?>(null) }

    dialogContent?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { dialogContent = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(title, style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = { dialogContent = null }) { Text("Close") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("About", style = MaterialTheme.typography.titleLarge)
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            // App Identity Hero Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoLibrary,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.tagline),
                            style = MaterialTheme.typography.labelMedium,
                            letterSpacing = 1.4.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Developer Profile Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.developer_name),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = stringResource(R.string.developer_designation),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.developer_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Application Details
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        AboutItemRow(
                            icon = Icons.Outlined.NewReleases,
                            title = "What's New",
                            subtitle = "Initial v1.0.0 offline release highlights",
                            onClick = {
                                dialogContent = "What's New — v${BuildConfig.VERSION_NAME}" to
                                    "• AMOLED Dark, Light, and System themes with 6 custom accents\n" +
                                    "• Date-grouped Photos grid with pinch-to-zoom columns\n" +
                                    "• Automatic device albums & custom albums\n" +
                                    "• Immersive Photo Viewer & Media3 ExoPlayer Video Player\n" +
                                    "• Built-in Photo Editor with crop, filters, draw & text\n" +
                                    "• Hardware-backed AES-256-GCM Private Vault\n" +
                                    "• Duplicate detection, EXIF viewer, Storage Analyser & Collage Maker"
                            }
                        )
                        AboutItemRow(
                            icon = Icons.Outlined.Apps,
                            title = "Application Features",
                            subtitle = "Complete offline photo & video management suite",
                            onClick = {
                                dialogContent = "Application Features" to
                                    "Gallery is built completely offline-first in Kotlin & Jetpack Compose. It requires zero internet permission, no account, no cloud services, and no advertising SDKs. Every photograph, edit, duplicate hash, and encrypted vault file stays solely on your device."
                            }
                        )
                        AboutItemRow(
                            icon = Icons.Outlined.Email,
                            title = "Contact Developer",
                            subtitle = "Configurable contact placeholder",
                            onClick = {
                                dialogContent = "Contact Developer" to
                                    "Developer: Amit Rao\nDesignation: Independent Android Developer\n\nContact details (email / website / support channel) are intentionally left unconfigured and will be added in release configuration."
                            }
                        )
                        AboutItemRow(
                            icon = Icons.Outlined.Code,
                            title = "Other Projects",
                            subtitle = "Placeholder for future releases",
                            onClick = {
                                dialogContent = "Other Projects" to
                                    "Links to other applications by Amit Rao can be configured here once published."
                            },
                            showDivider = false
                        )
                    }
                }
            }

            // Privacy, Permissions, Licences
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        AboutItemRow(
                            icon = Icons.Outlined.PrivacyTip,
                            title = "Privacy Policy",
                            subtitle = "100% offline • Zero data collection",
                            onClick = {
                                dialogContent = "Privacy Policy" to
                                    "Gallery operates strictly offline on your Android device.\n\n" +
                                    "• Zero internet access — INTERNET permission is explicitly stripped.\n" +
                                    "• Zero analytics, telemetry, crash reporting, or ad SDKs.\n" +
                                    "• Zero cloud uploads or external accounts.\n" +
                                    "• All favourites, albums, settings, duplicate hashes, and encrypted vault items are stored locally in app-private storage.\n\n" +
                                    "Full hosted policy URL can be added prior to Google Play publication."
                            }
                        )
                        AboutItemRow(
                            icon = Icons.Outlined.Security,
                            title = "Permissions & Data Usage",
                            subtitle = "Transparent scoped storage permissions",
                            onClick = {
                                dialogContent = "Permissions & Data Usage" to
                                    "• READ_MEDIA_IMAGES / READ_MEDIA_VIDEO / READ_MEDIA_VISUAL_USER_SELECTED: Display and organise your device media locally.\n" +
                                    "• ACCESS_MEDIA_LOCATION: Optional, used solely to read GPS EXIF coordinates in the photo details sheet.\n" +
                                    "• USE_BIOMETRIC: Optional biometric unlock for the Private Vault.\n" +
                                    "• SET_WALLPAPER: Apply a chosen photo as Home or Lock screen wallpaper.\n" +
                                    "• VIBRATE: Subtle haptic feedback during interactions.\n\n" +
                                    "No broad MANAGE_EXTERNAL_STORAGE or INTERNET permission is requested."
                            }
                        )
                        AboutItemRow(
                            icon = Icons.Outlined.Description,
                            title = "Third-party & Open-source Licences",
                            subtitle = "View AndroidX, Coil, Media3 & Kotlin licences",
                            onClick = onOpenLicenses,
                            showDivider = false
                        )
                    }
                }
            }

            // Footer
            item {
                Spacer(Modifier.height(6.dp))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.footer_designed),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = stringResource(R.string.footer_made_in),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.footer_copyright),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val licenses = listOf(
        "Kotlin & Kotlin Coroutines" to "Apache License 2.0 — JetBrains s.r.o.",
        "Jetpack Compose & Material 3" to "Apache License 2.0 — The Android Open Source Project",
        "AndroidX Navigation, Lifecycle, Room, DataStore" to "Apache License 2.0 — The Android Open Source Project",
        "AndroidX Media3 (ExoPlayer)" to "Apache License 2.0 — The Android Open Source Project",
        "AndroidX Biometric, WorkManager, ExifInterface" to "Apache License 2.0 — The Android Open Source Project",
        "Coil (coil-compose, coil-video)" to "Apache License 2.0 — Coil Contributors"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Open-source Licences", style = MaterialTheme.typography.titleLarge)
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(licenses.size) { index ->
                val (lib, license) = licenses[index]
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(lib, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            license,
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
private fun AboutItemRow(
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
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (showDivider) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(start = 52.dp, end = 16.dp)
            )
        }
    }
}
