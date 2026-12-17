package com.aura.feature.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.aura.core.designsystem.AuraColors
import com.aura.domain.model.Album
import com.aura.domain.model.Artist
import com.aura.domain.model.Song

val POPULAR_GENRES = listOf("Pop", "Rock", "Hip-Hop", "Electronic", "Jazz", "Classical", "Ambient")
val POPULAR_LANGUAGES = listOf("English", "Spanish", "Hindi", "Japanese", "French")

@Composable
fun SearchScreen(
    modifier: Modifier = Modifier,
    onSongClick: (String) -> Unit = {},
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AuraColors.Background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            // Header
            Text(
                text = "Search",
                color = AuraColors.PrimaryText,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Spotify-style Search Bar Input
            OutlinedTextField(
                value = uiState.query,
                onValueChange = viewModel::onQueryChanged,
                placeholder = {
                    Text(
                        text = "What do you want to listen to?",
                        color = Color(0xFF535353),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = Color(0xFF121212),
                        modifier = Modifier.size(24.dp),
                    )
                },
                trailingIcon = {
                    if (uiState.query.isNotEmpty()) {
                        IconButton(onClick = viewModel::clearSearch) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear",
                                tint = Color(0xFF121212),
                            )
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color.White,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedTextColor = Color(0xFF121212),
                    unfocusedTextColor = Color(0xFF121212),
                    cursorColor = Color(0xFF121212),
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Filter Chips (Genre & Language)
            Text(
                text = "Genres & Languages",
                color = AuraColors.SecondaryText,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(6.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(POPULAR_GENRES) { genre ->
                    val isSelected = uiState.selectedGenre == genre
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.onGenreSelected(genre) },
                        label = { Text(genre, fontSize = 12.sp) },
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = AuraColors.ChipBorder,
                            selectedBorderColor = AuraColors.Accent,
                        ),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AuraColors.Accent,
                            selectedLabelColor = AuraColors.Background,
                            containerColor = Color.Transparent,
                            labelColor = AuraColors.ChipText,
                        ),
                    )
                }
                items(POPULAR_LANGUAGES) { lang ->
                    val isSelected = uiState.selectedLanguage == lang
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.onLanguageSelected(lang) },
                        label = { Text(lang, fontSize = 12.sp) },
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = AuraColors.ChipBorder,
                            selectedBorderColor = AuraColors.Accent,
                        ),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AuraColors.Accent,
                            selectedLabelColor = AuraColors.Background,
                            containerColor = Color.Transparent,
                            labelColor = AuraColors.ChipText,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Search Content
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = AuraColors.Accent)
                }
            } else if (uiState.query.isBlank() && uiState.selectedGenre == null && uiState.selectedLanguage == null) {
                EmptySearchState(
                    initialArtists = uiState.initialArtists,
                    onArtistClick = { viewModel.onQueryChanged(it.name) },
                )
            } else if (uiState.searchResult.songs.isEmpty() && uiState.searchResult.artists.isEmpty() && uiState.searchResult.albums.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No results found for your search",
                        color = AuraColors.SecondaryText,
                        fontSize = 15.sp,
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    // Artists Section
                    if (uiState.searchResult.artists.isNotEmpty()) {
                        item {
                            Text(
                                text = "Artists",
                                color = AuraColors.PrimaryText,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(uiState.searchResult.artists) { artist ->
                                    ArtistItem(
                                        artist = artist,
                                        onClick = { viewModel.onQueryChanged(artist.name) },
                                    )
                                }
                            }
                        }
                    }

                    // Songs Section
                    if (uiState.searchResult.songs.isNotEmpty()) {
                        item {
                            Text(
                                text = "Songs",
                                color = AuraColors.PrimaryText,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        items(uiState.searchResult.songs) { song ->
                            SearchSongRow(song = song, onSongClick = { onSongClick(song.id) })
                        }
                    }

                    // Albums Section
                    if (uiState.searchResult.albums.isNotEmpty()) {
                        item {
                            Text(
                                text = "Albums",
                                color = AuraColors.PrimaryText,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(uiState.searchResult.albums) { album ->
                                    AlbumItem(album = album)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptySearchState(
    initialArtists: List<Artist> = emptyList(),
    onArtistClick: (Artist) -> Unit = {},
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 24.dp),
        ) {
            if (initialArtists.isNotEmpty()) {
                Text(
                    text = "Featured Artists",
                    color = AuraColors.PrimaryText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(initialArtists) { artist ->
                        ArtistItem(artist = artist, onClick = { onArtistClick(artist) })
                    }
                }
                Spacer(modifier = Modifier.height(36.dp))
            }

            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = AuraColors.SecondaryText.copy(alpha = 0.5f),
                modifier = Modifier.size(56.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Explore Music & Catalog",
                color = AuraColors.PrimaryText,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Type a track name, select an artist, or filter by genre",
                color = AuraColors.SecondaryText,
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
private fun SearchSongRow(
    song: Song,
    onSongClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AuraColors.Surface)
            .clickable(onClick = onSongClick)
            .padding(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(AuraColors.InputBg),
            contentAlignment = Alignment.Center,
        ) {
            if (!song.artworkUrl.isNullOrEmpty()) {
                AsyncImage(
                    model = song.artworkUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = AuraColors.Accent,
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                color = AuraColors.SurfaceText,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Text(
                text = "${song.artistName} • ${song.genre ?: "Unknown"}",
                color = AuraColors.SecondaryText,
                fontSize = 12.sp,
                maxLines = 1,
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(AuraColors.ButtonBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "Play",
                tint = AuraColors.ButtonContent,
            )
        }
    }
}

@Composable
private fun ArtistItem(
    artist: Artist,
    onClick: () -> Unit = {},
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(84.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(AuraColors.Surface),
            contentAlignment = Alignment.Center,
        ) {
            if (!artist.imageUrl.isNullOrEmpty()) {
                AsyncImage(
                    model = artist.imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = AuraColors.Accent,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = artist.name,
            color = AuraColors.SurfaceText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun AlbumItem(album: Album) {
    Column(
        modifier = Modifier.width(100.dp),
    ) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(AuraColors.Surface),
            contentAlignment = Alignment.Center,
        ) {
            if (!album.artworkUrl.isNullOrEmpty()) {
                AsyncImage(
                    model = album.artworkUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = AuraColors.Accent,
                    modifier = Modifier.size(36.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = album.title,
            color = AuraColors.SurfaceText,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

