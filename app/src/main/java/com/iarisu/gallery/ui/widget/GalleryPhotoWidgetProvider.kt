package com.iarisu.gallery.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.View
import android.widget.RemoteViews
import com.iarisu.gallery.MainActivity
import com.iarisu.gallery.R
import com.iarisu.gallery.core.common.PermissionHelper
import com.iarisu.gallery.core.media.MediaStoreRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Offline home screen widget displaying a recent or random photo from the device gallery.
 */
class GalleryPhotoWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_REFRESH = "com.iarisu.gallery.ACTION_REFRESH_WIDGET"
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateAllWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, GalleryPhotoWidgetProvider::class.java)
            )
            updateAllWidgets(context, manager, ids)
        }
    }

    private fun updateAllWidgets(
        context: Context,
        manager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val chosenBitmapAndName: Pair<Bitmap, String>? =
                    if (PermissionHelper.hasAnyMediaAccess(context)) {
                        runCatching {
                            val items = MediaStoreRepository(context).queryAllMedia()
                                .filter { !it.isVideo }
                            val chosen = items.randomOrNull() ?: return@runCatching null
                            val bmp = decodeScaledBitmap(context, chosen.uri, 360)
                            if (bmp != null) bmp to chosen.bucketName else null
                        }.getOrNull()
                    } else null

                val openAppIntent = PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val refreshIntent = PendingIntent.getBroadcast(
                    context,
                    1,
                    Intent(context, GalleryPhotoWidgetProvider::class.java).apply {
                        action = ACTION_REFRESH
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                for (widgetId in appWidgetIds) {
                    val views = RemoteViews(context.packageName, R.layout.widget_gallery_photo)
                    views.setOnClickPendingIntent(R.id.widget_root, openAppIntent)
                    views.setOnClickPendingIntent(R.id.widget_refresh, refreshIntent)

                    if (chosenBitmapAndName != null) {
                        views.setImageViewBitmap(R.id.widget_image, chosenBitmapAndName.first)
                        views.setTextViewText(R.id.widget_label, chosenBitmapAndName.second)
                        views.setViewVisibility(R.id.widget_empty_container, View.GONE)
                        views.setViewVisibility(R.id.widget_overlay, View.VISIBLE)
                    } else {
                        views.setViewVisibility(R.id.widget_empty_container, View.VISIBLE)
                        views.setViewVisibility(R.id.widget_overlay, View.GONE)
                    }
                    manager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun decodeScaledBitmap(context: Context, uri: android.net.Uri, maxPx: Int): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxPx) {
                sample *= 2
            }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(
                    it,
                    null,
                    BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                )
            }
        }.getOrNull()
    }
}
