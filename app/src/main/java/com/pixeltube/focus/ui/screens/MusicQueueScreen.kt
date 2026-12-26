package com.pixeltube.focus.ui.screens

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
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pixeltube.focus.data.model.QueueItem
import com.pixeltube.focus.player.PlaybackState
import com.pixeltube.focus.player.RepeatMode
import com.pixeltube.focus.player.YouTubeIFramePlayer
import com.pixeltube.focus.ui.components.PixelBadge
import com.pixeltube.focus.ui.components.PixelCard

@Composable
fun MusicQueueScreen(
    playbackState: PlaybackState,
    queue: List<QueueItem>,
    onGoHome: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPlayPrevious: () -> Unit,
    onPlayNext: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleShuffle: () -> Unit,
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = current.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    PixelBadge(text = playbackState.repeatMode.label)
                }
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

                // Full music transport: Shuffle / Prev / Play / Next / Repeat / PiP
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onToggleShuffle) {
                        Icon(
                            Icons.Default.Shuffle,
                            contentDescription = "셔플",
                            tint = if (playbackState.shuffleEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    IconButton(onClick = onPlayPrevious) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = "이전 곡")
                    }
                    IconButton(onClick = onTogglePlayPause) {
                        Icon(
                            if (playbackState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "재생/일시정지"
                        )
                    }
                    IconButton(onClick = onPlayNext) {
                        Icon(Icons.Default.SkipNext, contentDescription = "다음 곡")
                    }
                    IconButton(onClick = onCycleRepeat) {
                        val icon = if (playbackState.repeatMode == RepeatMode.ONE) {
                            Icons.Default.RepeatOne
                        } else {
                            Icons.Default.Repeat
                        }
                        Icon(
                            icon,
                            contentDescription = playbackState.repeatMode.label,
                            tint = if (playbackState.repeatMode != RepeatMode.OFF) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    IconButton(onClick = onEnterPip) {
                        Icon(Icons.Default.PictureInPictureAlt, contentDescription = "PiP 모드")
                    }
                }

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
            PixelCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "MUSIC / QUEUE",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "홈에서 영상 카드의 '큐 추가'를 누르면 여기 재생 목록이 쌓여.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "• 이전/다음 곡 · 셔플 · 전체/1곡 반복 지원\n• SponsorBlock으로 인트로·스폰서 자동 스킵\n• 슬립 타이머(15m/30m) & PiP 모드 지원",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(onClick = onGoHome) {
                        Text("홈에서 곡 추가하기")
                    }
                }
            }
        }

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

        if (queue.isEmpty()) {
            PixelCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shadowOffset = 2.dp
            ) {
                Text(
                    text = "아직 큐가 비어 있어. 홈에서 듣고 싶은 영상의 '큐 추가'를 눌러줘!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(queue, key = { it.videoId }) { item ->
                    PixelCard(
                        modifier = Modifier.fillMaxWidth(),
                        shadowOffset = 2.dp,
                        borderColor = if (playbackState.currentItem?.videoId == item.videoId) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline
                        },
                        onClick = { onPlayQueueItem(item) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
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
}
