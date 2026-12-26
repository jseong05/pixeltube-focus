package com.pixeltube.focus.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.pixeltube.focus.data.model.VideoItem
import com.pixeltube.focus.ui.FocusHomeUiState
import com.pixeltube.focus.ui.components.PixelBadge
import com.pixeltube.focus.ui.components.PixelCard
import com.pixeltube.focus.ui.theme.AppThemeMode

@Composable
fun FocusHomeScreen(
    state: FocusHomeUiState,
    currentTheme: AppThemeMode,
    onCycleTheme: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onSelectGroup: (String?) -> Unit,
    onToggleHideShorts: () -> Unit,
    onToggleUnwatchedOnly: () -> Unit,
    onRefreshRss: () -> Unit,
    onAddChannel: (channelId: String, title: String, groupId: String?) -> Unit,
    onPlayVideo: (VideoItem) -> Unit,
    onEnqueue: (VideoItem) -> Unit,
    onToggleWatched: (VideoItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        // Header + quick actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "FOCUS FEED",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    PixelBadge(text = currentTheme.label)
                }
                Text(
                    text = state.accountLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row {
                IconButton(onClick = onCycleTheme) {
                    Icon(Icons.Default.Palette, contentDescription = "테마 전환")
                }
                IconButton(onClick = onReplayOnboarding) {
                    Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "온보딩 다시 보기")
                }
                IconButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "채널 추가")
                }
                IconButton(onClick = onRefreshRss, enabled = !state.isRefreshing) {
                    Icon(Icons.Default.Refresh, contentDescription = "RSS 새로고침")
                }
            }
        }

        // Group filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = state.selectedGroupId == null,
                    onClick = { onSelectGroup(null) },
                    label = { Text("전체") }
                )
            }
            items(state.groups, key = { it.id }) { group ->
                FilterChip(
                    selected = state.selectedGroupId == group.id,
                    onClick = { onSelectGroup(group.id) },
                    label = { Text(group.name) }
                )
            }
        }

        // Focus toggles
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = state.hideShorts,
                onClick = onToggleHideShorts,
                label = { Text("쇼츠 숨김") }
            )
            FilterChip(
                selected = state.unwatchedOnly,
                onClick = onToggleUnwatchedOnly,
                label = { Text("안 본 영상") }
            )
        }

        if (state.statusMessage != null) {
            Text(
                text = state.statusMessage,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        if (state.videos.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("표시할 영상이 없어.", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onRefreshRss) {
                    Text("RSS 새로고침")
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.videos, key = { it.videoId }) { video ->
                    VideoFeedCard(
                        video = video,
                        onPlay = { onPlayVideo(video) },
                        onEnqueue = { onEnqueue(video) },
                        onToggleWatched = { onToggleWatched(video) }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddChannelDialog(
            defaultGroupId = state.selectedGroupId ?: state.groups.firstOrNull()?.id,
            onDismiss = { showAddDialog = false },
            onConfirm = { id, title, groupId ->
                onAddChannel(id, title, groupId)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun VideoFeedCard(
    video: VideoItem,
    onPlay: () -> Unit,
    onEnqueue: () -> Unit,
    onToggleWatched: () -> Unit
) {
    PixelCard(
        modifier = Modifier.fillMaxWidth(),
        shadowOffset = 3.dp,
        onClick = onPlay
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = video.thumbnailUrl,
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(120.dp)
                    .height(68.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = if (video.isWatched) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = buildString {
                        append(video.channelTitle)
                        if (video.isShort) append(" · SHORTS")
                        if (video.lastPositionSec > 0) append(" · ${formatSec(video.lastPositionSec)}")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column {
                IconButton(onClick = onEnqueue) {
                    Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = "큐 추가")
                }
                IconButton(onClick = onToggleWatched) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = "시청 완료 토글",
                        tint = if (video.isWatched) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AddChannelDialog(
    defaultGroupId: String?,
    onDismiss: () -> Unit,
    onConfirm: (channelId: String, title: String, groupId: String?) -> Unit
) {
    var channelId by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("RSS 채널 추가") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = channelId,
                    onValueChange = { channelId = it },
                    label = { Text("채널 ID (UC...)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("표시 이름 (선택)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(channelId, title, defaultGroupId) },
                enabled = channelId.isNotBlank()
            ) {
                Text("추가")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("취소")
            }
        }
    )
}

internal fun formatSec(sec: Int): String {
    val safe = sec.coerceAtLeast(0)
    val h = safe / 3600
    val m = (safe % 3600) / 60
    val s = safe % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}
