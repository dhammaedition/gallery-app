package com.iarisu.gallery

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.iarisu.gallery.core.database.GalleryDatabase
import com.iarisu.gallery.core.datastore.AppPreferencesDataStore
import com.iarisu.gallery.core.media.MediaStoreRepository
import com.iarisu.gallery.core.security.PinManager
import com.iarisu.gallery.core.security.VaultCryptoManager
import com.iarisu.gallery.core.work.MediaIndexWorker
import com.iarisu.gallery.data.repository.GalleryRepository
import com.iarisu.gallery.data.repository.VaultRepository

class GalleryApplication : Application(), ImageLoaderFactory {

    lateinit var database: GalleryDatabase
        private set
    lateinit var preferences: AppPreferencesDataStore
        private set
    lateinit var mediaStoreRepository: MediaStoreRepository
        private set
    lateinit var galleryRepository: GalleryRepository
        private set
    lateinit var vaultCryptoManager: VaultCryptoManager
        private set
    lateinit var pinManager: PinManager
        private set
    lateinit var vaultRepository: VaultRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = GalleryDatabase.getInstance(this)
        preferences = AppPreferencesDataStore(this)
        mediaStoreRepository = MediaStoreRepository(this)
        galleryRepository = GalleryRepository(this, database, mediaStoreRepository)
        vaultCryptoManager = VaultCryptoManager(this)
        pinManager = PinManager(this)
        vaultRepository = VaultRepository(this, database, vaultCryptoManager)

        // Schedule battery-conscious periodic local duplicate hashing
        runCatching { MediaIndexWorker.schedulePeriodicIndex(this) }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(VideoFrameDecoder.Factory())
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.28)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_thumb_cache"))
                    .maxSizeBytes(250L * 1024L * 1024L)
                    .build()
            }
            .crossfade(true)
            .respectCacheHeaders(false)
            .build()
    }
}
