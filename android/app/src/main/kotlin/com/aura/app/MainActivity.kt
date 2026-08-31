package com.aura.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.compose.rememberNavController
import com.aura.app.navigation.AuraBottomBar
import com.aura.app.navigation.AuraNavHost
import com.aura.app.navigation.AuraRoutes
import com.aura.core.designsystem.AuraTheme
import com.aura.core.designsystem.MiniPlayerBar
import com.aura.core.designsystem.NowPlayingUiState
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single-activity host. Real navigation (Section 27: bottom nav + mini
 * player above it) is wired here now. `nowPlaying` is always null until
 * Phase 8 connects a real ExoPlayer session — see MiniPlayerBar's own doc
 * comment for why that's intentional rather than a bug.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AuraTheme {
                AuraApp()
            }
        }
    }
}

@Composable
private fun AuraApp() {
    val navController = rememberNavController()
    var nowPlaying by remember { mutableStateOf<NowPlayingUiState?>(null) }

    Scaffold(
        bottomBar = {
            Column {
                MiniPlayerBar(
                    state = nowPlaying,
                    onPlayPauseClick = {
                        nowPlaying = nowPlaying?.copy(isPlaying = !nowPlaying!!.isPlaying)
                    },
                    onBarClick = { navController.navigate(AuraRoutes.PLAYER) },
                )
                AuraBottomBar(navController)
            }
        },
    ) { innerPadding ->
        AuraNavHost(navController = navController, innerPadding = innerPadding)
    }
}
