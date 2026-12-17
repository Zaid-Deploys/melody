package com.aura.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.aura.core.designsystem.AuraColors
import com.aura.domain.model.Artist
import com.aura.domain.model.Song
import kotlinx.coroutines.delay

/**
 * Home screen — AURA rich music hub.
 * Displays category pills, featured carousels, artist avatars with photos,
 * and structured recommendation sections styled consistently with AURA palette.
 */
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    onSongClick: (songId: String) -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AuraColors.Background),
    ) {
        when (val state = uiState) {
            is HomeUiState.Loading -> LoadingState()
            is HomeUiState.Empty -> EmptyState(onRetry = viewModel::loadSongs)
            is HomeUiState.Error -> ErrorState(
                message = state.message,
                onRetry = viewModel::loadSongs,
            )
            is HomeUiState.Success -> SongCatalog(
                songs = state.songs,
                artists = state.artists,
                selectedArtist = state.selectedArtist,
                artistSongs = state.artistSongs,
                selectedCategory = state.selectedCategory,
                categories = state.categories,
                onCategoryClick = viewModel::selectCategory,
                onArtistClick = viewModel::selectArtist,
                onClearArtist = { viewModel.selectArtist(null) },
                onSongClick = onSongClick,
            )
        }
    }
}

// ─── Loading State ───────────────────────────────────────────────────────

@Composable
private fun LoadingState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(
                color = AuraColors.Accent,
                strokeWidth = 3.dp,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Loading your music…",
                style = MaterialTheme.typography.bodyMedium,
                color = AuraColors.SecondaryText,
            )
        }
    }
}

// ─── Empty State ─────────────────────────────────────────────────────────

@Composable
private fun EmptyState(onRetry: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.Album,
                contentDescription = null,
                modifier = Modifier.size(72.dp),
                tint = AuraColors.SecondaryText.copy(alpha = 0.5f),
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "No songs yet",
                style = MaterialTheme.typography.titleLarge,
                color = AuraColors.PrimaryText,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Upload some tracks via the admin panel\nand they'll show up here.",
                style = MaterialTheme.typography.bodyMedium,
                color = AuraColors.SecondaryText,
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AuraColors.ButtonBg,
                    contentColor = AuraColors.ButtonContent,
                ),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Refresh")
            }
        }
    }
}

// ─── Error State ─────────────────────────────────────────────────────────

@Composable
private fun ErrorState(message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp),
        ) {
            Text(
                text = "Something went wrong",
                style = MaterialTheme.typography.titleLarge,
                color = AuraColors.Error,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = AuraColors.SecondaryText,
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AuraColors.ButtonBg,
                    contentColor = AuraColors.ButtonContent,
                ),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Try again")
            }
        }
    }
}

// ─── Main Song Catalog ───────────────────────────────────────────────────

@Composable
private fun SongCatalog(
    songs: List<Song>,
    artists: List<Artist>,
    selectedArtist: Artist?,
    artistSongs: List<Song>? = null,
    selectedCategory: String,
    categories: List<String>,
    onCategoryClick: (String) -> Unit,
    onArtistClick: (Artist) -> Unit,
    onClearArtist: () -> Unit,
    onSongClick: (String) -> Unit,
) {
    val displayedSongs = if (selectedArtist != null) {
        artistSongs ?: songs.filter { it.artistName.equals(selectedArtist.name, ignoreCase = true) }
    } else {
        songs
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp), // Space for MiniPlayer bar
    ) {
        // ── Dynamic Time-of-Day Greeting ("Good morning", "Good afternoon", "Good evening", "Good late night") Featured Section ──
        if (selectedArtist == null && songs.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(top = 8.dp, bottom = 20.dp)) {
                    Text(
                        text = getTimeOfDayGreeting(),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = AuraColors.PrimaryText,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        val featuredList = songs.take(6)
                        itemsIndexed(featuredList) { index, song ->
                            NewMusicFridayCard(song = song, index = index, onSongClick = onSongClick)
                        }
                    }
                }
            }
        }

        // ── Featured Artists Row (Circles with Real Photos) ──
        if (artists.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(bottom = 20.dp)) {
                    Text(
                        text = "Featured Artists",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = AuraColors.PrimaryText,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        items(artists) { artist ->
                            val isSelected = selectedArtist == artist
                            ArtistAvatarCard(
                                artist = artist,
                                isSelected = isSelected,
                                onClick = { onArtistClick(artist) },
                            )
                        }
                    }
                }
            }
        }

        // ── "Recommended for You" Horizontal Cards ──
        if (selectedArtist == null && songs.size >= 2) {
            item {
                Column(modifier = Modifier.padding(bottom = 24.dp)) {
                    Text(
                        text = "Recommended for you",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = AuraColors.PrimaryText,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        itemsIndexed(songs.reversed().take(6)) { index, song ->
                            RecommendedCard(song = song, index = index, onSongClick = onSongClick)
                        }
                    }
                }
            }
        }

        // ── Section Header for Filtered Artist Songs / Catalog Songs ──
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (selectedArtist != null) "Songs by ${selectedArtist.name}" else "Popular Tracks",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = AuraColors.PrimaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (selectedArtist != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(AuraColors.Accent.copy(alpha = 0.2f))
                            .clickable { onClearArtist() }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Show All",
                            style = MaterialTheme.typography.labelMedium,
                            color = AuraColors.Accent,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear filter",
                            tint = AuraColors.Accent,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        // ── Song List Items ──
        itemsIndexed(displayedSongs) { index, song ->
            SongListItem(song = song, index = index, onSongClick = onSongClick)
        }
    }
}

