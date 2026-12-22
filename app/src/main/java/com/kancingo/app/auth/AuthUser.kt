package com.kancingo.app.auth

/**
 * Immutable authenticated user model derived strictly from FirebaseAuth.
 * Never holds passwords or Firebase ID Tokens.
 */
data class AuthUser(
    val uid: String,
    val email: String?,
    val isEmailVerified: Boolean,
    val displayName: String? = null,
    val providerId: String = PROVIDER_PASSWORD,
) {
    val providerDisplayName: String
        get() = when (providerId) {
            PROVIDER_GOOGLE -> "Google"
            PROVIDER_PASSWORD -> "Email & Password"
            else -> providerId.replaceFirstChar { char -> char.uppercase() }
        }

    val resolvedDisplayName: String?
        get() = displayName?.trim()?.takeIf { it.isNotEmpty() }
            ?: email?.substringBefore('@')?.trim()?.takeIf { it.isNotEmpty() }

    companion object {
        const val PROVIDER_PASSWORD = "password"
        const val PROVIDER_GOOGLE = "google.com"
    }
}
