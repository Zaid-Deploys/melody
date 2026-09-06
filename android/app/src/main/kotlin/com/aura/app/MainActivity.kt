package com.aura.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.currentBackStackEntryAsState
import com.aura.app.navigation.AuraBottomBar
import com.aura.app.navigation.AuraDestination
import com.aura.app.navigation.AuraNavHost
import com.aura.app.navigation.AuraRoutes
import com.aura.core.designsystem.AuraTheme
import com.aura.core.designsystem.MiniPlayerBar
import com.aura.domain.model.AuthState
import com.aura.domain.repository.AuthRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Single-activity host. Observes [AuthRepository.authState] to decide
 * whether to show the auth flow or the main app shell. Bottom bar and
 * mini player are hidden when not authenticated or when on full PlayerScreen.
 *
 * [MainViewModel] supplies live [NowPlayingUiState] from [AuraQueueManager]
 * so the [MiniPlayerBar] reflects real ExoPlayer state (Phase 8).
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var authRepository: AuthRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AuraTheme {
                val authState by authRepository.authState.collectAsState(
                    initial = AuthState.Loading,
                )
                AuraApp(authState = authState)
            }
        }
    }
}

@Composable
private fun AuraApp(
    authState: AuthState,
    mainViewModel: MainViewModel = viewModel(),
) {
    val navController = rememberNavController()
    val nowPlaying by mainViewModel.nowPlaying.collectAsState()

    val isAuthenticated = authState is AuthState.Authenticated

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isPlayerRoute = currentRoute?.startsWith(AuraRoutes.PLAYER) == true

    // When auth state changes, navigate to the right destination
    LaunchedEffect(isAuthenticated) {
        if (isAuthenticated) {
            // Logged in → go to home, clear auth back stack
            navController.navigate(AuraDestination.HOME.route) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        } else if (authState is AuthState.Unauthenticated) {
            // Logged out → stop playback & notification, go to login, clear main app back stack
            mainViewModel.stopPlayback()
            navController.navigate(AuraRoutes.LOGIN) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    Scaffold(
        bottomBar = {
            if (isAuthenticated && !isPlayerRoute) {
                Column {
                    MiniPlayerBar(
                        state = nowPlaying,
                        onPlayPauseClick = mainViewModel::playPause,
                        onBarClick = { navController.navigate(AuraRoutes.PLAYER) },
                    )
                    AuraBottomBar(navController)
                }
            }
        },
    ) { innerPadding ->
        AuraNavHost(
            navController = navController,
            isAuthenticated = isAuthenticated,
            innerPadding = if (isPlayerRoute) PaddingValues(0.dp) else innerPadding,
            onPlaySong = mainViewModel::playPause, // placeholder; real routing via PlayerViewModel
        )
    }
}


