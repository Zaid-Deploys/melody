package com.aura.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aura.domain.model.SearchResult
import com.aura.domain.repository.SearchRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

import com.aura.domain.model.Artist

data class SearchUiState(
    val query: String = "",
    val selectedGenre: String? = null,
    val selectedLanguage: String? = null,
    val initialArtists: List<Artist> = emptyList(),
    val searchResult: SearchResult = SearchResult(),
    val isLoading: Boolean = false,
    val error: String? = null,
)

@OptIn(FlowPreview::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchRepository: SearchRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private val searchQuery = MutableStateFlow("")

    init {
        viewModelScope.launch {
            loadInitialArtists()
            searchQuery
                .debounce(300L)
                .distinctUntilChanged()
                .collect { query ->
                    executeSearch(query, _uiState.value.selectedGenre, _uiState.value.selectedLanguage)
                }
        }
    }

    private suspend fun loadInitialArtists() {
        searchRepository.getArtists().onSuccess { artists ->
            _uiState.update { it.copy(initialArtists = artists) }
        }
    }

    fun onQueryChanged(newQuery: String) {
        _uiState.update { it.copy(query = newQuery) }
        searchQuery.value = newQuery
    }

    fun onGenreSelected(genre: String?) {
        val newGenre = if (_uiState.value.selectedGenre == genre) null else genre
        _uiState.update { it.copy(selectedGenre = newGenre) }
        executeSearch(_uiState.value.query, newGenre, _uiState.value.selectedLanguage)
    }

    fun onLanguageSelected(language: String?) {
        val newLang = if (_uiState.value.selectedLanguage == language) null else language
        _uiState.update { it.copy(selectedLanguage = newLang) }
        executeSearch(_uiState.value.query, _uiState.value.selectedGenre, newLang)
    }

    fun clearSearch() {
        onQueryChanged("")
    }

    private fun executeSearch(query: String, genre: String?, language: String?) {
        if (query.isBlank() && genre == null && language == null) {
            _uiState.update { it.copy(searchResult = SearchResult(), isLoading = false, error = null) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val result = searchRepository.search(query, genre, language)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        searchResult = result.getOrThrow(),
                        isLoading = false,
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = result.exceptionOrNull()?.message ?: "Search failed",
                    )
                }
            }
        }
    }
}
