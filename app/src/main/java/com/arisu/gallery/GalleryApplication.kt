package com.arisu.gallery

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.arisu.gallery.core.database.GalleryDatabase
import com.arisu.gallery.core.datastore.AppPreferencesDataStore
import com.arisu.gallery.core.media.MediaStoreRepository
import com.arisu.gallery.core.security.PinManager
import com.arisu.gallery.core.security.VaultCryptoManager
import com.arisu.gallery.core.work.MediaIndexWorker
import com.arisu.gallery.data.repository.GalleryRepository
import com.arisu.gallery.data.repository.VaultRepository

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
