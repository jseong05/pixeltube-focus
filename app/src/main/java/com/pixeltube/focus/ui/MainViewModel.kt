package com.pixeltube.focus.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pixeltube.focus.data.local.AppPreferences
import com.pixeltube.focus.data.model.ChannelGroup
import com.pixeltube.focus.data.model.QueueItem
import com.pixeltube.focus.data.model.VideoItem
import com.pixeltube.focus.data.model.VideoNote
import com.pixeltube.focus.data.remote.YouTubeSearchClient
import com.pixeltube.focus.data.repository.AuthRepository
import com.pixeltube.focus.data.repository.FeedRepository
import com.pixeltube.focus.data.repository.StudyNoteRepository
import com.pixeltube.focus.data.repository.SyncRepository
import com.pixeltube.focus.player.PlaybackProvider
import com.pixeltube.focus.player.PlaybackState
import com.pixeltube.focus.player.RepeatMode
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
    val searchQuery: String = "",
    val isSearchMode: Boolean = false,
    val isSearching: Boolean = false,
    val searchResults: List<VideoItem> = emptyList(),
    val subscribedChannelIds: Set<String> = emptySet(),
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
    private val searchClient: YouTubeSearchClient,
    private val playbackProvider: PlaybackProvider,
    private val appPreferences: AppPreferences,
    authRepository: AuthRepository,
    private val syncRepository: SyncRepository
) : ViewModel() {

    private val selectedGroupId = MutableStateFlow<String?>(null)
    private val hideShorts = MutableStateFlow(true)
    private val unwatchedOnly = MutableStateFlow(false)
    private val searchQuery = MutableStateFlow("")
    private val isSearchMode = MutableStateFlow(false)
    private val isSearching = MutableStateFlow(false)
    private val searchResults = MutableStateFlow<List<VideoItem>>(emptyList())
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

    private data class SearchUiSlice(
        val query: String,
        val active: Boolean,
        val loading: Boolean,
        val results: List<VideoItem>,
        val subscribedIds: Set<String>
    )

    private val subscribedIdsFlow = feedRepository.observeSubscriptions()
        .map { list -> list.map { it.channelId }.toSet() }

    private val searchSliceFlow = combine(
        searchQuery,
        isSearchMode,
        isSearching,
        searchResults,
        subscribedIdsFlow
    ) { q, active, loading, results, subscribed ->
        SearchUiSlice(q, active, loading, results, subscribed)
    }

    private data class FeedUiSlice(
        val groups: List<ChannelGroup>,
        val selectedGroupId: String?,
        val hideShorts: Boolean,
        val unwatchedOnly: Boolean,
        val videos: List<VideoItem>
    )

    private val feedSliceFlow = combine(
        feedRepository.observeGroups(),
        selectedGroupId,
        hideShorts,
        unwatchedOnly,
        videosFlow
    ) { groups, group, noShorts, unwatched, videos ->
        FeedUiSlice(groups, group, noShorts, unwatched, videos)
    }

    val homeState: StateFlow<FocusHomeUiState> = combine(
        feedSliceFlow,
        isRefreshing,
        statusMessage,
        authRepository.accountLabel,
        searchSliceFlow
    ) { feed, refreshing, status, account, search ->
        FocusHomeUiState(
            groups = feed.groups,
            selectedGroupId = feed.selectedGroupId,
            hideShorts = feed.hideShorts,
            unwatchedOnly = feed.unwatchedOnly,
            videos = feed.videos,
            isRefreshing = refreshing,
            statusMessage = status,
            accountLabel = account ?: "로컬 모드",
            searchQuery = search.query,
            isSearchMode = search.active,
            isSearching = search.loading,
            searchResults = search.results,
            subscribedChannelIds = search.subscribedIds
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
            // Automatically fetch real YouTube RSS uploads on launch so users never get stuck on sample data!
            refreshRss()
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

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
        if (query.isBlank()) {
            isSearchMode.value = false
            searchResults.value = emptyList()
        }
    }

    fun executeSearch() {
        val query = searchQuery.value.trim()
        if (query.isEmpty()) {
            clearSearch()
            return
        }
        viewModelScope.launch {
            isSearchMode.value = true
            isSearching.value = true
            statusMessage.value = "유튜브 검색 중: $query"
            searchClient.search(query)
                .onSuccess { results ->
                    searchResults.value = results
                    statusMessage.value = if (results.isEmpty()) {
                        "검색 결과 없음. 키워드나 유튜브 링크를 확인해 봐!"
                    } else {
                        "검색 결과 ${results.size}개"
                    }
                }
                .onFailure { err ->
                    searchResults.value = emptyList()
                    statusMessage.value = "검색 실패: ${err.message ?: "네트워크 확인"}"
                }
            isSearching.value = false
        }
    }

    fun clearSearch() {
        searchQuery.value = ""
        isSearchMode.value = false
        isSearching.value = false
        searchResults.value = emptyList()
        statusMessage.value = null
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
            statusMessage.value = "채널 추가됨! RSS 자동 동기화 중..."
            refreshRss()
        }
    }

    fun subscribeFromSearch(video: VideoItem) {
        if (!video.channelId.startsWith("UC")) {
            statusMessage.value = "이 결과는 채널 ID를 찾을 수 없어요."
            return
        }
        val targetGroup = selectedGroupId.value ?: homeState.value.groups.firstOrNull()?.id
        viewModelScope.launch {
            feedRepository.addChannel(video.channelId, video.channelTitle, targetGroup)
            statusMessage.value = "'${video.channelTitle}' 구독 완료! 최신 영상 불러오는 중..."
            refreshRss()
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

    fun playNextInQueue() {
        val q = queueState.value
        if (q.isEmpty()) return
        val currentId = playbackState.value.currentItem?.videoId
        val nextItem = when {
            playbackState.value.repeatMode == RepeatMode.ONE && currentId != null ->
                q.firstOrNull { it.videoId == currentId } ?: q.first()
            playbackState.value.shuffleEnabled && q.size > 1 ->
                q.filter { it.videoId != currentId }.random()
            else -> {
                val idx = q.indexOfFirst { it.videoId == currentId }
                if (idx == -1 || idx == q.lastIndex) q.first() else q[idx + 1]
            }
        }
        playbackProvider.loadAndPlay(nextItem, startSec = 0)
    }

    fun playPreviousInQueue() {
        val q = queueState.value
        if (q.isEmpty()) return
        val currentId = playbackState.value.currentItem?.videoId
        val idx = q.indexOfFirst { it.videoId == currentId }
        val prevItem = when {
            idx <= 0 -> q.last()
            else -> q[idx - 1]
        }
        playbackProvider.loadAndPlay(prevItem, startSec = 0)
    }

    fun enqueue(video: VideoItem) {
        viewModelScope.launch {
            feedRepository.enqueue(video)
            statusMessage.value = "음악/큐에 추가됨: ${video.title.take(18)}"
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
    fun cycleRepeatMode() = playbackProvider.cycleRepeatMode()
    fun toggleShuffle() = playbackProvider.toggleShuffle()
    fun startSleepTimer(minutes: Int) = playbackProvider.startSleepTimer(minutes)
    fun cancelSleepTimer() = playbackProvider.cancelSleepTimer()
    fun onEnginePlayingChanged(isPlaying: Boolean) = playbackProvider.onEnginePlayingChanged(isPlaying)
    fun onEnginePositionChanged(positionSec: Int, durationSec: Int) =
        playbackProvider.onEnginePositionChanged(positionSec, durationSec)

    fun clearStatusMessage() {
        statusMessage.value = null
    }
}
