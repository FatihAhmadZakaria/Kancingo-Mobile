package com.kancingo.app.auth

/**
 * Immutable authenticated user model derived strictly from FirebaseAuth.
 * Never holds passwords or Firebase ID Tokens.
 */
data class AuthUser(
    val uid: String,
    val email: String?,
    val isEmailVerified: Boolean,
)
