package com.aura.feature.playerscreen

import android.content.ComponentName
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.aura.domain.model.DownloadState
import com.aura.domain.model.Lyrics
import com.aura.domain.model.Song
import com.aura.domain.repository.DownloadRepository
import com.aura.domain.repository.LyricsRepository
import com.aura.domain.repository.SongRepository
import com.aura.domain.usecase.GetSongUseCase
import com.aura.domain.usecase.GetStreamUrlUseCase
import com.aura.player.AuraQueueManager
import com.aura.player.PlaybackService
import com.google.common.util.concurrent.MoreExecutors
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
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
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PlayerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val queueManager: AuraQueueManager,
    private val getStreamUrlUseCase: GetStreamUrlUseCase,
    private val getSongUseCase: GetSongUseCase,
    private val lyricsRepository: LyricsRepository,
    private val songRepository: SongRepository,
    private val downloadRepository: DownloadRepository,
) : ViewModel() {

    // ─── Lyrics State ──────────────────────────────────────────────────────
    private val _lyricsState = MutableStateFlow<Lyrics?>(null)
    val lyricsState: StateFlow<Lyrics?> = _lyricsState.asStateFlow()

    private var currentLyricsSongId: String? = null

    // ─── Download Flow ───────────────────────────────────────────────────
    private val downloadItemFlow = queueManager.playbackState
        .flatMapLatest { ps ->
            val songId = ps.currentSong?.id
            if (songId != null) downloadRepository.getDownloadState(songId) else flowOf(null)
        }

    // ─── UI State ─────────────────────────────────────────────────────────

    private val tickerFlow = flow {
        while (true) {
            emit(Unit)
            delay(500)
        }
    }

    val uiState: StateFlow<PlayerUiState> = combine(
        queueManager.playbackState,
        tickerFlow,
        _lyricsState,
        downloadItemFlow,
    ) { ps, _, lyrics, downloadItem ->
        val pos = queueManager.getCurrentPositionMs()
        val song = ps.currentSong

        ps.error?.let { errorMsg ->
            viewModelScope.launch {
                _events.emit(PlayerEvent.Error(errorMsg))
            }
        }

        if (song != null && song.id != currentLyricsSongId) {
            currentLyricsSongId = song.id
            loadLyrics(song.id)
        }

        val activeIndex = computeActiveLyricIndex(lyrics, pos)
        val isDownloaded = downloadItem?.status == DownloadState.COMPLETED
        val isDownloading = downloadItem?.status == DownloadState.DOWNLOADING || downloadItem?.status == DownloadState.ENQUEUED

        PlayerUiState(
            currentSong = song,
            isPlaying = ps.isPlaying,
            isBuffering = ps.isBuffering,
            shuffleEnabled = ps.shuffleEnabled,
            shuffleMode = ps.shuffleMode,
            positionMs = pos,
            durationMs = ps.currentSong?.durationMs ?: 0L,
            lyrics = lyrics,
            activeLyricIndex = activeIndex,
            isDownloaded = isDownloaded,
            isDownloading = isDownloading,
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
     * Start playback of [songId] within a playlist queue context.
     * Reuses existing queue if [songId] is already present, or fetches catalog songs
     * to form a playable queue. Resolves stream URLs in parallel.
     */
    fun play(songId: String, customQueue: List<Song>? = null) {
        val currentPs = queueManager.playbackState.value
        // If this song is ALREADY playing, don't interrupt or rebuild queue
        if (currentPs.currentSong?.id == songId) {
            return
        }

        viewModelScope.launch {
            val existingQueue = currentPs.queue
            val existingIndex = existingQueue.indexOfFirst { it.id == songId }

            // If song is already present in active queue (and customQueue isn't explicitly overriding), seek to it
            if (customQueue == null && existingIndex != -1) {
                queueManager.seekToSongIndex(existingIndex)
                return@launch
            }

            // Determine target list of songs for the queue
            val targetSongs = when {
                !customQueue.isNullOrEmpty() -> customQueue
                else -> {
                    val catalogResult = songRepository.getSongs(cursor = null, limit = 100)
                    val catalog = catalogResult.getOrDefault(emptyList())
                    if (catalog.any { it.id == songId }) {
                        catalog
                    } else {
                        val singleSong = getSongUseCase(songId).getOrNull()
                        if (singleSong != null) listOf(singleSong) + catalog.filter { it.id != songId }
                        else catalog
                    }
                }
            }

            if (targetSongs.isEmpty()) {
                _events.emit(PlayerEvent.Error("Could not load song info"))
                return@launch
            }

            val startIndex = targetSongs.indexOfFirst { it.id == songId }.coerceAtLeast(0)

            // Resolve stream URLs for all songs in target queue in parallel
            val streamUrlsMap = targetSongs.map { song ->
                async {
                    val url = getStreamUrlUseCase(song.id).getOrNull()
                    if (url != null) song.id to url else null
                }
            }.awaitAll().filterNotNull().toMap()

            if (streamUrlsMap.isEmpty() || !streamUrlsMap.containsKey(songId)) {
                _events.emit(PlayerEvent.Error("Streaming not available for song"))
                return@launch
            }

            queueManager.setQueue(targetSongs, streamUrlsMap, startIndex)
        }
    }

    fun playPause() = queueManager.playPause()

    fun seekTo(positionMs: Long) = queueManager.seekTo(positionMs)

    fun skipNext() = queueManager.skipNext()

    fun skipPrevious() = queueManager.skipPrevious()

    fun toggleShuffle() = queueManager.toggleShuffle()

    fun toggleLike() {
        val currentSong = uiState.value.currentSong ?: return
        viewModelScope.launch {
            val result = songRepository.toggleLike(currentSong.id, !currentSong.isLiked)
            if (result.isSuccess) {
                queueManager.updateSongLikeStatus(currentSong.id, result.getOrThrow())
            } else {
                _events.emit(PlayerEvent.Error("Failed to update like status"))
            }
        }
    }

    fun toggleDownload() {
        val currentSong = uiState.value.currentSong ?: return
        viewModelScope.launch {
            if (uiState.value.isDownloaded) {
                downloadRepository.deleteDownload(currentSong.id)
                _events.emit(PlayerEvent.Info("Download removed from device"))
            } else {
                _events.emit(PlayerEvent.Info("Downloading '${currentSong.title}' from server..."))
                downloadRepository.downloadSong(currentSong)
            }
        }
    }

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
    val isDownloaded: Boolean = false,
    val isDownloading: Boolean = false,
)

sealed interface PlayerEvent {
    data class Error(val message: String) : PlayerEvent
    data class Info(val message: String) : PlayerEvent
}
