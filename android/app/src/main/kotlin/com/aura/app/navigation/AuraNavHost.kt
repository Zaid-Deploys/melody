package com.aura.app.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.aura.feature.downloadsscreen.DownloadsScreen
import com.aura.feature.home.HomeScreen
import com.aura.feature.library.LibraryScreen
import com.aura.feature.playerscreen.PlayerScreen
import com.aura.feature.profile.ProfileScreen
import com.aura.feature.search.SearchScreen

@Composable
fun AuraNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    innerPadding: PaddingValues,
) {
    NavHost(
        navController = navController,
        startDestination = AuraDestination.HOME.route,
        modifier = modifier.padding(innerPadding),
    ) {
        composable(AuraDestination.HOME.route) { HomeScreen() }
        composable(AuraDestination.SEARCH.route) { SearchScreen() }
        composable(AuraDestination.LIBRARY.route) { LibraryScreen() }
        composable(AuraDestination.DOWNLOADS.route) { DownloadsScreen() }
        composable(AuraDestination.PROFILE.route) { ProfileScreen() }
        composable(AuraRoutes.PLAYER) { PlayerScreen() }
    }
}
