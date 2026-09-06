package com.aura.player

import android.annotation.SuppressLint
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import dagger.hilt.android.AndroidEntryPoint
import okhttp3.OkHttpClient
import javax.inject.Inject

/**
 * Background playback service. Runs as a foreground service (registered in
 * the manifest with foregroundServiceType="mediaPlayback").
 *
 * **Media3 pattern:** the service owns [ExoPlayer] and [MediaSession], but
 * it doesn't own queue state — that belongs to [AuraQueueManager] (Singleton).
 * ViewModels control playback via [MediaController], which communicates
 * with this service's [MediaSession] over IPC.
 *
 * Android OS lifecycle:
 * - Service starts when a [MediaController] connects for the first time.
 * - Service posts a foreground notification automatically via Media3's
 *   built-in [DefaultMediaNotificationProvider].
 * - Service stops when all controllers disconnect AND playback is stopped.
 */
@AndroidEntryPoint
class PlaybackService : MediaSessionService() {

    @Inject
    lateinit var queueManager: AuraQueueManager

    @Inject
    lateinit var okHttpClient: OkHttpClient

    private var mediaSession: MediaSession? = null

    // ─── Lifecycle ────────────────────────────────────────────────────────

    @SuppressLint("UnsafeOptInUsageError")
    override fun onCreate() {
        super.onCreate()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val httpDataSourceFactory = OkHttpDataSource.Factory(okHttpClient)
        val dataSourceFactory = DefaultDataSource.Factory(this, httpDataSourceFactory)

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus= */ true)
            .setHandleAudioBecomingNoisy(true) // pause on headset unplug
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .build()
        player.repeatMode = androidx.media3.common.Player.REPEAT_MODE_ALL

        mediaSession = MediaSession.Builder(this, player).build()

        // Hand the ExoPlayer reference to the queue manager so it can
        // drive playback. The queue manager never holds a service reference.
        queueManager.onPlayerCreated(player)
    }

    override fun onDestroy() {
        queueManager.onPlayerReleased()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        queueManager.stopAndClear()
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    // ─── MediaSessionService contract ─────────────────────────────────────

    override fun onGetSession(
        controllerInfo: MediaSession.ControllerInfo,
    ): MediaSession? = mediaSession
}
