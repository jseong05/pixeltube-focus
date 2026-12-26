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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pixeltube.focus.data.model.VideoNote
import com.pixeltube.focus.player.PlaybackState
import com.pixeltube.focus.player.YouTubeIFramePlayer
import com.pixeltube.focus.ui.components.PixelBadge
import com.pixeltube.focus.ui.components.PixelCard

@Composable
fun StudyScreen(
    playbackState: PlaybackState,
    notesForVideo: List<VideoNote>,
    allNotes: List<VideoNote>,
    onGoHome: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekBy: (Int) -> Unit,
    onSeekTo: (Int) -> Unit,
    onSetRate: (Float) -> Unit,
    onAddNote: (content: String, timestampSec: Int) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onEnginePlayingChanged: (Boolean) -> Unit,
    onEnginePositionChanged: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var noteInput by remember { mutableStateOf("") }
    var loopStartSec by remember { mutableStateOf<Int?>(null) }
    var loopEndSec by remember { mutableStateOf<Int?>(null) }

    val current = playbackState.currentItem

    LaunchedEffect(playbackState.positionSec, loopStartSec, loopEndSec, playbackState.isPlaying) {
        val a = loopStartSec
        val b = loopEndSec
        if (playbackState.isPlaying && a != null && b != null && b > a && playbackState.positionSec >= b) {
            onSeekTo(a)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PixelBadge(text = formatSec(playbackState.positionSec))
                        Spacer(Modifier.width(8.dp))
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
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = loopStartSec != null,
                            onClick = {
                                if (loopStartSec == null) {
                                    loopStartSec = playbackState.positionSec
                                } else {
                                    loopStartSec = null
                                    loopEndSec = null
                                }
                            },
                            label = {
                                Text(loopStartSec?.let { "시작 ${formatSec(it)}" } ?: "반복 A")
                            }
                        )
                        FilterChip(
                            selected = loopEndSec != null,
                            onClick = {
                                val a = loopStartSec ?: return@FilterChip
                                if (playbackState.positionSec > a) {
                                    loopEndSec = playbackState.positionSec
                                } else {
                                    loopEndSec = null
                                }
                            },
                            label = {
                                Text(loopEndSec?.let { "끝 ${formatSec(it)}" } ?: "반복 B")
                            }
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    listOf(1.0f, 1.25f, 1.5f, 2.0f).forEach { rate ->
                        FilterChip(
                            selected = playbackState.playbackRate == rate,
                            onClick = { onSetRate(rate) },
                            label = { Text("${rate}x") }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        label = { Text("${formatSec(playbackState.positionSec)} 메모 입력") }
                    )
                    Button(
                        onClick = {
                            onAddNote(noteInput, playbackState.positionSec)
                            noteInput = ""
                        },
                        enabled = noteInput.isNotBlank()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "메모 저장")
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
                        text = "STUDY MODE",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "영상을 공부하듯 쪼개서 볼 수 있는 학습 화면이야.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "1) 홈에서 영상 카드를 눌러 재생\n2) '반복 A' → '반복 B'로 구간 반복 설정\n3) 지금 시점에 메모를 적으면 눌러서 바로 이동!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(onClick = onGoHome) {
                        Text("홈에서 영상 고르기")
                    }
                }
            }
        }

        val displayedNotes = if (current != null) notesForVideo else allNotes
        Text(
            text = if (current != null) {
                "이 영상 메모 (${displayedNotes.size})"
            } else {
                "전체 저장 메모 (${displayedNotes.size})"
            },
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )

        if (displayedNotes.isEmpty()) {
            // Helpful preview examples so empty state doesn't look broken!
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "예시 메모 미리보기",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ExampleNoteCard("01:24", "핵심 개념 정의 — 다시 듣기 추천")
                ExampleNoteCard("05:10", "실습 코드 예제 시작 지점")
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(displayedNotes, key = { it.id }) { note ->
                    PixelCard(
                        modifier = Modifier.fillMaxWidth(),
                        shadowOffset = 3.dp,
                        onClick = if (current != null) { { onSeekTo(note.timestampSec) } } else null
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PixelBadge(text = formatSec(note.timestampSec))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = note.content,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (current == null && note.videoTitle.isNotBlank()) {
                                    Text(
                                        text = note.videoTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteNote(note.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "메모 삭제")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExampleNoteCard(time: String, text: String) {
    androidx.compose.material3.Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PixelBadge(
                text = "예시 · $time",
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
