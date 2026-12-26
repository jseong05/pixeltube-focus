package com.pixeltube.focus.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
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
    onSearchQueryChanged: (String) -> Unit,
    onExecuteSearch: () -> Unit,
    onClearSearch: () -> Unit,
    onRefreshRss: () -> Unit,
    onAddChannel: (channelId: String, title: String, groupId: String?) -> Unit,
    onSubscribeFromSearch: (VideoItem) -> Unit,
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
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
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
                    Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "사용법 / 온보딩")
                }
                IconButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "채널 추가")
                }
                IconButton(onClick = onRefreshRss, enabled = !state.isRefreshing) {
                    Icon(Icons.Default.Refresh, contentDescription = "RSS 새로고침")
                }
            }
        }

        // YouTube search / direct link bar
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchQueryChanged,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            singleLine = true,
            placeholder = {
                Text(
                    "유튜브 검색 또는 링크 붙여넣기...",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = "검색")
            },
            trailingIcon = {
                if (state.searchQuery.isNotBlank() || state.isSearchMode) {
                    Row {
                        IconButton(onClick = onExecuteSearch) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "검색 실행")
                        }
                        IconButton(onClick = onClearSearch) {
                            Icon(Icons.Default.Close, contentDescription = "검색 닫기")
                        }
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onExecuteSearch() })
        )

        if (state.isSearching || state.isRefreshing) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )
        }

        // Hide group chips when viewing live YouTube search results
        if (!state.isSearchMode) {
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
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
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "검색 결과 (${state.searchResults.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                TextButton(onClick = onClearSearch) {
                    Text("구독 피드로 돌아가기")
                }
            }
        }

        if (state.statusMessage != null) {
            Text(
                text = state.statusMessage,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )
        }

        val itemsToShow = if (state.isSearchMode) state.searchResults else state.videos
        if (itemsToShow.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (state.isSearchMode) "검색 결과가 없어요." else "표시할 영상이 없어요.",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = if (state.isSearchMode) onClearSearch else onRefreshRss
                ) {
                    Text(if (state.isSearchMode) "피드로 돌아가기" else "RSS 새로고침")
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(itemsToShow, key = { it.videoId }) { video ->
                    VideoFeedCard(
                        video = video,
                        isSearchResult = state.isSearchMode,
                        isSubscribed = video.channelId in state.subscribedChannelIds,
                        onSubscribe = { onSubscribeFromSearch(video) },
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
    isSearchResult: Boolean,
    isSubscribed: Boolean,
    onSubscribe: () -> Unit,
    onPlay: () -> Unit,
    onEnqueue: () -> Unit,
    onToggleWatched: () -> Unit
) {
    PixelCard(
        modifier = Modifier.fillMaxWidth(),
        shadowOffset = 3.dp,
        onClick = onPlay
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(126.dp)
                        .height(71.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    SubcomposeAsyncImage(
                        model = video.thumbnailUrl,
                        contentDescription = video.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        loading = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("...", style = MaterialTheme.typography.labelMedium)
                            }
                        },
                        error = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    )

                    val badgeText = when {
                        video.isShort -> "SHORTS"
                        video.durationSec > 0 -> formatSec(video.durationSec)
                        else -> "LIVE / STREAM"
                    }
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .background(Color.Black.copy(alpha = 0.72f), MaterialTheme.shapes.small)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }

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
                            if (!isSearchResult) {
                                append(" · ")
                                append(formatRelativeTime(video.publishedAtMillis))
                            }
                            if (video.lastPositionSec > 0) {
                                append(" · 이어보기 ${formatSec(video.lastPositionSec)}")
                            }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Thumb-friendly grouped action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEnqueue,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.PlaylistAdd,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("큐 추가", style = MaterialTheme.typography.labelMedium)
                }

                if (isSearchResult && video.channelId.startsWith("UC")) {
                    OutlinedButton(
                        onClick = onSubscribe,
                        enabled = !isSubscribed,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            if (isSubscribed) Icons.Default.CheckCircle else Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isSubscribed) "구독 중" else "채널 구독",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onToggleWatched,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (video.isWatched) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (video.isWatched) "완료됨" else "시청 완료",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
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
                Text(
                    "유튜브 채널 ID(UC로 시작하는 값)를 넣으면 API 키 없이 최신 영상을 가져와.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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

internal fun formatRelativeTime(epochMillis: Long): String {
    val diffMin = ((System.currentTimeMillis() - epochMillis) / 60_000L).coerceAtLeast(0L)
    return when {
        diffMin < 1 -> "방금 전"
        diffMin < 60 -> "${diffMin}분 전"
        diffMin < 1440 -> "${diffMin / 60}시간 전"
        else -> "${diffMin / 1440}일 전"
    }
}
