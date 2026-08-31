package com.aura.player

import androidx.media3.session.MediaSessionService

/**
 * Media3 MediaSessionService — background playback, lock-screen/notification
 * controls, Bluetooth/headset controls (Section 13). Registered in the app
 * manifest; full ExoPlayer wiring, the playback-priority resolver
 * (local file -> stream -> unavailable, Section 4), and the ShuffleStrategy
 * hookup (Section 14) land in Phase 8.
 */
class PlaybackService : MediaSessionService() {
    override fun onGetSession(controllerInfo: androidx.media3.session.MediaSession.ControllerInfo) = null
}
