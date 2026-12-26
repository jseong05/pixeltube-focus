package com.pixeltube.focus.player

import com.pixeltube.focus.data.model.QueueItem
import com.pixeltube.focus.data.model.SponsorSegment
import kotlinx.coroutines.flow.StateFlow

enum class RepeatMode(val label: String) {
    OFF("반복 끔"),
    ALL("전체 반복"),
    ONE("한 곡 반복")
}

data class PlaybackState(
    val currentItem: QueueItem? = null,
    val isPlaying: Boolean = false,
    val positionSec: Int = 0,
    val durationSec: Int = 0,
    val playbackRate: Float = 1.0f,
    val sponsorBlockEnabled: Boolean = true,
    val skipSegments: List<SponsorSegment> = emptyList(),
    val lastSkippedCategory: String? = null,
    val sleepTimerRemainingSec: Int? = null,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val shuffleEnabled: Boolean = false,
    val seekCommandSeq: Long = 0L,
    val pendingSeekSec: Int? = null
)

/**
 * Abstraction over the playback backend (currently YouTube IFrame WebView).
 * Keeps SponsorBlock, queue, and MediaSession decoupled from the player engine.
 */
interface PlaybackProvider {
    val state: StateFlow<PlaybackState>
    fun loadAndPlay(item: QueueItem, startSec: Int = 0)
    fun togglePlayPause()
    fun play()
    fun pause()
    fun seekTo(sec: Int)
    fun setPlaybackRate(rate: Float)
    fun onEnginePositionChanged(positionSec: Int, durationSec: Int)
    fun onEnginePlayingChanged(isPlaying: Boolean)
    fun setSponsorBlockEnabled(enabled: Boolean)
    fun cycleRepeatMode()
    fun toggleShuffle()
    fun startSleepTimer(minutes: Int)
    fun cancelSleepTimer()
}
