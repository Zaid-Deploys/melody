package com.aura.feature.playerscreen

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.aura.core.designsystem.AuraColors
import com.aura.domain.model.Lyrics

@Composable
fun PlayerScreen(
    songId: String? = null,
    onBackClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: PlayerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showLyricsView by remember { mutableStateOf(false) }

    LaunchedEffect(songId) {
        if (songId != null) viewModel.play(songId)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is PlayerEvent.Error -> snackbarHostState.showSnackbar(event.message)
                is PlayerEvent.Info -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AmbientBackground(artworkUrl = uiState.currentSong?.artworkUrl)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top Bar with Collapse Button & Lyrics Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Collapse Player",
                        tint = AuraColors.PrimaryText,
                        modifier = Modifier.size(28.dp),
                    )
                }

                Text(
                    text = if (showLyricsView) "Synchronized Lyrics" else "Now Playing",
                    color = AuraColors.SecondaryText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )

                IconButton(onClick = { showLyricsView = !showLyricsView }) {
                    Icon(
                        imageVector = Icons.Default.Subtitles,
                        contentDescription = "Toggle Lyrics",
                        tint = if (showLyricsView) AuraColors.Accent else AuraColors.SecondaryText,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Main Display: Artwork OR Synchronized Lyrics View
            if (showLyricsView) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    SynchronizedLyricsView(
                        lyrics = uiState.lyrics,
                        activeIndex = uiState.activeLyricIndex,
                        onSeekToTimestamp = viewModel::seekTo,
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(16.dp))
                ArtworkCard(
                    artworkUrl = uiState.currentSong?.artworkUrl,
                    isPlaying = uiState.isPlaying,
                    isBuffering = uiState.isBuffering,
                )
                Spacer(modifier = Modifier.height(24.dp))
            }

            // Title + Artist
            Text(
                text = uiState.currentSong?.title ?: "Not playing",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = AuraColors.PrimaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = uiState.currentSong?.artistName?.ifBlank { "Unknown Artist" }
                    ?: "Select a track to play",
                style = MaterialTheme.typography.bodyLarge,
                color = AuraColors.SecondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Seek slider
            SeekBar(
                positionMs = uiState.positionMs,
                durationMs = uiState.durationMs,
                onSeek = viewModel::seekTo,
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Playback controls
            PlaybackControls(
                isPlaying = uiState.isPlaying,
                isLiked = uiState.currentSong?.isLiked ?: false,
                isDownloaded = uiState.isDownloaded,
                isDownloading = uiState.isDownloading,
                shuffleMode = uiState.shuffleMode,
                onPlayPause = viewModel::playPause,
                onSkipNext = viewModel::skipNext,
                onSkipPrevious = viewModel::skipPrevious,
                onToggleShuffle = viewModel::toggleShuffle,
                onToggleLike = viewModel::toggleLike,
                onToggleDownload = viewModel::toggleDownload,
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun SynchronizedLyricsView(
    lyrics: Lyrics?,
    activeIndex: Int,
    onSeekToTimestamp: (Long) -> Unit,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0) {
            listState.animateScrollToItem(index = activeIndex)
        }
    }

    if (lyrics == null || (lyrics.syncedLines.isEmpty() && lyrics.rawText.isBlank())) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "No synchronized lyrics available",
                color = AuraColors.SecondaryText,
                fontSize = 15.sp,
            )
        }
    } else if (lyrics.syncedLines.isNotEmpty()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(vertical = 40.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            itemsIndexed(lyrics.syncedLines) { index, line ->
                val isActive = index == activeIndex
                Text(
                    text = line.text,
                    color = if (isActive) AuraColors.Accent else AuraColors.SecondaryText,
                    fontSize = if (isActive) 22.sp else 16.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSeekToTimestamp(line.timestampMs) }
                        .padding(vertical = 4.dp),
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = lyrics.rawText,
                color = AuraColors.PrimaryText,
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun AmbientBackground(artworkUrl: String?) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (artworkUrl != null) {
            AsyncImage(
                model = artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(radius = 60.dp)
                    .scale(1.2f),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            AuraColors.Background.copy(alpha = 0.85f),
                            AuraColors.Background.copy(alpha = 0.98f),
                        ),
                    ),
                ),
        )
    }
}

