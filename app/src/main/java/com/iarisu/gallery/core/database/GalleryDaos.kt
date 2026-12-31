package com.iarisu.gallery.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface FavouriteDao {
    @Query("SELECT mediaId FROM favourites ORDER BY addedAtMillis DESC")
    fun observeFavouriteIds(): Flow<List<Long>>

    @Query("SELECT EXISTS(SELECT 1 FROM favourites WHERE mediaId = :mediaId)")
    suspend fun isFavourite(mediaId: Long): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: FavouriteEntity)

    @Query("DELETE FROM favourites WHERE mediaId = :mediaId")
    suspend fun delete(mediaId: Long)

    @Query("DELETE FROM favourites WHERE mediaId IN (:mediaIds)")
    suspend fun deleteMany(mediaIds: List<Long>)
}

@Dao
interface AlbumPreferenceDao {
    @Query("SELECT * FROM album_preferences")
    fun observeAll(): Flow<List<AlbumPreferenceEntity>>

    @Query("SELECT * FROM album_preferences WHERE bucketId = :bucketId")
    suspend fun get(bucketId: String): AlbumPreferenceEntity?

    @Upsert
    suspend fun upsert(entity: AlbumPreferenceEntity)

    @Query("UPDATE album_preferences SET isHidden = :hidden WHERE bucketId = :bucketId")
    suspend fun setHidden(bucketId: String, hidden: Boolean)

    @Query("DELETE FROM album_preferences WHERE bucketId = :bucketId")
    suspend fun delete(bucketId: String)
}

@Dao
interface CustomAlbumDao {
    @Query("SELECT * FROM custom_albums ORDER BY createdAtMillis DESC")
    fun observeAllAlbums(): Flow<List<CustomAlbumEntity>>

    @Query("SELECT * FROM custom_albums WHERE albumId = :albumId")
    suspend fun getAlbum(albumId: String): CustomAlbumEntity?

    @Upsert
    suspend fun upsertAlbum(album: CustomAlbumEntity)

    @Query("DELETE FROM custom_albums WHERE albumId = :albumId")
    suspend fun deleteAlbum(albumId: String)

    @Query("SELECT * FROM custom_album_media")
    fun observeAllMappings(): Flow<List<CustomAlbumMediaEntity>>

    @Query("SELECT mediaId FROM custom_album_media WHERE albumId = :albumId ORDER BY addedAtMillis DESC")
    fun observeMediaIdsForAlbum(albumId: String): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addMediaToAlbum(mapping: List<CustomAlbumMediaEntity>)

    @Query("DELETE FROM custom_album_media WHERE albumId = :albumId AND mediaId IN (:mediaIds)")
    suspend fun removeMediaFromAlbum(albumId: String, mediaIds: List<Long>)
}

@Dao
interface RecentlyViewedDao {
    @Query("SELECT mediaId FROM recently_viewed ORDER BY viewedAtMillis DESC LIMIT :limit")
    fun observeRecentIds(limit: Int = 60): Flow<List<Long>>

    @Upsert
    suspend fun upsert(entity: RecentlyViewedEntity)

    @Query("DELETE FROM recently_viewed")
    suspend fun clear()
}

@Dao
interface VideoPlaybackDao {
    @Query("SELECT positionMillis FROM video_playback WHERE mediaId = :mediaId")
    suspend fun getPosition(mediaId: Long): Long?

    @Upsert
    suspend fun upsert(entity: VideoPlaybackEntity)

    @Query("DELETE FROM video_playback WHERE mediaId = :mediaId")
    suspend fun clear(mediaId: Long)
}

@Dao
interface VaultDao {
    @Query("SELECT * FROM vault_items ORDER BY dateAddedMillis DESC")
    fun observeAll(): Flow<List<VaultItemEntity>>

    @Query("SELECT * FROM vault_items WHERE id = :id")
    suspend fun getById(id: String): VaultItemEntity?

    @Query("SELECT COUNT(*) FROM vault_items")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: VaultItemEntity)

    @Query("DELETE FROM vault_items WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface MediaHashDao {
    @Query("SELECT * FROM media_hashes")
    suspend fun getAll(): List<MediaHashEntity>

    @Query("SELECT mediaId FROM media_hashes")
    suspend fun getAllIds(): List<Long>

    @Upsert
    suspend fun upsertAll(hashes: List<MediaHashEntity>)

    @Query("DELETE FROM media_hashes WHERE mediaId IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM media_hashes")
    suspend fun clear()
}
