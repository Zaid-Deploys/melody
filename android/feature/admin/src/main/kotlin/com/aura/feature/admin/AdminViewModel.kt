package com.aura.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aura.domain.model.AdminStats
import com.aura.domain.repository.AdminRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class AdminUiState(
    val stats: AdminStats = AdminStats(),
    val isLoadingStats: Boolean = true,
    val isUploading: Boolean = false,
    val uploadSuccessMessage: String? = null,
    val error: String? = null,
)

@HiltViewModel
class AdminViewModel @Inject constructor(
    private val adminRepository: AdminRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    init {
        loadStats()
    }

    fun loadStats() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingStats = true, error = null) }
            val result = adminRepository.getAdminStats()
            if (result.isSuccess) {
                _uiState.update { it.copy(stats = result.getOrThrow(), isLoadingStats = false) }
            } else {
                _uiState.update {
                    it.copy(
                        isLoadingStats = false,
                        error = result.exceptionOrNull()?.message ?: "Failed to load admin stats",
                    )
                }
            }
        }
    }

    fun uploadSong(
        title: String,
        artistId: String,
        genre: String?,
        language: String?,
        audioFile: File,
        artworkFile: File? = null,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUploading = true, uploadSuccessMessage = null, error = null) }
            val result = adminRepository.uploadSong(title, artistId, genre, language, audioFile, artworkFile)
            if (result.isSuccess) {
                val song = result.getOrThrow()
                _uiState.update {
                    it.copy(
                        isUploading = false,
                        uploadSuccessMessage = "Track '${song.title}' uploaded successfully!",
                    )
                }
                loadStats()
            } else {
                _uiState.update {
                    it.copy(
                        isUploading = false,
                        error = result.exceptionOrNull()?.message ?: "Track upload failed",
                    )
                }
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(uploadSuccessMessage = null, error = null) }
    }
}
