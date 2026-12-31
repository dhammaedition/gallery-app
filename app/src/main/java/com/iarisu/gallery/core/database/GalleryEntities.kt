package com.iarisu.gallery.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "favourites")
data class FavouriteEntity(
    @PrimaryKey val mediaId: Long,
    val addedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "album_preferences")
data class AlbumPreferenceEntity(
    @PrimaryKey val bucketId: String,
    val customName: String? = null,
    val customCoverUri: String? = null,
    val isFavourite: Boolean = false,
    val isHidden: Boolean = false
)

@Entity(tableName = "custom_albums")
data class CustomAlbumEntity(
    @PrimaryKey val albumId: String,
    val name: String,
    val coverUri: String? = null,
    val isFavourite: Boolean = false,
    val isHidden: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "custom_album_media",
    primaryKeys = ["albumId", "mediaId"],
    foreignKeys = [
        ForeignKey(
            entity = CustomAlbumEntity::class,
            parentColumns = ["albumId"],
            childColumns = ["albumId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("albumId"), Index("mediaId")]
)
data class CustomAlbumMediaEntity(
    val albumId: String,
    val mediaId: Long,
    val addedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "recently_viewed")
data class RecentlyViewedEntity(
    @PrimaryKey val mediaId: Long,
    val viewedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "video_playback")
data class VideoPlaybackEntity(
    @PrimaryKey val mediaId: Long,
    val positionMillis: Long,
    val durationMillis: Long,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "vault_items")
data class VaultItemEntity(
    @PrimaryKey val id: String,
    val originalName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val isVideo: Boolean,
    val durationMillis: Long,
    val width: Int,
    val height: Int,
    val encryptedFileName: String,
    val thumbnailFileName: String?,
    val dateAddedMillis: Long
)

@Entity(tableName = "media_hashes")
data class MediaHashEntity(
    @PrimaryKey val mediaId: Long,
    val dHash: Long,
    val sizeBytes: Long,
    val dateModifiedSeconds: Long,
    val computedAtMillis: Long = System.currentTimeMillis()
)
