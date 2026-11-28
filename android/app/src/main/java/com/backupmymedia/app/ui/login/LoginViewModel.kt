package com.backupmymedia.app.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.backupmymedia.app.data.api.ApiService
import com.backupmymedia.app.data.model.AuthRequest
import com.backupmymedia.app.data.repository.TokenRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class LoginUiState {
    object Idle : LoginUiState()
    object Loading : LoginUiState()
    data class Success(val email: String) : LoginUiState()
    data class Error(val message: String) : LoginUiState()
}

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val api: ApiService,
    private val tokenRepository: TokenRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<LoginUiState>(LoginUiState.Idle)
    val uiState: StateFlow<LoginUiState> = _uiState

    fun onGoogleSignInSuccess(idToken: String) {
        viewModelScope.launch {
            _uiState.value = LoginUiState.Loading
            try {
                val response = api.authWithGoogle(AuthRequest(idToken))
                tokenRepository.saveToken(response.token, response.email)
                _uiState.value = LoginUiState.Success(response.email)
            } catch (e: Exception) {
                _uiState.value = LoginUiState.Error(
                    e.message ?: "Authentication failed. Check your account is authorised."
                )
            }
        }
    }

    fun reset() {
        _uiState.value = LoginUiState.Idle
    }
}
