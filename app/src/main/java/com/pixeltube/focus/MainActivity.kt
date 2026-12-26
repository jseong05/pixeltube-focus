package com.pixeltube.focus

import android.app.PictureInPictureParams
import android.content.Intent
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.pixeltube.focus.player.PixelTubeMediaSessionService
import com.pixeltube.focus.ui.MainViewModel
import com.pixeltube.focus.ui.screens.FocusHomeScreen
import com.pixeltube.focus.ui.screens.MusicQueueScreen
import com.pixeltube.focus.ui.screens.OnboardingScreen
import com.pixeltube.focus.ui.screens.StudyScreen
import com.pixeltube.focus.ui.theme.PixelTubeTheme
import dagger.hilt.android.AndroidEntryPoint

private object Routes {
    const val HOME = "home"
    const val STUDY = "study"
    const val MUSIC = "music"
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        startService(Intent(this, PixelTubeMediaSessionService::class.java))

        setContent {
            PixelTubeRoot(
                onEnterPip = { enterVideoPip() }
            )
        }
    }

    private fun enterVideoPip() {
        val params = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .build()
        enterPictureInPictureMode(params)
    }
}

@Composable
private fun PixelTubeRoot(
    onEnterPip: () -> Unit,
    viewModel: MainViewModel = hiltViewModel()
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val onboardingCompleted by viewModel.onboardingCompleted.collectAsStateWithLifecycle()

    PixelTubeTheme(themeMode = themeMode) {
        if (!onboardingCompleted) {
            OnboardingScreen(
                currentTheme = themeMode,
                onSelectTheme = viewModel::setThemeMode,
                onFinish = viewModel::completeOnboarding
            )
        } else {
            MainAppShell(
                viewModel = viewModel,
                onEnterPip = onEnterPip
            )
        }
    }
}

@Composable
private fun MainAppShell(
    viewModel: MainViewModel,
    onEnterPip: () -> Unit
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: Routes.HOME

    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val queueState by viewModel.queueState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val notesForVideo by viewModel.notesForCurrentVideo.collectAsStateWithLifecycle()
    val allNotes by viewModel.allNotes.collectAsStateWithLifecycle()

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentRoute == Routes.HOME,
                    onClick = { navController.navigate(Routes.HOME) { launchSingleTop = true } },
                    icon = { Icon(Icons.Default.Home, contentDescription = "포커스 홈") },
                    label = { Text("홈") }
                )
                NavigationBarItem(
                    selected = currentRoute == Routes.STUDY,
                    onClick = { navController.navigate(Routes.STUDY) { launchSingleTop = true } },
                    icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "학습 모드") },
                    label = { Text("학습") }
                )
                NavigationBarItem(
                    selected = currentRoute == Routes.MUSIC,
                    onClick = { navController.navigate(Routes.MUSIC) { launchSingleTop = true } },
                    icon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = "음악·큐") },
                    label = { Text("음악/큐") }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.HOME) {
                FocusHomeScreen(
                    state = homeState,
                    currentTheme = themeMode,
                    onCycleTheme = viewModel::cycleThemeMode,
                    onReplayOnboarding = viewModel::resetOnboarding,
                    onSelectGroup = viewModel::selectGroup,
                    onToggleHideShorts = viewModel::toggleHideShorts,
                    onToggleUnwatchedOnly = viewModel::toggleUnwatchedOnly,
                    onSearchQueryChanged = viewModel::onSearchQueryChanged,
                    onExecuteSearch = viewModel::executeSearch,
                    onClearSearch = viewModel::clearSearch,
                    onRefreshRss = viewModel::refreshRss,
                    onAddChannel = viewModel::addChannel,
                    onSubscribeFromSearch = viewModel::subscribeFromSearch,
                    onPlayVideo = { video ->
                        viewModel.playVideo(video)
                        navController.navigate(Routes.STUDY) { launchSingleTop = true }
                    },
                    onEnqueue = viewModel::enqueue,
                    onToggleWatched = viewModel::toggleWatched
                )
            }
            composable(Routes.STUDY) {
                StudyScreen(
                    playbackState = playbackState,
                    notesForVideo = notesForVideo,
                    allNotes = allNotes,
                    onGoHome = { navController.navigate(Routes.HOME) { launchSingleTop = true } },
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onSeekBy = viewModel::seekBy,
                    onSeekTo = viewModel::seekTo,
                    onSetRate = viewModel::setPlaybackRate,
                    onAddNote = viewModel::addStudyNote,
                    onDeleteNote = viewModel::deleteStudyNote,
                    onEnginePlayingChanged = viewModel::onEnginePlayingChanged,
                    onEnginePositionChanged = viewModel::onEnginePositionChanged
                )
            }
            composable(Routes.MUSIC) {
                MusicQueueScreen(
                    playbackState = playbackState,
                    queue = queueState,
                    onGoHome = { navController.navigate(Routes.HOME) { launchSingleTop = true } },
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onPlayPrevious = viewModel::playPreviousInQueue,
                    onPlayNext = viewModel::playNextInQueue,
                    onCycleRepeat = viewModel::cycleRepeatMode,
                    onToggleShuffle = viewModel::toggleShuffle,
                    onSetRate = viewModel::setPlaybackRate,
                    onToggleSponsorBlock = viewModel::toggleSponsorBlock,
                    onStartSleepTimer = viewModel::startSleepTimer,
                    onCancelSleepTimer = viewModel::cancelSleepTimer,
                    onPlayQueueItem = viewModel::playQueueItem,
                    onRemoveFromQueue = viewModel::removeFromQueue,
                    onClearQueue = viewModel::clearQueue,
                    onEnterPip = onEnterPip,
                    onEnginePlayingChanged = viewModel::onEnginePlayingChanged,
                    onEnginePositionChanged = viewModel::onEnginePositionChanged
                )
            }
        }
    }
}
