package com.backupmymedia.app.ui.navigation

import androidx.compose.runtime.*
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.backupmymedia.app.ui.gallery.GalleryScreen
import com.backupmymedia.app.ui.sync.SyncScreen

sealed class Screen(val route: String) {
    object Gallery : Screen("gallery")
    object Sync    : Screen("sync")
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Screen.Gallery.route) {
        composable(Screen.Gallery.route) {
            GalleryScreen(
                onNavigateToSync = { navController.navigate(Screen.Sync.route) },
            )
        }

        composable(Screen.Sync.route) {
            SyncScreen(onBack = { navController.popBackStack() })
        }
    }
}
