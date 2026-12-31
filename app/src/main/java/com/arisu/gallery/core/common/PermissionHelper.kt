package com.arisu.gallery.core.common

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

enum class MediaAccessLevel {
    NONE,
    PARTIAL,
    FULL
}

object PermissionHelper {

    fun requiredMediaPermissions(): Array<String> =
        requiredMediaPermissionsForSdk(Build.VERSION.SDK_INT)

    @android.annotation.SuppressLint("InlinedApi")
    fun requiredMediaPermissionsForSdk(sdkInt: Int): Array<String> = when {
        sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
        )
        sdkInt >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO
        )
        sdkInt >= Build.VERSION_CODES.Q -> arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE
        )
        else -> arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        )
    }

    @android.annotation.SuppressLint("InlinedApi")
    fun getMediaAccessLevel(context: Context): MediaAccessLevel =
        resolveAccessLevel(
            sdkInt = Build.VERSION.SDK_INT,
            imagesGranted = isGranted(context, Manifest.permission.READ_MEDIA_IMAGES),
            videosGranted = isGranted(context, Manifest.permission.READ_MEDIA_VIDEO),
            partialGranted = isGranted(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED),
            legacyReadGranted = isGranted(context, Manifest.permission.READ_EXTERNAL_STORAGE)
        )

    fun resolveAccessLevel(
        sdkInt: Int,
        imagesGranted: Boolean,
        videosGranted: Boolean,
        partialGranted: Boolean,
        legacyReadGranted: Boolean
    ): MediaAccessLevel = when {
        sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> when {
            imagesGranted && videosGranted -> MediaAccessLevel.FULL
            imagesGranted || videosGranted || partialGranted -> MediaAccessLevel.PARTIAL
            else -> MediaAccessLevel.NONE
        }
        sdkInt >= Build.VERSION_CODES.TIRAMISU -> when {
            imagesGranted && videosGranted -> MediaAccessLevel.FULL
            imagesGranted || videosGranted -> MediaAccessLevel.PARTIAL
            else -> MediaAccessLevel.NONE
        }
        else -> if (legacyReadGranted) MediaAccessLevel.FULL else MediaAccessLevel.NONE
    }

    fun hasAnyMediaAccess(context: Context): Boolean =
        getMediaAccessLevel(context) != MediaAccessLevel.NONE

    fun hasLocationMediaPermission(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            isGranted(context, Manifest.permission.ACCESS_MEDIA_LOCATION)
        } else {
            true
        }

    private fun isGranted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
