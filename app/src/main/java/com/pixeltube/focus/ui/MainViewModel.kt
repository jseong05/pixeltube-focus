package com.pixeltube.focus.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pixeltube.focus.data.local.AppPreferences
import com.pixeltube.focus.data.model.ChannelGroup
import com.pixeltube.focus.data.model.QueueItem
import com.pixeltube.focus.data.model.VideoItem
import com.pixeltube.focus.data.model.VideoNote
import com.pixeltube.focus.data.repository.AuthRepository
import com.pixeltube.focus.data.repository.FeedRepository
import com.pixeltube.focus.data.repository.StudyNoteRepository
import com.pixeltube.focus.data.repository.SyncRepository
import com.pixeltube.focus.player.PlaybackProvider
import com.pixeltube.focus.player.PlaybackState
import com.pixeltube.focus.ui.theme.AppThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FocusHomeUiState(
    val groups: List<ChannelGroup> = emptyList(),
    val selectedGroupId: String? = null,
    val hideShorts: Boolean = true,
    val unwatchedOnly: Boolean = false,
    val videos: List<VideoItem> = emptyList(),
    val isRefreshing: Boolean = false,
    val statusMessage: String? = null,
    val accountLabel: String = "로컬 모드"
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MainViewModel @Inject constructor(
    private val feedRepository: FeedRepository,
    private val studyNoteRepository: StudyNoteRepository,
    private val playbackProvider: PlaybackProvider,
    private val appPreferences: AppPreferences,
    authRepository: AuthRepository,
    private val syncRepository: SyncRepository
) : ViewModel() {

    private val selectedGroupId = MutableStateFlow<String?>(null)
    private val hideShorts = MutableStateFlow(true)
    private val unwatchedOnly = MutableStateFlow(false)
    private val isRefreshing = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow<String?>(null)

    val onboardingCompleted: StateFlow<Boolean> = appPreferences.onboardingCompleted
    val themeMode: StateFlow<AppThemeMode> = appPreferences.themeMode

    private val videosFlow = combine(selectedGroupId, hideShorts, unwatchedOnly) { group, noShorts, unwatched ->
        Triple(group, noShorts, unwatched)
    }.flatMapLatest { (group, noShorts, unwatched) ->
        feedRepository.observeVideos(
            groupId = group,
            hideShorts = noShorts,
            unwatchedOnly = unwatched
        )
    }

    val homeState: StateFlow<FocusHomeUiState> = combine(
        feedRepository.observeGroups(),
        selectedGroupId,
        hideShorts,
        unwatchedOnly,
        videosFlow,
        isRefreshing,
        statusMessage,
        authRepository.accountLabel
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        FocusHomeUiState(
            groups = values[0] as List<ChannelGroup>,
            selectedGroupId = values[1] as String?,
            hideShorts = values[2] as Boolean,
            unwatchedOnly = values[3] as Boolean,
            videos = values[4] as List<VideoItem>,
            isRefreshing = values[5] as Boolean,
            statusMessage = values[6] as String?,
            accountLabel = (values[7] as String?) ?: "로컬 모드"
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FocusHomeUiState())

    val queueState: StateFlow<List<QueueItem>> = feedRepository.observeQueue()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playbackState: StateFlow<PlaybackState> = playbackProvider.state

    val notesForCurrentVideo: StateFlow<List<VideoNote>> = playbackState
        .map { it.currentItem?.videoId }
        .distinctUntilChanged()
        .flatMapLatest { videoId ->
            if (videoId == null) flowOf(emptyList())
            else studyNoteRepository.observeNotesForVideo(videoId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allNotes: StateFlow<List<VideoNote>> = studyNoteRepository.observeAllNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            feedRepository.seedDefaultsIfEmpty()
        }
    }

    fun completeOnboarding() = appPreferences.completeOnboarding()
    fun resetOnboarding() = appPreferences.resetOnboarding()
    fun setThemeMode(mode: AppThemeMode) = appPreferences.setThemeMode(mode)
    fun cycleThemeMode() {
        val all = AppThemeMode.entries
        val next = all[(all.indexOf(themeMode.value) + 1) % all.size]
        appPreferences.setThemeMode(next)
    }

    fun selectGroup(groupId: String?) {
        selectedGroupId.value = groupId
    }

    fun toggleHideShorts() {
        hideShorts.update { !it }
    }

    fun toggleUnwatchedOnly() {
        unwatchedOnly.update { !it }
    }

    fun refreshRss() {
        if (isRefreshing.value) return
        viewModelScope.launch {
            isRefreshing.value = true
            statusMessage.value = "RSS 피드 동기화 중..."
            feedRepository.refreshFromRss()
                .onSuccess { count ->
                    statusMessage.value = "RSS $count 개 채널 업데이트 완료"
                }
                .onFailure { err ->
                    statusMessage.value = "RSS 실패: ${err.message ?: "네트워크 확인"}"
                }
            syncRepository.pushPendingChanges()
            isRefreshing.value = false
        }
    }

    fun addChannel(channelId: String, title: String, groupId: String?) {
        if (channelId.isBlank()) return
        viewModelScope.launch {
            feedRepository.addChannel(channelId, title, groupId)
            statusMessage.value = "채널 추가됨. 새로고침해서 RSS 받아와!"
        }
    }

    fun playVideo(video: VideoItem) {
        val item = QueueItem(
            videoId = video.videoId,
            title = video.title,
            channelTitle = video.channelTitle,
            thumbnailUrl = video.thumbnailUrl,
            orderIndex = 0
        )
        playbackProvider.loadAndPlay(item, startSec = video.lastPositionSec)
    }

    fun playQueueItem(item: QueueItem) {
        playbackProvider.loadAndPlay(item, startSec = 0)
    }

    fun enqueue(video: VideoItem) {
        viewModelScope.launch {
            feedRepository.enqueue(video)
            statusMessage.value = "음악 큐에 추가됨"
        }
    }

    fun removeFromQueue(videoId: String) {
        viewModelScope.launch {
            feedRepository.removeFromQueue(videoId)
        }
    }

    fun clearQueue() {
        viewModelScope.launch {
            feedRepository.clearQueue()
        }
    }

    fun toggleWatched(video: VideoItem) {
        viewModelScope.launch {
            feedRepository.setWatched(video.videoId, !video.isWatched)
        }
    }

    fun addStudyNote(content: String, timestampSec: Int) {
        val current = playbackState.value.currentItem ?: return
        viewModelScope.launch {
            studyNoteRepository.addNote(
                videoId = current.videoId,
                videoTitle = current.title,
                timestampSec = timestampSec,
                content = content
            )
        }
    }

    fun deleteStudyNote(noteId: Long) {
        viewModelScope.launch {
            studyNoteRepository.deleteNote(noteId)
        }
    }

    fun togglePlayPause() = playbackProvider.togglePlayPause()
    fun seekTo(sec: Int) = playbackProvider.seekTo(sec)
    fun seekBy(deltaSec: Int) {
        playbackProvider.seekTo(playbackState.value.positionSec + deltaSec)
    }
    fun setPlaybackRate(rate: Float) = playbackProvider.setPlaybackRate(rate)
    fun toggleSponsorBlock() {
        playbackProvider.setSponsorBlockEnabled(!playbackState.value.sponsorBlockEnabled)
    }
    fun startSleepTimer(minutes: Int) = playbackProvider.startSleepTimer(minutes)
    fun cancelSleepTimer() = playbackProvider.cancelSleepTimer()
    fun onEnginePlayingChanged(isPlaying: Boolean) = playbackProvider.onEnginePlayingChanged(isPlaying)
    fun onEnginePositionChanged(positionSec: Int, durationSec: Int) =
        playbackProvider.onEnginePositionChanged(positionSec, durationSec)

    fun clearStatusMessage() {
        statusMessage.value = null
    }
}
