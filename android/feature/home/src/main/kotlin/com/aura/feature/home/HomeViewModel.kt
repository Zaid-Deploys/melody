package com.aura.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aura.domain.model.Artist
import com.aura.domain.model.Song
import com.aura.domain.repository.SearchRepository
import com.aura.domain.repository.SongRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for the Home screen. Loads the song catalog and artists list.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val songRepository: SongRepository,
    private val searchRepository: SearchRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadSongs()
    }

    fun loadSongs() {
        viewModelScope.launch {
            _uiState.value = HomeUiState.Loading
            val songsResult = songRepository.getSongs(cursor = null, limit = 100)
            val artistsResult = searchRepository.getArtists()

            songsResult
                .onSuccess { songs ->
                    if (songs.isEmpty()) {
                        _uiState.value = HomeUiState.Empty
                    } else {
                        val serverArtists = artistsResult.getOrDefault(emptyList())
                        // Fallback: derive artist objects from song metadata if server artists are empty
                        val derivedArtists = songs
                            .map { it.artistName }
                            .filter { it.isNotBlank() }
                            .distinct()
                            .map { name ->
                                serverArtists.find { it.name.equals(name, ignoreCase = true) }
                                    ?: Artist(id = name, name = name, imageUrl = null)
                            }
                        val artistsList = if (serverArtists.isNotEmpty()) serverArtists else derivedArtists

                        _uiState.value = HomeUiState.Success(
                            songs = songs,
                            artists = artistsList,
                            selectedArtist = null,
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.value = HomeUiState.Error(
                        message = error.localizedMessage ?: "Failed to load songs"
                    )
                }
        }
    }

    fun selectCategory(category: String) {
        val current = _uiState.value
        if (current is HomeUiState.Success) {
            _uiState.value = current.copy(selectedCategory = category)
        }
    }

    fun selectArtist(artist: Artist?) {
        val current = _uiState.value
        if (current is HomeUiState.Success) {
            val newSelected = if (current.selectedArtist == artist) null else artist
            _uiState.value = current.copy(selectedArtist = newSelected, artistSongs = null)
            if (newSelected != null) {
                // Fetch this artist's songs from the server: the home page only
                // holds the newest catalog page, so local filtering misses
                // artists whose songs fall outside it.
                viewModelScope.launch {
                    searchRepository.search(query = newSelected.name)
                        .onSuccess { result ->
                            val exact = result.songs.filter {
                                it.artistName.equals(newSelected.name, ignoreCase = true)
                            }
                            val latest = _uiState.value
                            if (latest is HomeUiState.Success && latest.selectedArtist == newSelected) {
                                _uiState.value = latest.copy(artistSongs = exact)
                            }
                        }
                }
            }
        }
    }
}

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data object Empty : HomeUiState
    data class Success(
        val songs: List<Song>,
        val artists: List<Artist> = emptyList(),
        val selectedArtist: Artist? = null,
        val artistSongs: List<Song>? = null,
        val selectedCategory: String = "All",
        val categories: List<String> = listOf("All", "Music", "Podcasts"),
    ) : HomeUiState
    data class Error(val message: String) : HomeUiState
}
