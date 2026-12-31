package com.arisu.gallery

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import com.arisu.gallery.core.common.AppLocaleHelper
import com.arisu.gallery.core.common.PermissionHelper
import com.arisu.gallery.core.security.BiometricAuthHelper
import com.arisu.gallery.core.theme.GalleryTheme
import com.arisu.gallery.core.theme.LiquidGlass.glassPanel
import com.arisu.gallery.data.model.AppSettings
import com.arisu.gallery.data.model.MediaItem
import com.arisu.gallery.ui.navigation.GalleryNavHost
import com.arisu.gallery.ui.viewer.ViewerSession

class MainActivity : FragmentActivity() {

    private val externalOpenTrigger = mutableIntStateOf(0)

    override fun attachBaseContext(newBase: Context) {
        val lang = runCatching {
            newBase.getSharedPreferences(AppLocaleHelper.BOOT_PREFS_NAME, Context.MODE_PRIVATE)
                .getString(AppLocaleHelper.KEY_BOOT_LANGUAGE, "system")
        }.getOrNull()
        val wrapped = AppLocaleHelper.wrapContext(newBase, lang)
        super.attachBaseContext(wrapped)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as GalleryApplication
        val rawLanding = getSharedPreferences(AppLocaleHelper.BOOT_PREFS_NAME, Context.MODE_PRIVATE)
            .getString(AppLocaleHelper.KEY_BOOT_LANDING_TAB, "photos")
        val initialLanding = AppLocaleHelper.normalizeLandingTab(rawLanding)

        handleViewIntent(intent)

        setContent {
            val settings by app.preferences.settingsFlow.collectAsState(initial = AppSettings())
            var permissionPermanentlyDenied by remember { mutableStateOf(false) }
            var appUnlocked by remember { mutableStateOf(false) }
            var pinInput by remember { mutableStateOf("") }
            var lockError by remember { mutableStateOf<String?>(null) }

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { result ->
                val anyGranted = result.values.any { it }
                if (!anyGranted && result.isNotEmpty()) {
                    val canAskAgain = result.keys.any { perm ->
                        shouldShowRequestPermissionRationale(perm)
                    }
                    permissionPermanentlyDenied = !canAskAgain
                } else {
                    permissionPermanentlyDenied = false
                }
                app.galleryRepository.onPermissionsChanged()
            }

            LaunchedEffect(Unit) {
                app.galleryRepository.onPermissionsChanged()
            }

            LaunchedEffect(settings.appLanguage, settings.defaultLandingTab) {
                app.preferences.syncBootPrefsIfNeeded(settings)
            }

            val requireAppLock = settings.appLockEnabled && app.pinManager.isPinSet() && !appUnlocked

            GalleryTheme(settings = settings) {
                if (requireAppLock) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .glassPanel(RoundedCornerShape(24.dp), elevated = true)
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                "Gallery is locked",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Enter your Private Vault PIN to continue.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = pinInput,
                                onValueChange = { value ->
                                    if (value.length <= 8 && value.all { it.isDigit() }) {
                                        pinInput = value
                                        lockError = null
                                    }
                                },
                                label = { Text("PIN") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                isError = lockError != null
                            )
                            lockError?.let { msg ->
                                Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (settings.vaultBiometricEnabled && BiometricAuthHelper.canAuthenticate(this@MainActivity)) {
                                    TextButton(onClick = {
                                        BiometricAuthHelper.showPrompt(
                                            activity = this@MainActivity,
                                            title = "Unlock Gallery",
                                            subtitle = "Verify your identity to open Gallery",
                                            onSuccess = { appUnlocked = true },
                                            onError = { lockError = it }
                                        )
                                    }) {
                                        Icon(Icons.Outlined.Fingerprint, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text("Biometric")
                                    }
                                }
                                Button(onClick = {
                                    val waitSec = app.pinManager.remainingLockoutSeconds()
                                    if (waitSec > 0) {
                                        lockError = "Too many attempts. Wait ${waitSec}s."
                                    } else if (app.pinManager.verifyPin(pinInput)) {
                                        pinInput = ""
                                        lockError = null
                                        appUnlocked = true
                                    } else {
                                        lockError = "Incorrect PIN"
                                    }
                                }) {
                                    Text("Unlock")
                                }
                            }
                        }
                    }
                } else {
                    GalleryNavHost(
                        app = app,
                        initialLandingTab = initialLanding,
                        externalViewTrigger = externalOpenTrigger.intValue,
                        onRequestPermissions = {
                            val perms = PermissionHelper.requiredMediaPermissions()
                            if (permissionPermanentlyDenied && !PermissionHelper.hasAnyMediaAccess(this)) {
                                openAppSettings()
                            } else {
                                permissionLauncher.launch(perms)
                            }
                        },
                        onOpenAppSettings = ::openAppSettings,
                        isPermissionPermanentlyDenied = permissionPermanentlyDenied
                    )
                }
            }
        }
    }

    private fun openAppSettings() {
        runCatching {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", packageName, null)
            )
            startActivity(intent)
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
        externalOpenTrigger.intValue += 1
    }
}
