package com.kancingo.app.ui.auth

import com.kancingo.app.auth.AuthUser

/**
 * UI state for the unified Login / Register authentication screen.
 * Intentionally never holds raw passwords or Firebase ID Token strings.
 */
data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val isCheckingSession: Boolean = true,
    val busyAction: AuthBusyAction? = null,
    val user: AuthUser? = null,
    val fullNameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null,
) {
    val isLoading: Boolean
        get() = busyAction != null

    val isAuthenticated: Boolean
        get() = user != null

    val firebaseUid: String?
        get() = user?.uid
}
