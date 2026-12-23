package com.kancingo.app.ui.home

import com.kancingo.app.auth.AuthUser
import com.kancingo.app.data.remote.UserMeDto

data class HomeUiState(
    val isCheckingSession: Boolean = true,
    val isSyncingBackend: Boolean = false,
    val isLoggingOut: Boolean = false,
    val user: AuthUser? = null,
    val backendUser: UserMeDto? = null,
    val backendSyncError: String? = null,
    val selectedTab: HomeTab = HomeTab.HOME,
    val greeting: TimeOfDayGreeting = GreetingProvider.resolve(),
) {
    val isSignedOut: Boolean
        get() = !isCheckingSession && user == null

    /**
     * Mascot mood remains Unavailable until real usage tracking is connected.
     * Never fabricates a mood state from missing usage data.
     */
    val capybaraMoodState: CapybaraMoodUiState
        get() = CapybaraMoodUiState.Unavailable

    val protectionStatusState: ProtectionStatusUiState
        get() = when {
            isSyncingBackend -> ProtectionStatusUiState.Loading
            backendUser != null -> ProtectionStatusUiState.Loaded(policyLimits = backendUser.policyLimits)
            !backendSyncError.isNullOrBlank() -> ProtectionStatusUiState.Error(backendSyncError)
            else -> ProtectionStatusUiState.Unavailable
        }

    val timeBankState: TimeBankUiState
        get() = when {
            isSyncingBackend && backendUser == null -> TimeBankUiState.Loading
            !backendSyncError.isNullOrBlank() && backendUser == null -> TimeBankUiState.Error(backendSyncError)
            else -> TimeBankUiState.Unavailable(
                policyMaxApprovedMinutes = backendUser?.policyLimits?.maxApprovedMinutes,
            )
        }
}
