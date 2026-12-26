package com.pixeltube.focus

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.QueueMusic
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
import com.pixeltube.focus.ui.theme.PixelTubeTheme
import dagger.hilt.android.AndroidEntryPoint

private object Routes {
    const val HOME = "home"
    const val MUSIC = "music"
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Start MediaSessionService skeleton so lock-screen / notification integration stays ready
        startService(Intent(this, PixelTubeMediaSessionService::class.java))

        setContent {
            PixelTubeTheme {
                PixelTubeRoot()
            }
        }
    }
}

@Composable
private fun PixelTubeRoot(
    viewModel: MainViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: Routes.HOME

    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val queueState by viewModel.queueState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentRoute == Routes.HOME,
                    onClick = {
                        navController.navigate(Routes.HOME) {
                            launchSingleTop = true
                        }
                    },
                    icon = { Icon(Icons.Default.Home, contentDescription = "포커스 홈") },
                    label = { Text("홈") }
                )
                NavigationBarItem(
                    selected = currentRoute == Routes.MUSIC,
                    onClick = {
                        navController.navigate(Routes.MUSIC) {
                            launchSingleTop = true
                        }
                    },
                    icon = { Icon(Icons.Default.QueueMusic, contentDescription = "음악·큐") },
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
                    onSelectGroup = viewModel::selectGroup,
                    onToggleHideShorts = viewModel::toggleHideShorts,
                    onToggleUnwatchedOnly = viewModel::toggleUnwatchedOnly,
                    onRefreshRss = viewModel::refreshRss,
                    onAddChannel = viewModel::addChannel,
                    onPlayVideo = { video ->
                        viewModel.playVideo(video)
                        navController.navigate(Routes.MUSIC) { launchSingleTop = true }
                    },
                    onEnqueue = viewModel::enqueue,
                    onToggleWatched = viewModel::toggleWatched
                )
            }
            composable(Routes.MUSIC) {
                MusicQueueScreen(
                    playbackState = playbackState,
                    queue = queueState,
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onSeekBy = viewModel::seekBy,
                    onSetRate = viewModel::setPlaybackRate,
                    onToggleSponsorBlock = viewModel::toggleSponsorBlock,
                    onStartSleepTimer = viewModel::startSleepTimer,
                    onCancelSleepTimer = viewModel::cancelSleepTimer,
                    onPlayQueueItem = viewModel::playQueueItem,
                    onRemoveFromQueue = viewModel::removeFromQueue,
                    onClearQueue = viewModel::clearQueue,
                    onEnginePlayingChanged = viewModel::onEnginePlayingChanged,
                    onEnginePositionChanged = viewModel::onEnginePositionChanged
                )
            }
        }
    }
}
