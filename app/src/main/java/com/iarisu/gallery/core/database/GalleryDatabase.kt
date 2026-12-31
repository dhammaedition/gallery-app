package com.iarisu.gallery.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FavouriteEntity::class,
        AlbumPreferenceEntity::class,
        CustomAlbumEntity::class,
        CustomAlbumMediaEntity::class,
        RecentlyViewedEntity::class,
        VideoPlaybackEntity::class,
        VaultItemEntity::class,
        MediaHashEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class GalleryDatabase : RoomDatabase() {
    abstract fun favouriteDao(): FavouriteDao
    abstract fun albumPreferenceDao(): AlbumPreferenceDao
    abstract fun customAlbumDao(): CustomAlbumDao
    abstract fun recentlyViewedDao(): RecentlyViewedDao
    abstract fun videoPlaybackDao(): VideoPlaybackDao
    abstract fun vaultDao(): VaultDao
    abstract fun mediaHashDao(): MediaHashDao

    companion object {
        @Volatile
        private var INSTANCE: GalleryDatabase? = null

        fun getInstance(context: Context): GalleryDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GalleryDatabase::class.java,
                    "gallery.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
