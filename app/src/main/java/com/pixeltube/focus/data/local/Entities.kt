package com.pixeltube.focus.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "channel_groups")
data class ChannelGroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val hideShorts: Boolean = true,
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "subscriptions")
data class SubscriptionEntity(
    @PrimaryKey val channelId: String,
    val title: String,
    val groupId: String?,
    val isMuted: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "videos")
data class VideoEntity(
    @PrimaryKey val videoId: String,
    val channelId: String,
    val channelTitle: String,
    val title: String,
    val thumbnailUrl: String,
    val publishedAtMillis: Long,
    val durationSec: Int = 0,
    val isShort: Boolean = false,
    val lastPositionSec: Int = 0,
    val isWatched: Boolean = false
)

@Entity(tableName = "queue_items")
data class QueueItemEntity(
    @PrimaryKey val videoId: String,
    val title: String,
    val channelTitle: String,
    val thumbnailUrl: String,
    val orderIndex: Int
)

@Entity(tableName = "video_notes")
data class VideoNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val videoId: String,
    val videoTitle: String,
    val timestampSec: Int,
    val content: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)
