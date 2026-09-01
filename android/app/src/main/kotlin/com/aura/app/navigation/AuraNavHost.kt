package com.aura.app.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.aura.feature.admin.AdminScreen
import com.aura.feature.auth.LoginScreen
import com.aura.feature.auth.RegisterScreen
import com.aura.feature.downloadsscreen.DownloadsScreen
import com.aura.feature.home.HomeScreen
import com.aura.feature.library.LibraryScreen
import com.aura.feature.playerscreen.PlayerScreen
import com.aura.feature.profile.ProfileScreen
import com.aura.feature.search.SearchScreen

@Composable
fun AuraNavHost(
    navController: NavHostController,
    isAuthenticated: Boolean,
    modifier: Modifier = Modifier,
    innerPadding: PaddingValues,
    onPlaySong: () -> Unit = {},
) {
    val startDest = if (isAuthenticated) AuraDestination.HOME.route else AuraRoutes.LOGIN

    NavHost(
        navController = navController,
        startDestination = startDest,
        modifier = modifier.padding(innerPadding),
    ) {
        // -- Auth flow --
        composable(AuraRoutes.LOGIN) {
            LoginScreen(
                onNavigateToRegister = {
                    navController.navigate(AuraRoutes.REGISTER) {
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(AuraRoutes.REGISTER) {
            RegisterScreen(
                onNavigateToLogin = {
                    navController.popBackStack()
                },
            )
        }

        // -- Main app --
        composable(AuraDestination.HOME.route) {
            HomeScreen(
                onSongClick = { songId ->
                    navController.navigate("${AuraRoutes.PLAYER}/$songId") {
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(AuraDestination.SEARCH.route) {
            SearchScreen(
                onSongClick = { songId ->
                    navController.navigate("${AuraRoutes.PLAYER}/$songId") {
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(AuraDestination.LIBRARY.route) {
            LibraryScreen(
                onSongClick = { songId ->
                    navController.navigate("${AuraRoutes.PLAYER}/$songId") {
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(AuraDestination.DOWNLOADS.route) {
            DownloadsScreen(
                onSongClick = { songId ->
                    navController.navigate("${AuraRoutes.PLAYER}/$songId") {
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(AuraDestination.PROFILE.route) { ProfileScreen() }
        composable(AuraRoutes.ADMIN) { AdminScreen() }
        composable("${AuraRoutes.PLAYER}/{songId}") { backStackEntry ->
            val songId = backStackEntry.arguments?.getString("songId")
            PlayerScreen(songId = songId)
        }
        composable(AuraRoutes.PLAYER) {
            PlayerScreen(songId = null)
        }
    }
}