// ─── Artist Avatar Card (Round Photo Avatar) ─────────────────────────────

@Composable
private fun ArtistAvatarCard(
    artist: Artist,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val borderColor = if (isSelected) AuraColors.Accent else Color.Transparent
    val backgroundColor = if (isSelected) AuraColors.Accent.copy(alpha = 0.15f) else Color.Transparent

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(96.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(backgroundColor)
            .clickable { onClick() }
            .padding(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(AuraColors.Surface)
                .border(2.5.dp, borderColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (!artist.imageUrl.isNullOrEmpty()) {
                AsyncImage(
                    model = artist.imageUrl,
                    contentDescription = artist.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    AuraColors.Surface,
                                    AuraColors.InputBg,
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = AuraColors.SurfaceText,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = artist.name,
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) AuraColors.Accent else AuraColors.PrimaryText,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 3,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ─── "It's New Music Friday!" Card (Square Banner) ───────────

private val cardGradients = listOf(
    listOf(AuraColors.Surface, AuraColors.Background),
    listOf(AuraColors.ButtonBg, AuraColors.DividerBorder),
    listOf(AuraColors.InputBg, AuraColors.Background),
    listOf(AuraColors.ChipBorder, AuraColors.DividerBorder),
)

@Composable
private fun NewMusicFridayCard(song: Song, index: Int, onSongClick: (String) -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(index * 70L)
        visible = true
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(400)) + slideInVertically(
            initialOffsetY = { it / 4 },
            animationSpec = tween(400),
        ),
    ) {
        Card(
            modifier = Modifier
                .width(168.dp)
                .height(210.dp)
                .clickable { onSongClick(song.id) },
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        ) {
            val gradient = cardGradients[index % cardGradients.size]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.verticalGradient(gradient),
                        shape = RoundedCornerShape(12.dp),
                    ),
            ) {
                if (!song.artworkUrl.isNullOrEmpty()) {
                    AsyncImage(
                        model = song.artworkUrl,
                        contentDescription = song.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.3f),
                                        Color.Black.copy(alpha = 0.8f),
                                    )
                                )
                            )
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        modifier = Modifier
                            .size(60.dp)
                            .align(Alignment.Center),
                        tint = AuraColors.SurfaceText.copy(alpha = 0.4f),
                    )
                }

                // Top Tag: "NEW RELEASE"
                Box(
                    modifier = Modifier
                        .padding(10.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(AuraColors.InputBg)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "NEW RELEASE",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = AuraColors.Accent,
                        fontWeight = FontWeight.Bold,
                    )
                }

                // Bottom Metadata & Play Floating Action
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                        .padding(end = 40.dp),
                ) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = AuraColors.PrimaryText,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = song.artistName.ifBlank { "Melody" },
                        style = MaterialTheme.typography.bodySmall,
                        color = AuraColors.SecondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Play Circle Button
                IconButton(
                    onClick = { onSongClick(song.id) },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(AuraColors.ButtonBg),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play ${song.title}",
                        tint = AuraColors.ButtonContent,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

// ─── "Recommended for you" Card ──────────────────────────────────────────

@Composable
private fun RecommendedCard(song: Song, index: Int, onSongClick: (String) -> Unit) {
    Card(
        modifier = Modifier
            .width(140.dp)
            .clickable { onSongClick(song.id) },
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = AuraColors.Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            // Artwork Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                AuraColors.InputBg,
                                AuraColors.DividerBorder,
                            )
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (!song.artworkUrl.isNullOrEmpty()) {
                    AsyncImage(
                        model = song.artworkUrl,
                        contentDescription = song.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Album,
                        contentDescription = null,
                        tint = AuraColors.SurfaceText.copy(alpha = 0.7f),
                        modifier = Modifier.size(48.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = song.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = AuraColors.SurfaceText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = song.artistName.ifBlank { "Various Artists" },
                style = MaterialTheme.typography.bodySmall,
                color = AuraColors.SecondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ─── Song List Item (Popular Tracks List) ────────────────────────────────

@Composable
private fun SongListItem(song: Song, index: Int, onSongClick: (String) -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(index * 35L)
        visible = true
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(300)) + slideInVertically(
            initialOffsetY = { it / 3 },
            animationSpec = tween(300),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(AuraColors.Surface.copy(alpha = 0.6f))
                .clickable { onSongClick(song.id) }
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Artwork Thumbnail — rounded square
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(AuraColors.InputBg),
                contentAlignment = Alignment.Center,
            ) {
                if (!song.artworkUrl.isNullOrEmpty()) {
                    AsyncImage(
                        model = song.artworkUrl,
                        contentDescription = song.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = AuraColors.Accent,
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Song Title & Details
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = AuraColors.SurfaceText,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = buildSongSubtitle(song),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AuraColors.SecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Duration
            Text(
                text = formatDuration(song.durationMs),
                style = MaterialTheme.typography.labelMedium,
                color = AuraColors.SecondaryText,
            )

            // Play icon button
            IconButton(
                onClick = { onSongClick(song.id) },
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play ${song.title}",
                    tint = AuraColors.Accent,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}

// ─── Utilities ───────────────────────────────────────────────────────────

private fun buildSongSubtitle(song: Song): String {
    val parts = mutableListOf<String>()
    if (song.artistName.isNotBlank()) parts.add(song.artistName)
    val genre = song.genre
    if (genre != null) parts.add(genre)
    val year = song.releaseYear
    if (year != null) parts.add(year.toString())
    return parts.joinToString(" • ").ifEmpty { "Unknown Artist" }
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}

private fun getTimeOfDayGreeting(): String {
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "At late night"
    }
}


