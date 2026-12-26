package com.pixeltube.focus.data.repository

import com.pixeltube.focus.data.local.ChannelGroupDao
import com.pixeltube.focus.data.local.ChannelGroupEntity
import com.pixeltube.focus.data.local.QueueDao
import com.pixeltube.focus.data.local.QueueItemEntity
import com.pixeltube.focus.data.local.SubscriptionDao
import com.pixeltube.focus.data.local.SubscriptionEntity
import com.pixeltube.focus.data.local.VideoDao
import com.pixeltube.focus.data.local.VideoEntity
import com.pixeltube.focus.data.model.ChannelGroup
import com.pixeltube.focus.data.model.ChannelSubscription
import com.pixeltube.focus.data.model.QueueItem
import com.pixeltube.focus.data.model.VideoItem
import com.pixeltube.focus.data.remote.YouTubeRssClient
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FeedRepository @Inject constructor(
    private val groupDao: ChannelGroupDao,
    private val subscriptionDao: SubscriptionDao,
    private val videoDao: VideoDao,
    private val queueDao: QueueDao,
    private val rssClient: YouTubeRssClient
) {
    fun observeGroups(): Flow<List<ChannelGroup>> =
        groupDao.observeAll().map { list ->
            list.map {
                ChannelGroup(
                    id = it.id,
                    name = it.name,
                    hideShorts = it.hideShorts,
                    sortOrder = it.sortOrder
                )
            }
        }

    fun observeSubscriptions(): Flow<List<ChannelSubscription>> =
        subscriptionDao.observeActive().map { list ->
            list.map {
                ChannelSubscription(
                    channelId = it.channelId,
                    title = it.title,
                    groupId = it.groupId,
                    isMuted = it.isMuted
                )
            }
        }

    fun observeVideos(
        groupId: String?,
        hideShorts: Boolean,
        unwatchedOnly: Boolean
    ): Flow<List<VideoItem>> =
        videoDao.observeFiltered(
            groupId = groupId,
            hideShorts = hideShorts,
            unwatchedOnly = unwatchedOnly
        ).map { list -> list.map { it.toDomain() } }

    fun observeQueue(): Flow<List<QueueItem>> =
        queueDao.observeQueue().map { list ->
            list.map {
                QueueItem(
                    videoId = it.videoId,
                    title = it.title,
                    channelTitle = it.channelTitle,
                    thumbnailUrl = it.thumbnailUrl,
                    orderIndex = it.orderIndex
                )
            }
        }

    suspend fun seedDefaultsIfEmpty() {
        if (groupDao.count() == 0) {
            groupDao.upsertAll(
                listOf(
                    ChannelGroupEntity(id = "dev", name = "개발", hideShorts = true, sortOrder = 0),
                    ChannelGroupEntity(id = "music", name = "음악·집중", hideShorts = true, sortOrder = 1),
                    ChannelGroupEntity(id = "study", name = "학습", hideShorts = true, sortOrder = 2)
                )
            )
        }
        if (subscriptionDao.count() == 0) {
            subscriptionDao.upsertAll(
                listOf(
                    SubscriptionEntity(
                        channelId = "UCVHFbqXqoYvEWM1Ddxl0QDg",
                        title = "Android Developers",
                        groupId = "dev"
                    ),
                    SubscriptionEntity(
                        channelId = "UCSJ4gkVC6NrvII8umztf0Ow",
                        title = "Lofi Girl",
                        groupId = "music"
                    ),
                    SubscriptionEntity(
                        channelId = "UC_x5XG1OV2P6uZZ5FSM9Ttw",
                        title = "Google for Developers",
                        groupId = "study"
                    )
                )
            )
        }
        if (videoDao.count() == 0) {
            val now = System.currentTimeMillis()
            videoDao.insertIgnoreAll(
                listOf(
                    VideoEntity(
                        videoId = "jfKfPfyJRdk",
                        channelId = "UCSJ4gkVC6NrvII8umztf0Ow",
                        channelTitle = "Lofi Girl",
                        title = "lofi hip hop radio - beats to relax/study to",
                        thumbnailUrl = "https://i.ytimg.com/vi/jfKfPfyJRdk/hqdefault.jpg",
                        publishedAtMillis = now - 3_600_000L,
                        durationSec = 0,
                        isShort = false
                    ),
                    VideoEntity(
                        videoId = "M7lc1UVf-VE",
                        channelId = "UC_x5XG1OV2P6uZZ5FSM9Ttw",
                        channelTitle = "Google for Developers",
                        title = "YouTube IFrame Player API Demo (Study/Player Test)",
                        thumbnailUrl = "https://i.ytimg.com/vi/M7lc1UVf-VE/hqdefault.jpg",
                        publishedAtMillis = now - 7_200_000L,
                        durationSec = 1320,
                        isShort = false
                    ),
                    VideoEntity(
                        videoId = "aqz-KE-bpKQ",
                        channelId = "UCVHFbqXqoYvEWM1Ddxl0QDg",
                        channelTitle = "Android Developers",
                        title = "Sample Focus Video #shorts",
                        thumbnailUrl = "https://i.ytimg.com/vi/aqz-KE-bpKQ/hqdefault.jpg",
                        publishedAtMillis = now - 10_800_000L,
                        durationSec = 45,
                        isShort = true
                    )
                )
            )
        }
    }

    /**
     * Refreshes all active subscriptions using zero-quota RSS feeds.
     * Returns number of feeds successfully fetched.
     */
    suspend fun refreshFromRss(): Result<Int> = runCatching {
        val subs = subscriptionDao.getActiveOnce()
        if (subs.isEmpty()) return@runCatching 0

        val results = coroutineScope {
            subs.map { sub ->
                async {
                    rssClient.fetchChannelVideos(sub.channelId, sub.title)
                }
            }.awaitAll()
        }

        val fetchedVideos = mutableListOf<VideoEntity>()
        var successCount = 0
        results.forEach { res ->
            res.onSuccess { list ->
                successCount++
                fetchedVideos.addAll(list.map { it.toEntity() })
            }
        }
        if (fetchedVideos.isNotEmpty()) {
            videoDao.insertIgnoreAll(fetchedVideos)
        }
        successCount
    }

    suspend fun addChannel(channelId: String, title: String, groupId: String?) {
        subscriptionDao.upsertAll(
            listOf(
                SubscriptionEntity(
                    channelId = channelId.trim(),
                    title = title.trim().ifBlank { channelId.trim() },
                    groupId = groupId
                )
            )
        )
    }

    suspend fun setWatched(videoId: String, watched: Boolean) {
        videoDao.setWatched(videoId, watched)
    }

    suspend fun savePosition(videoId: String, positionSec: Int) {
        videoDao.updatePosition(videoId, positionSec)
    }

    suspend fun enqueue(item: VideoItem) {
        val nextIndex = queueDao.maxOrderIndex() + 1
        queueDao.upsert(
            QueueItemEntity(
                videoId = item.videoId,
                title = item.title,
                channelTitle = item.channelTitle,
                thumbnailUrl = item.thumbnailUrl,
                orderIndex = nextIndex
            )
        )
    }

    suspend fun removeFromQueue(videoId: String) {
        queueDao.remove(videoId)
    }

    suspend fun clearQueue() {
        queueDao.clear()
    }

    private fun VideoEntity.toDomain() = VideoItem(
        videoId = videoId,
        channelId = channelId,
        channelTitle = channelTitle,
        title = title,
        thumbnailUrl = thumbnailUrl,
        publishedAtMillis = publishedAtMillis,
        durationSec = durationSec,
        isShort = isShort,
        lastPositionSec = lastPositionSec,
        isWatched = isWatched
    )

    private fun VideoItem.toEntity() = VideoEntity(
        videoId = videoId,
        channelId = channelId,
        channelTitle = channelTitle,
        title = title,
        thumbnailUrl = thumbnailUrl,
        publishedAtMillis = publishedAtMillis,
        durationSec = durationSec,
        isShort = isShort,
        lastPositionSec = lastPositionSec,
        isWatched = isWatched
    )
}
