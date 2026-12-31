package com.iarisu.gallery.core.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.iarisu.gallery.core.common.PermissionHelper
import com.iarisu.gallery.core.database.GalleryDatabase
import com.iarisu.gallery.core.media.DuplicateDetector
import com.iarisu.gallery.core.media.MediaStoreRepository
import java.util.concurrent.TimeUnit

/**
 * Battery-conscious background worker that periodically updates perceptual image hashes
 * for duplicate/similar photo detection while the device is idle and charging.
 */
class MediaIndexWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!PermissionHelper.hasAnyMediaAccess(applicationContext)) {
            return Result.success()
        }
        return runCatching {
            val db = GalleryDatabase.getInstance(applicationContext)
            val mediaRepo = MediaStoreRepository(applicationContext)
            val allMedia = mediaRepo.queryAllMedia()
            DuplicateDetector.findDuplicates(
                context = applicationContext,
                items = allMedia,
                hashDao = db.mediaHashDao()
            )
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "gallery_periodic_media_index"

        fun schedulePeriodicIndex(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .setRequiresDeviceIdle(true)
                .build()

            val request = PeriodicWorkRequestBuilder<MediaIndexWorker>(24, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
