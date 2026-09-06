package com.aura.app

import android.content.ComponentName
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.aura.core.designsystem.NowPlayingUiState
import com.aura.player.AuraQueueManager
import com.aura.player.PlaybackService
import com.google.common.util.concurrent.MoreExecutors
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * App-scoped ViewModel (attached to [MainActivity]) that owns the
 * [MediaController] for the mini-player bar and exposes [NowPlayingUiState].
 *
 * Using the same [AuraQueueManager] singleton as [PlayerViewModel] means
 * both the mini-bar and the full-screen player always show identical state
 * without any synchronization code.
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val queueManager: AuraQueueManager,
) : ViewModel() {

    val nowPlaying: StateFlow<NowPlayingUiState?> = queueManager.playbackState
        .map { ps ->
            val song = ps.currentSong ?: return@map null
            NowPlayingUiState(
                title = song.title,
                artistName = song.artistName.ifBlank { "Unknown Artist" },
                artworkUrl = song.artworkUrl,
                isPlaying = ps.isPlaying,
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // MediaController kept here so the mini-bar play/pause routes through
    // Media3's IPC path (same as PlayerViewModel) rather than calling
    // AuraQueueManager directly from the Activity.
    private var mediaController: MediaController? = null

    init {
        val token = SessionToken(
            context,
            ComponentName(context, PlaybackService::class.java),
        )
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener(
            { mediaController = runCatching { future.get() }.getOrNull() },
            MoreExecutors.directExecutor(),
        )
    }

    fun playPause() {
        // Delegate to AuraQueueManager — keeps this ViewModel lean and
        // avoids double-wiring through the MediaController for a simple toggle.
        queueManager.playPause()
    }

    fun stopPlayback() {
        queueManager.stopAndClear()
    }

    override fun onCleared() {
        mediaController?.release()
        super.onCleared()
    }
}

