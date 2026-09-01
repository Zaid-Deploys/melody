package com.aura.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * The 5 bottom-nav destinations from Section 27. PlayerScreen is a real
 * route too (opened by tapping the mini-player) but deliberately isn't in
 * this list — it doesn't get a bottom-nav tab.
 */
enum class AuraDestination(val route: String, val label: String, val icon: ImageVector) {
    HOME("home", "Home", Icons.Filled.Home),
    SEARCH("search", "Search", Icons.Filled.Search),
    LIBRARY("library", "Library", Icons.Filled.LibraryMusic),
    DOWNLOADS("downloads", "Downloads", Icons.Filled.Download),
    PROFILE("profile", "Profile", Icons.Filled.Person),
}

/** Routes that exist but aren't part of the bottom nav. */
object AuraRoutes {
    const val PLAYER = "player"
    const val LOGIN = "auth/login"
    const val REGISTER = "auth/register"
    const val ADMIN = "admin"
    const val PLAYLIST = "playlist"
}
