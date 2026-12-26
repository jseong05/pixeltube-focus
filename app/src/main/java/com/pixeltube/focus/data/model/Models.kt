package com.pixeltube.focus.data.model

data class ChannelGroup(
    val id: String,
    val name: String,
    val hideShorts: Boolean = true,
    val sortOrder: Int = 0
)

data class ChannelSubscription(
    val channelId: String,
    val title: String,
    val groupId: String?,
    val isMuted: Boolean = false
)

data class VideoItem(
    val videoId: String,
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

data class SponsorSegment(
    val startSec: Double,
    val endSec: Double,
    val category: String,
    val actionType: String
)

data class QueueItem(
    val videoId: String,
    val title: String,
    val channelTitle: String,
    val thumbnailUrl: String,
    val orderIndex: Int
)

data class VideoNote(
    val id: Long,
    val videoId: String,
    val videoTitle: String,
    val timestampSec: Int,
    val content: String,
    val createdAtMillis: Long
)
