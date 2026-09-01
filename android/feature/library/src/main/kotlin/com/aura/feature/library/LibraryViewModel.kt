package com.aura.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aura.domain.model.Playlist
import com.aura.domain.model.Song
import com.aura.domain.repository.LibraryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LibraryUiState(
    val likedSongs: List<Song> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LibraryUiState())
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    init {
        loadLibraryData()
    }

    fun loadLibraryData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val likedResult = libraryRepository.getLikedSongs()
            val playlistsResult = libraryRepository.getPlaylists()

            val likedSongs = likedResult.getOrDefault(emptyList())
            val playlists = playlistsResult.getOrDefault(emptyList())

            _uiState.update {
                it.copy(
                    likedSongs = likedSongs,
                    playlists = playlists,
                    isLoading = false,
                    error = if (likedResult.isFailure && playlistsResult.isFailure) "Failed to load library" else null,
                )
            }
        }
    }

    fun createPlaylist(title: String, description: String? = null) {
        viewModelScope.launch {
            val result = libraryRepository.createPlaylist(title, description)
            if (result.isSuccess) {
                loadLibraryData()
            }
        }
    }
}
