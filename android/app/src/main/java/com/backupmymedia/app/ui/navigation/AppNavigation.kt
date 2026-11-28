package com.backupmymedia.app.ui.navigation

import androidx.compose.runtime.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.backupmymedia.app.data.repository.TokenRepository
import com.backupmymedia.app.ui.gallery.GalleryScreen
import com.backupmymedia.app.ui.login.LoginScreen
import com.backupmymedia.app.ui.sync.SyncScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.map
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class Screen(val route: String) {
    object Login   : Screen("login")
    object Gallery : Screen("gallery")
    object Sync    : Screen("sync")
}

@HiltViewModel
class AuthStateViewModel @Inject constructor(
    private val tokenRepository: TokenRepository,
) : ViewModel() {
    val isLoggedIn: StateFlow<Boolean?> = tokenRepository.tokenFlow
        .map { token -> if (token == null) false else true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun logout() {
        viewModelScope.launch { tokenRepository.clearToken() }
    }
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val authViewModel: AuthStateViewModel = hiltViewModel()
    val isLoggedIn by authViewModel.isLoggedIn.collectAsState()

    // Wait until we know auth state before showing anything
    if (isLoggedIn == null) return

    val startDestination = if (isLoggedIn == true) Screen.Gallery.route else Screen.Login.route

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.Gallery.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Gallery.route) {
            GalleryScreen(
                onNavigateToSync = { navController.navigate(Screen.Sync.route) },
                onLogout = {
                    authViewModel.logout()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Gallery.route) { inclusive = true }
                    }
                },
            )
        }

        composable(Screen.Sync.route) {
            SyncScreen(onBack = { navController.popBackStack() })
        }
    }
}
