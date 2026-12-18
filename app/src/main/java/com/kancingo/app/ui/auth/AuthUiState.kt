package com.kancingo.app.ui.auth

import com.kancingo.app.auth.AuthUser

/**
 * UI state for Firebase authentication and backend verification.
 * Intentionally never holds raw passwords or Firebase ID Token strings.
 */
data class AuthUiState(
    val isCheckingSession: Boolean = true,
    val isLoading: Boolean = false,
    val user: AuthUser? = null,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
    val tokenStatusMessage: String? = null,
    val backendStatusMessage: String? = null,
) {
    val isAuthenticated: Boolean
        get() = user != null

    val firebaseUid: String?
        get() = user?.uid
}
