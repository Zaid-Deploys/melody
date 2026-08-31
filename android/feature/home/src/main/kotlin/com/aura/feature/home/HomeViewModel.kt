package com.aura.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aura.domain.model.Song
import com.aura.domain.repository.SongRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for the Home screen. Loads the song catalog from the AURA
 * server via the SongRepository interface — it doesn't know or care
 * whether the data came from a local cache, an AWS server, or a Samsung
 * J7 sitting in the same room.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val songRepository: SongRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadSongs()
    }

    fun loadSongs() {
        viewModelScope.launch {
            _uiState.value = HomeUiState.Loading
            songRepository.getSongs(cursor = null, limit = 50)
                .onSuccess { songs ->
                    if (songs.isEmpty()) {
                        _uiState.value = HomeUiState.Empty
                    } else {
                        _uiState.value = HomeUiState.Success(songs)
                    }
                }
                .onFailure { error ->
                    _uiState.value = HomeUiState.Error(
                        message = error.localizedMessage ?: "Failed to load songs"
                    )
                }
        }
    }
}

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data object Empty : HomeUiState
    data class Success(val songs: List<Song>) : HomeUiState
    data class Error(val message: String) : HomeUiState
}
