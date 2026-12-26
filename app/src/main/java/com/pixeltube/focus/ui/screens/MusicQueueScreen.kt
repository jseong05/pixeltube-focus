package com.pixeltube.focus.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pixeltube.focus.data.model.QueueItem
import com.pixeltube.focus.player.PlaybackState
import com.pixeltube.focus.player.YouTubeIFramePlayer

@Composable
fun MusicQueueScreen(
    playbackState: PlaybackState,
    queue: List<QueueItem>,
    onTogglePlayPause: () -> Unit,
    onSeekBy: (Int) -> Unit,
    onSetRate: (Float) -> Unit,
    onToggleSponsorBlock: () -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onPlayQueueItem: (QueueItem) -> Unit,
    onRemoveFromQueue: (String) -> Unit,
    onClearQueue: () -> Unit,
    onEnterPip: () -> Unit,
    onEnginePlayingChanged: (Boolean) -> Unit,
    onEnginePositionChanged: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        // Active player header
        val current = playbackState.currentItem
        if (current != null) {
            YouTubeIFramePlayer(
                videoId = current.videoId,
                isPlaying = playbackState.isPlaying,
                playbackRate = playbackState.playbackRate,
                seekCommandSeq = playbackState.seekCommandSeq,
                pendingSeekSec = playbackState.pendingSeekSec,
                onStateChanged = onEnginePlayingChanged,
                onProgress = onEnginePositionChanged,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            )

            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text(
                    text = current.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(current.channelTitle)
                        append(" · ")
                        append(formatSec(playbackState.positionSec))
                        if (playbackState.durationSec > 0) {
                            append(" / ${formatSec(playbackState.durationSec)}")
                        }
                        if (playbackState.lastSkippedCategory != null) {
                            append(" · SKIP:${playbackState.lastSkippedCategory}")
                        }
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )

                // Transport controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onSeekBy(-10) }) {
                        Icon(Icons.Default.Replay10, contentDescription = "-10초")
                    }
                    IconButton(onClick = onTogglePlayPause) {
                        Icon(
                            if (playbackState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "재생/일시정지"
                        )
                    }
                    IconButton(onClick = { onSeekBy(10) }) {
                        Icon(Icons.Default.Forward10, contentDescription = "+10초")
                    }
                    IconButton(onClick = onEnterPip) {
                        Icon(Icons.Default.PictureInPictureAlt, contentDescription = "PiP 모드")
                    }
                }

                // Utility toggles (SponsorBlock, playback speed, sleep timer)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = playbackState.sponsorBlockEnabled,
                        onClick = onToggleSponsorBlock,
                        label = { Text("SponsorBlock") }
                    )
                    listOf(1.0f, 1.25f, 1.5f).forEach { rate ->
                        FilterChip(
                            selected = playbackState.playbackRate == rate,
                            onClick = { onSetRate(rate) },
                            label = { Text("${rate}x") }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val remaining = playbackState.sleepTimerRemainingSec
                    if (remaining == null) {
                        OutlinedButton(onClick = { onStartSleepTimer(15) }) {
                            Text("타이머 15m")
                        }
                        OutlinedButton(onClick = { onStartSleepTimer(30) }) {
                            Text("타이머 30m")
                        }
                    } else {
                        Text(
                            text = "슬립 타이머: ${formatSec(remaining)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(onClick = onCancelSleepTimer) {
                            Text("취소")
                        }
                    }
                }
            }
        } else {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("MUSIC / QUEUE", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "홈이나 아래 큐에서 영상을 누르면 IFrame 플레이어가 붙고, SponsorBlock 구간 스킵도 자동 동작해.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Queue list header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "재생 큐 (${queue.size})",
                style = MaterialTheme.typography.titleMedium
            )
            if (queue.isNotEmpty()) {
                TextButton(onClick = onClearQueue) {
                    Text("전체 비우기")
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(queue, key = { it.videoId }) { item ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlayQueueItem(item) },
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (playbackState.currentItem?.videoId == item.videoId) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.channelTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onRemoveFromQueue(item.videoId) }) {
                            Icon(Icons.Default.Delete, contentDescription = "큐에서 삭제")
                        }
                    }
                }
            }
        }
    }
}
