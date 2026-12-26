package com.pixeltube.focus.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ChannelGroupDao {
    @Query("SELECT * FROM channel_groups ORDER BY sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<ChannelGroupEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ChannelGroupEntity>)

    @Query("SELECT COUNT(*) FROM channel_groups")
    suspend fun count(): Int
}

@Dao
interface SubscriptionDao {
    @Query("SELECT * FROM subscriptions WHERE isMuted = 0 ORDER BY title ASC")
    fun observeActive(): Flow<List<SubscriptionEntity>>

    @Query("SELECT * FROM subscriptions WHERE isMuted = 0")
    suspend fun getActiveOnce(): List<SubscriptionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<SubscriptionEntity>)

    @Query("SELECT COUNT(*) FROM subscriptions")
    suspend fun count(): Int
}

@Dao
interface VideoDao {
    @Query("SELECT * FROM videos ORDER BY publishedAtMillis DESC")
    fun observeAll(): Flow<List<VideoEntity>>

    @Query(
        """
        SELECT v.* FROM videos v
        LEFT JOIN subscriptions s ON v.channelId = s.channelId
        WHERE (:groupId IS NULL OR s.groupId = :groupId)
          AND (:hideShorts = 0 OR v.isShort = 0)
          AND (:unwatchedOnly = 0 OR v.isWatched = 0)
        ORDER BY v.publishedAtMillis DESC
        """
    )
    fun observeFiltered(
        groupId: String?,
        hideShorts: Boolean,
        unwatchedOnly: Boolean
    ): Flow<List<VideoEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoreAll(items: List<VideoEntity>)

    @Query("UPDATE videos SET lastPositionSec = :positionSec WHERE videoId = :videoId")
    suspend fun updatePosition(videoId: String, positionSec: Int)

    @Query("UPDATE videos SET isWatched = :watched WHERE videoId = :videoId")
    suspend fun setWatched(videoId: String, watched: Boolean)

    @Query("SELECT COUNT(*) FROM videos")
    suspend fun count(): Int
}

@Dao
interface QueueDao {
    @Query("SELECT * FROM queue_items ORDER BY orderIndex ASC")
    fun observeQueue(): Flow<List<QueueItemEntity>>

    @Query("SELECT COALESCE(MAX(orderIndex), -1) FROM queue_items")
    suspend fun maxOrderIndex(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: QueueItemEntity)

    @Query("DELETE FROM queue_items WHERE videoId = :videoId")
    suspend fun remove(videoId: String)

    @Query("DELETE FROM queue_items")
    suspend fun clear()
}

@Dao
interface VideoNoteDao {
    @Query("SELECT * FROM video_notes WHERE videoId = :videoId ORDER BY timestampSec ASC, createdAtMillis ASC")
    fun observeForVideo(videoId: String): Flow<List<VideoNoteEntity>>

    @Query("SELECT * FROM video_notes ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<VideoNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: VideoNoteEntity)

    @Query("DELETE FROM video_notes WHERE id = :id")
    suspend fun deleteById(id: Long)
}
