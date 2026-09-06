package com.aura.player

import android.content.Context
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.aura.domain.model.Song
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The single source of truth for playback state across the app.
 *
 * Lives as a [@Singleton] so [MainViewModel] (mini-bar), [PlayerViewModel]
 * (full-screen), and [PlaybackService] all observe the same instance —
 * no event buses, no broadcast receivers, just a plain StateFlow.
 *
 * Queue management and the [ExoPlayer] instance are owned here rather than
 * inside [PlaybackService] because ViewModels must not hold a direct
 * service reference. PlaybackService creates/destroys ExoPlayer in its
 * lifecycle but delegates queue logic here.
 *
 * Phase 13 will replace [toggleShuffle] with the full SmartShuffle engine;
 * for now, built-in ExoPlayer shuffle mode is used.
 */
@Singleton
class AuraQueueManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    // ─── State ───────────────────────────────────────────────────────────

    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    // ExoPlayer reference is set by PlaybackService when it's alive, cleared
    // when it's destroyed. We never expose it to ViewModels directly.
    private var player: ExoPlayer? = null

    // ─── Service lifecycle callbacks ──────────────────────────────────────

    fun onPlayerCreated(exoPlayer: ExoPlayer) {
        player = exoPlayer
        exoPlayer.addListener(PlayerListener())
    }

    fun onPlayerReleased() {
        player = null
    }

    // ─── Queue operations ─────────────────────────────────────────────────

    /**
     * Replace the current queue with [songs], resolved to [MediaItem]s using
     * the provided [streamUrls] map (songId → URL), and begin playback from
     * [startIndex].
     */
    fun setQueue(songs: List<Song>, streamUrls: Map<String, String>, startIndex: Int = 0) {
        val player = player ?: return
        val items = songs.mapNotNull { song ->
            val url = streamUrls[song.id] ?: return@mapNotNull null
            MediaItem.Builder()
                .setMediaId(song.id)
                .setUri(url)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(song.title)
                        .setArtist(song.artistName.ifBlank { "Unknown Artist" })
                        .setArtworkUri(
                            song.artworkUrl?.let {
                                android.net.Uri.parse(it)
                            },
                        )
                        .build(),
                )
                .build()
        }
        if (items.isEmpty()) return
        Log.d("AuraPlayer", "Playing URL: ${items.firstOrNull()?.localConfiguration?.uri}")
        player.setMediaItems(items, startIndex, 0L)
        player.prepare()
        player.play()
        _playbackState.value = _playbackState.value.copy(
            currentSong = songs.getOrNull(startIndex),
            queue = songs,
            isPlaying = true,
        )
    }

    /**
     * Play a single song immediately. The queue is replaced with just this song.
     * Callers must have already resolved the [streamUrl].
     */
    fun playSingle(song: Song, streamUrl: String) {
        setQueue(listOf(song), mapOf(song.id to streamUrl), startIndex = 0)
    }

    /**
     * Stop playback immediately, clear the media queue, and reset playback state.
     * Used on user logout or session expiration so playback and media notification stop.
     */
    fun stopAndClear() {
        val p = player
        if (p != null) {
            p.stop()
            p.clearMediaItems()
        }
        _playbackState.value = PlaybackState()
    }


    fun playPause() {
        val p = player ?: return
        if (p.isPlaying) p.pause() else p.play()
    }

    fun seekTo(positionMs: Long) {
        player?.seekTo(positionMs)
    }

    fun seekToSongIndex(index: Int) {
        val p = player ?: return
        if (index in 0 until _playbackState.value.queue.size) {
            p.seekTo(index, 0L)
            p.play()
            _playbackState.value = _playbackState.value.copy(
                currentSong = _playbackState.value.queue.getOrNull(index),
                isPlaying = true,
            )
        }
    }

    fun skipNext() {
        val p = player ?: return
        if (p.hasNextMediaItem()) {
            p.seekToNextMediaItem()
        } else if (_playbackState.value.queue.isNotEmpty()) {
            p.seekTo(0, 0L)
            p.play()
        }
    }

    fun skipPrevious() {
        val p = player ?: return
        if (p.currentPosition > 3_000L) {
            p.seekTo(0L)
        } else if (p.hasPreviousMediaItem()) {
            p.seekToPreviousMediaItem()
        } else if (_playbackState.value.queue.isNotEmpty()) {
            val lastIndex = _playbackState.value.queue.size - 1
            p.seekTo(lastIndex, 0L)
            p.play()
        }
    }

    fun toggleShuffle() {
        val p = player ?: return
        val currentMode = _playbackState.value.shuffleMode
        val nextMode = when (currentMode) {
            ShuffleMode.OFF -> ShuffleMode.STANDARD
            ShuffleMode.STANDARD -> ShuffleMode.SMART
            ShuffleMode.SMART -> ShuffleMode.OFF
        }

        p.shuffleModeEnabled = nextMode != ShuffleMode.OFF

        _playbackState.value = _playbackState.value.copy(
            shuffleEnabled = nextMode != ShuffleMode.OFF,
            shuffleMode = nextMode,
        )
    }

    fun updateSongLikeStatus(songId: String, isLiked: Boolean) {
        val current = _playbackState.value.currentSong
        if (current?.id == songId) {
            _playbackState.value = _playbackState.value.copy(
                currentSong = current.copy(isLiked = isLiked)
            )
        }
        
        val updatedQueue = _playbackState.value.queue.map { song ->
            if (song.id == songId) song.copy(isLiked = isLiked) else song
        }
        _playbackState.value = _playbackState.value.copy(queue = updatedQueue)
    }

    fun getCurrentPositionMs(): Long = player?.currentPosition ?: 0L

    // ─── ExoPlayer listener ───────────────────────────────────────────────

    private inner class PlayerListener : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _playbackState.value = _playbackState.value.copy(isPlaying = isPlaying)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            // Current song changes when ExoPlayer advances the queue
            val currentId = mediaItem?.mediaId
            val current = _playbackState.value.queue.firstOrNull { it.id == currentId }
            _playbackState.value = _playbackState.value.copy(currentSong = current)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val isBuffering = playbackState == Player.STATE_BUFFERING
            _playbackState.value = _playbackState.value.copy(
                isBuffering = isBuffering,
                error = if (playbackState == Player.STATE_IDLE && player?.playerError != null) {
                    player?.playerError?.message ?: "Playback error"
                } else null
            )
        }

        override fun onPlayerError(error: PlaybackException) {
            Log.e("AuraPlayer", "Playback error: ${error.message}", error)
            
            val userMessage = when {
                error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> {
                    "Server error (404/500). Please check if the S3 bucket is empty."
                }
                error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED -> {
                    "Network connection failed. Check your internet."
                }
                else -> error.message ?: "Playback error"
            }

            _playbackState.value = _playbackState.value.copy(
                isPlaying = false,
                isBuffering = false,
                error = userMessage
            )
        }
    }
}

enum class ShuffleMode {
    OFF,
    STANDARD,
    SMART,
}

/**
 * Snapshot of the current playback state, observed by both [MainViewModel]
 * (mini-bar) and [PlayerViewModel] (full-screen player).
 */
data class PlaybackState(
    val currentSong: Song? = null,
    val queue: List<Song> = emptyList(),
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val shuffleMode: ShuffleMode = ShuffleMode.OFF,
    val error: String? = null,
)
