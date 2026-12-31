package com.iarisu.gallery

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import com.iarisu.gallery.core.common.PermissionHelper
import com.iarisu.gallery.core.theme.AccentColorOption
import com.iarisu.gallery.core.theme.GalleryTheme
import com.iarisu.gallery.core.theme.ThemeModeOption
import com.iarisu.gallery.data.model.AppSettings
import com.iarisu.gallery.data.model.MediaItem
import com.iarisu.gallery.ui.navigation.GalleryNavHost
import com.iarisu.gallery.ui.viewer.ViewerSession

class MainActivity : FragmentActivity() {

    private val externalOpenTrigger = mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as GalleryApplication
        handleViewIntent(intent)

        setContent {
            val settings by app.preferences.settingsFlow.collectAsState(initial = AppSettings())

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                app.galleryRepository.onPermissionsChanged()
            }

            // Refresh permissions status on initial launch
            LaunchedEffect(Unit) {
                app.galleryRepository.onPermissionsChanged()
            }

            GalleryTheme(
                themeMode = ThemeModeOption.fromKey(settings.themeMode),
                accentOption = AccentColorOption.fromKey(settings.accentColor),
                animationsEnabled = settings.animationsEnabled,
                hapticsEnabled = settings.hapticsEnabled
            ) {
                GalleryNavHost(
                    app = app,
                    externalViewTrigger = externalOpenTrigger.value,
                    onRequestPermissions = {
                        permissionLauncher.launch(PermissionHelper.requiredMediaPermissions())
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleViewIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        (application as? GalleryApplication)?.galleryRepository?.onPermissionsChanged()
    }

    private fun handleViewIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val dataUri: Uri = intent.data ?: return
        val mime = intent.type
            ?: contentResolver.getType(dataUri)
            ?: "image/*"
        val isVideo = mime.startsWith("video/")
        val name = dataUri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Media" } ?: "Media"
        val nowSec = System.currentTimeMillis() / 1000L
        val externalItem = MediaItem(
            id = dataUri.hashCode().toLong(),
            uriString = dataUri.toString(),
            displayName = name,
            mimeType = mime,
            sizeBytes = 0L,
            dateAddedSeconds = nowSec,
            dateModifiedSeconds = nowSec,
            dateTakenMillis = nowSec * 1000L,
            width = 0,
            height = 0,
            bucketId = "external",
            bucketName = "External",
            relativePath = "",
            isVideo = isVideo
        )
        ViewerSession.open(externalItem, listOf(externalItem))
        externalOpenTrigger.value += 1
    }
}
