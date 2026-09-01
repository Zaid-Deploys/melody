package com.aura.feature.playerscreen

import android.content.ComponentName
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.aura.domain.model.Lyrics
import com.aura.domain.model.Song
import com.aura.domain.repository.LyricsRepository
import com.aura.domain.usecase.GetSongUseCase
import com.aura.domain.usecase.GetStreamUrlUseCase
import com.aura.player.AuraQueueManager
import com.aura.player.PlaybackService
import com.google.common.util.concurrent.MoreExecutors
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for the full-screen player. Controls playback via [MediaController]
 * (the Media3-recommended pattern — no direct service binding from UI layer).
 *
 * Playback state is sourced from [AuraQueueManager.playbackState] (a singleton
 * StateFlow updated by [PlaybackService]) so this ViewModel shares the same
 * ground truth as [MainViewModel] (which drives the mini-bar).
 */
@HiltViewModel
class PlayerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val queueManager: AuraQueueManager,
    private val getStreamUrlUseCase: GetStreamUrlUseCase,
    private val getSongUseCase: GetSongUseCase,
    private val lyricsRepository: LyricsRepository,
) : ViewModel() {

    // ─── Lyrics State ──────────────────────────────────────────────────────
    private val _lyricsState = MutableStateFlow<Lyrics?>(null)
    val lyricsState: StateFlow<Lyrics?> = _lyricsState.asStateFlow()

    private var currentLyricsSongId: String? = null

    // ─── UI State ─────────────────────────────────────────────────────────

    val uiState: StateFlow<PlayerUiState> = queueManager.playbackState
        .map { ps ->
            val pos = queueManager.getCurrentPositionMs()
            val song = ps.currentSong

            if (song != null && song.id != currentLyricsSongId) {
                currentLyricsSongId = song.id
                loadLyrics(song.id)
            }

            val currentLyrics = _lyricsState.value
            val activeIndex = computeActiveLyricIndex(currentLyrics, pos)

            PlayerUiState(
                currentSong = song,
                isPlaying = ps.isPlaying,
                isBuffering = ps.isBuffering,
                shuffleEnabled = ps.shuffleEnabled,
                shuffleMode = ps.shuffleMode,
                positionMs = pos,
                durationMs = ps.currentSong?.durationMs ?: 0L,
                lyrics = currentLyrics,
                activeLyricIndex = activeIndex,
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlayerUiState())

    // One-shot events (errors, toasts) — SharedFlow, not StateFlow
    private val _events = MutableSharedFlow<PlayerEvent>()
    val events: SharedFlow<PlayerEvent> = _events.asSharedFlow()

    // ─── MediaController ──────────────────────────────────────────────────

    private var mediaController: MediaController? = null

    init {
        buildMediaController()
    }

    private fun buildMediaController() {
        val sessionToken = SessionToken(
            context,
            ComponentName(context, PlaybackService::class.java),
        )
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        future.addListener(
            { mediaController = future.get() },
            MoreExecutors.directExecutor(),
        )
    }

    override fun onCleared() {
        mediaController?.release()
        super.onCleared()
    }

    // ─── Playback commands ────────────────────────────────────────────────

    /**
     * Fetch [songId]'s stream URL and start playback. If the stream URL
     * endpoint isn't available yet (Phase 9 stub), emit an error event
     * so the UI can surface a toast — never crash.
     */
    fun play(songId: String) {
        viewModelScope.launch {
            val songResult = getSongUseCase(songId)
            val song = songResult.getOrElse {
                _events.emit(PlayerEvent.Error("Could not load song info"))
                return@launch
            }

            val urlResult = getStreamUrlUseCase(songId)
            val url = urlResult.getOrElse {
                // Stream endpoint not live yet (Phase 9) — surface graceful error
                _events.emit(
                    PlayerEvent.Error(
                        "Streaming not available yet — server endpoint coming in Phase 9"
                    )
                )
                return@launch
            }

            queueManager.playSingle(song, url)
        }
    }

    fun playPause() = queueManager.playPause()

    fun seekTo(positionMs: Long) = queueManager.seekTo(positionMs)

    fun skipNext() = queueManager.skipNext()

    fun skipPrevious() = queueManager.skipPrevious()

    fun toggleShuffle() = queueManager.toggleShuffle()

    private fun loadLyrics(songId: String) {
        viewModelScope.launch {
            val result = lyricsRepository.getLyrics(songId)
            if (result.isSuccess) {
                _lyricsState.value = result.getOrNull()
            } else {
                _lyricsState.value = null
            }
        }
    }

    private fun computeActiveLyricIndex(lyrics: Lyrics?, currentPositionMs: Long): Int {
        if (lyrics == null || lyrics.syncedLines.isEmpty()) return -1
        var activeIndex = -1
        for (i in lyrics.syncedLines.indices) {
            if (lyrics.syncedLines[i].timestampMs <= currentPositionMs) {
                activeIndex = i
            } else {
                break
            }
        }
        return activeIndex
    }
}

data class PlayerUiState(
    val currentSong: Song? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val shuffleMode: com.aura.player.ShuffleMode = com.aura.player.ShuffleMode.OFF,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val lyrics: Lyrics? = null,
    val activeLyricIndex: Int = -1,
)

sealed interface PlayerEvent {
    data class Error(val message: String) : PlayerEvent
}
