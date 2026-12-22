package com.kancingo.app.ui.home

import com.kancingo.app.auth.AuthUser

data class HomeUiState(
    val isCheckingSession: Boolean = true,
    val isLoggingOut: Boolean = false,
    val user: AuthUser? = null,
) {
    val isSignedOut: Boolean
        get() = !isCheckingSession && user == null
}
