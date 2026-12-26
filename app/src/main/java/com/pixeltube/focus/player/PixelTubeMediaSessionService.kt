package com.pixeltube.focus.player

import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Media3 MediaSessionService skeleton bridging notification / lock-screen controls
 * to [PlaybackController] via [SimpleBasePlayer].
 */
@UnstableApi
@AndroidEntryPoint
class PixelTubeMediaSessionService : MediaSessionService() {

    @Inject
    lateinit var playbackController: PlaybackController

    private var mediaSession: MediaSession? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        val bridgePlayer = ControllerBridgePlayer(playbackController)
        mediaSession = MediaSession.Builder(this, bridgePlayer).build()

        serviceScope.launch {
            playbackController.state.collect {
                bridgePlayer.notifyExternalStateChanged()
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onDestroy() {
        serviceScope.cancel()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }

    private class ControllerBridgePlayer(
        private val controller: PlaybackController
    ) : SimpleBasePlayer(Looper.getMainLooper()) {

        fun notifyExternalStateChanged() {
            invalidateState()
        }

        override fun getState(): State {
            val s = controller.state.value
            val commands = Player.Commands.Builder()
                .addAll(
                    Player.COMMAND_PLAY_PAUSE,
                    Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM,
                    Player.COMMAND_GET_CURRENT_MEDIA_ITEM,
                    Player.COMMAND_GET_METADATA
                )
                .build()

            val playlist = s.currentItem?.let { item ->
                val mediaItem = MediaItem.Builder()
                    .setMediaId(item.videoId)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(item.title)
                            .setArtist(item.channelTitle)
                            .build()
                    )
                    .build()
                listOf(
                    MediaItemData.Builder(item.videoId)
                        .setMediaItem(mediaItem)
                        .setDurationUs(s.durationSec.toLong().coerceAtLeast(0L) * 1_000_000L)
                        .build()
                )
            } ?: emptyList()

            val playbackState = when {
                s.currentItem == null -> Player.STATE_IDLE
                else -> Player.STATE_READY
            }

            return State.Builder()
                .setAvailableCommands(commands)
                .setPlayWhenReady(s.isPlaying, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
                .setPlaybackState(playbackState)
                .setPlaylist(playlist)
                .setContentPositionMs { s.positionSec.toLong() * 1000L }
                .build()
        }

        override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
            if (playWhenReady) controller.play() else controller.pause()
            return Futures.immediateVoidFuture()
        }

        override fun handleSeek(
            mediaItemIndex: Int,
            positionMs: Long,
            seekCommand: Int
        ): ListenableFuture<*> {
            controller.seekTo((positionMs / 1000L).toInt())
            return Futures.immediateVoidFuture()
        }
    }
}
