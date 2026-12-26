package com.pixeltube.focus.player

import com.pixeltube.focus.data.model.QueueItem
import com.pixeltube.focus.data.remote.SponsorBlockClient
import com.pixeltube.focus.data.repository.FeedRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlaybackController @Inject constructor(
    private val sponsorBlockClient: SponsorBlockClient,
    private val feedRepository: FeedRepository
) : PlaybackProvider {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var sleepTimerJob: Job? = null
    private var sponsorFetchJob: Job? = null
    private var lastSkippedStartSec: Double? = null

    private val _state = MutableStateFlow(PlaybackState())
    override val state: StateFlow<PlaybackState> = _state.asStateFlow()

    override fun loadAndPlay(item: QueueItem, startSec: Int) {
        lastSkippedStartSec = null
        _state.update {
            it.copy(
                currentItem = item,
                isPlaying = true,
                positionSec = startSec,
                durationSec = 0,
                skipSegments = emptyList(),
                lastSkippedCategory = null,
                pendingSeekSec = if (startSec > 0) startSec else null,
                seekCommandSeq = it.seekCommandSeq + 1
            )
        }

        sponsorFetchJob?.cancel()
        sponsorFetchJob = scope.launch {
            sponsorBlockClient.fetchSkipSegments(item.videoId)
                .onSuccess { segments ->
                    _state.update { current ->
                        if (current.currentItem?.videoId == item.videoId) {
                            current.copy(skipSegments = segments)
                        } else {
                            current
                        }
                    }
                }
        }
    }

    override fun togglePlayPause() {
        _state.update { it.copy(isPlaying = !it.isPlaying) }
    }

    override fun play() {
        _state.update { it.copy(isPlaying = true) }
    }

    override fun pause() {
        _state.update { it.copy(isPlaying = false) }
    }

    override fun seekTo(sec: Int) {
        val target = sec.coerceAtLeast(0)
        _state.update {
            it.copy(
                positionSec = target,
                pendingSeekSec = target,
                seekCommandSeq = it.seekCommandSeq + 1
            )
        }
    }

    override fun setPlaybackRate(rate: Float) {
        _state.update { it.copy(playbackRate = rate.coerceIn(0.5f, 2.5f)) }
    }

    override fun onEnginePositionChanged(positionSec: Int, durationSec: Int) {
        val current = _state.value
        val videoId = current.currentItem?.videoId

        // Persist watch progress roughly every 10 seconds
        if (videoId != null && positionSec > 0 && positionSec % 10 == 0 && positionSec != current.positionSec) {
            scope.launch { feedRepository.savePosition(videoId, positionSec) }
        }

        // Check SponsorBlock auto-skip segments
        if (current.sponsorBlockEnabled && current.isPlaying) {
            val hit = current.skipSegments.firstOrNull { seg ->
                positionSec >= seg.startSec && positionSec < (seg.endSec - 1.0)
            }
            if (hit != null && lastSkippedStartSec != hit.startSec) {
                lastSkippedStartSec = hit.startSec
                val target = hit.endSec.toInt()
                _state.update {
                    it.copy(
                        positionSec = target,
                        durationSec = if (durationSec > 0) durationSec else it.durationSec,
                        pendingSeekSec = target,
                        seekCommandSeq = it.seekCommandSeq + 1,
                        lastSkippedCategory = hit.category
                    )
                }
                return
            }
        }

        _state.update {
            it.copy(
                positionSec = positionSec,
                durationSec = if (durationSec > 0) durationSec else it.durationSec
            )
        }
    }

    override fun onEnginePlayingChanged(isPlaying: Boolean) {
        _state.update { it.copy(isPlaying = isPlaying) }
    }

    override fun setSponsorBlockEnabled(enabled: Boolean) {
        _state.update { it.copy(sponsorBlockEnabled = enabled) }
    }

    override fun cycleRepeatMode() {
        _state.update { current ->
            val all = RepeatMode.entries
            val next = all[(all.indexOf(current.repeatMode) + 1) % all.size]
            current.copy(repeatMode = next)
        }
    }

    override fun toggleShuffle() {
        _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    override fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        val totalSec = (minutes * 60).coerceAtLeast(1)
        _state.update { it.copy(sleepTimerRemainingSec = totalSec) }
        sleepTimerJob = scope.launch {
            var remaining = totalSec
            while (remaining > 0) {
                delay(1000L)
                remaining--
                _state.update { it.copy(sleepTimerRemainingSec = remaining) }
            }
            _state.update { it.copy(isPlaying = false, sleepTimerRemainingSec = null) }
        }
    }

    override fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _state.update { it.copy(sleepTimerRemainingSec = null) }
    }
}
