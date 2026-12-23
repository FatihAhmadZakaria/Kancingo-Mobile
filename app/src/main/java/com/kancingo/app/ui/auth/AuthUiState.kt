package com.kancingo.app.ui.auth

import com.kancingo.app.auth.AuthUser
import com.kancingo.app.data.remote.UserMeDto

/**
 * UI state for the unified Login / Register authentication screen and post-auth backend sync.
 * Intentionally never holds raw passwords or Firebase ID Token strings.
 */
data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val isCheckingSession: Boolean = true,
    val busyAction: AuthBusyAction? = null,
    val user: AuthUser? = null,
    val backendUser: UserMeDto? = null,
    val backendSyncError: String? = null,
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

    val isSyncingBackend: Boolean
        get() = busyAction == AuthBusyAction.BACKEND_SYNC

    val isReadyForHome: Boolean
        get() = user != null && backendUser != null && backendUser.firebaseUid == user.uid

    val hasBackendSyncFailure: Boolean
        get() = user != null && backendUser == null && !isSyncingBackend && !backendSyncError.isNullOrBlank()

    val firebaseUid: String?
        get() = user?.uid
}