@Composable
private fun ArtworkCard(
    artworkUrl: String?,
    isPlaying: Boolean,
    isBuffering: Boolean,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by if (isPlaying && !isBuffering) {
        infiniteTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.03f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "scale",
        )
    } else {
        remember { mutableFloatStateOf(1.0f) }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth(0.85f)
            .aspectRatio(1f)
            .scale(pulseScale)
            .clip(RoundedCornerShape(24.dp))
            .background(AuraColors.Surface)
            .border(2.dp, AuraColors.DividerBorder, RoundedCornerShape(24.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (artworkUrl != null) {
            AsyncImage(
                model = artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = AuraColors.SecondaryText,
                modifier = Modifier.size(96.dp),
            )
        }

        if (isBuffering) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = AuraColors.Accent)
            }
        }
    }
}

@Composable
private fun SeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
) {
    var isUserSeeking by remember { mutableStateOf(false) }
    var userPositionMs by remember { mutableFloatStateOf(0f) }

    val currentMs = if (isUserSeeking) userPositionMs.toLong() else positionMs
    val progress = if (durationMs > 0) (currentMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = progress,
            onValueChange = { percent ->
                isUserSeeking = true
                userPositionMs = percent * durationMs
            },
            onValueChangeFinished = {
                onSeek(userPositionMs.toLong())
                isUserSeeking = false
            },
            colors = SliderDefaults.colors(
                thumbColor = AuraColors.Accent,
                activeTrackColor = AuraColors.Accent,
                inactiveTrackColor = AuraColors.DividerBorder,
            ),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatMs(currentMs),
                style = MaterialTheme.typography.bodySmall,
                color = AuraColors.SecondaryText,
            )
            Text(
                text = formatMs(durationMs),
                style = MaterialTheme.typography.bodySmall,
                color = AuraColors.SecondaryText,
            )
        }
    }
}

@Composable
private fun PlaybackControls(
    isPlaying: Boolean,
    isLiked: Boolean,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    shuffleMode: com.aura.player.ShuffleMode,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleDownload: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onToggleShuffle) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle",
                    tint = when (shuffleMode) {
                        com.aura.player.ShuffleMode.OFF -> AuraColors.SecondaryText
                        com.aura.player.ShuffleMode.STANDARD -> AuraColors.Accent
                        com.aura.player.ShuffleMode.SMART -> AuraColors.Accent
                    },
                    modifier = Modifier.size(24.dp),
                )
                if (shuffleMode == com.aura.player.ShuffleMode.SMART) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(AuraColors.Accent)
                            .align(Alignment.TopEnd),
                    )
                }
            }
        }

        IconButton(onClick = onSkipPrevious) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = "Previous",
                tint = AuraColors.PrimaryText,
                modifier = Modifier.size(36.dp),
            )
        }

        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(AuraColors.ButtonBg)
                .clickable(onClick = onPlayPause),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = AuraColors.ButtonContent,
                modifier = Modifier.size(36.dp),
            )
        }

        IconButton(onClick = onSkipNext) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "Next",
                tint = AuraColors.PrimaryText,
                modifier = Modifier.size(36.dp),
            )
        }

        IconButton(onClick = onToggleLike) {
            Icon(
                imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (isLiked) "Unlike" else "Like",
                tint = if (isLiked) AuraColors.Accent else AuraColors.SecondaryText,
                modifier = Modifier.size(28.dp),
            )
        }

        IconButton(onClick = onToggleDownload) {
            if (isDownloading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = AuraColors.Accent,
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(
                    imageVector = if (isDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                    contentDescription = if (isDownloaded) "Downloaded" else "Download",
                    tint = if (isDownloaded) AuraColors.Accent else AuraColors.SecondaryText,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSecs = (ms / 1000).coerceAtLeast(0)
    val mins = totalSecs / 60
    val secs = totalSecs % 60
    return String.format("%d:%02d", mins, secs)
}
