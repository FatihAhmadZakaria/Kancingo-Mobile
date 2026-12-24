package com.kancingo.app.ui.home

import com.kancingo.app.data.remote.PolicyLimitsDto

enum class HomeTab {
    HOME,
    LOCKER,
    STATS,
    SETTINGS,
}

/**
 * Supported mascot moods prepared for future usage-based digital wellbeing feedback.
 */
enum class CapybaraMood {
    HAPPY,
    THINKING,
    CONCERNED,
    PROUD,
}

sealed interface CapybaraMoodUiState {
    data class Active(val mood: CapybaraMood) : CapybaraMoodUiState
    data object Unavailable : CapybaraMoodUiState
}

/**
 * Protection Status UI state strictly backed by backend policy synchronization.
 * Optional App Locker fields remain null until the App Locker mechanism is implemented.
 */
sealed interface ProtectionStatusUiState {
    data object Loading : ProtectionStatusUiState

    data class Loaded(
        val policyLimits: PolicyLimitsDto,
        val isProtectionActive: Boolean? = null,
        val protectionModeLabel: String? = null,
        val protectedAppCount: Int? = null,
    ) : ProtectionStatusUiState

    data class Error(val message: String) : ProtectionStatusUiState

    data object Unavailable : ProtectionStatusUiState
}

/**
 * Time Bank UI state prepared for future daily usage tracking integration.
 * Displays an explicit unavailable state when Time Bank data is not yet available.
 */
sealed interface TimeBankUiState {
    data object Loading : TimeBankUiState

    data class Available(
        val remainingMinutes: Int,
        val usedMinutes: Int,
        val totalMinutes: Int,
    ) : TimeBankUiState {
        val progressPercent: Int
            get() = if (totalMinutes <= 0) {
                0
            } else {
                ((usedMinutes.coerceIn(0, totalMinutes) * 100f) / totalMinutes.toFloat()).toInt()
            }
    }

    data class Unavailable(
        val policyMaxApprovedMinutes: Int? = null,
    ) : TimeBankUiState

    data class Error(val message: String) : TimeBankUiState
}
