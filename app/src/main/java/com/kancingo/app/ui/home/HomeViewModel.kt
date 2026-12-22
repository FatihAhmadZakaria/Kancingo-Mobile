package com.kancingo.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kancingo.app.auth.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        HomeUiState(
            isCheckingSession = true,
            user = authRepository.getCurrentUser(),
        ),
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.observeAuthState().collect { currentUser ->
                _uiState.update { state ->
                    state.copy(
                        isCheckingSession = false,
                        isLoggingOut = if (currentUser == null) false else state.isLoggingOut,
                        user = currentUser,
                    )
                }
            }
        }
    }

    fun logout(onBeforeFirebaseSignOut: (suspend () -> Unit)? = null) {
        if (_uiState.value.isLoggingOut) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoggingOut = true) }
            onBeforeFirebaseSignOut?.invoke()
            authRepository.logout()
            _uiState.update {
                it.copy(
                    isCheckingSession = false,
                    isLoggingOut = false,
                    user = null,
                )
            }
        }
    }
}
