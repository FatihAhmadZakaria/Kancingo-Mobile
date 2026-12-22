package com.kancingo.app.auth

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException

/**
 * Maps Firebase Auth exceptions into clear, user-friendly errors without exposing
 * internal tokens, passwords, or raw credential details.
 */
object AuthErrorMapper {

    fun map(throwable: Throwable): AuthResult.Error = when (throwable) {
        is FirebaseAuthWeakPasswordException -> AuthResult.Error(
            code = "WEAK_PASSWORD",
            message = "Password is too weak. Please use at least ${AuthValidator.MIN_PASSWORD_LENGTH} characters.",
        )

        is FirebaseAuthUserCollisionException -> AuthResult.Error(
            code = "EMAIL_ALREADY_IN_USE",
            message = "An account with this email already exists. Please log in instead.",
        )

        is FirebaseAuthInvalidUserException -> when (throwable.errorCode) {
            "ERROR_USER_DISABLED" -> AuthResult.Error(
                code = "USER_DISABLED",
                message = "This account has been disabled. Please contact support.",
            )
            "ERROR_USER_NOT_FOUND" -> AuthResult.Error(
                code = "USER_NOT_FOUND",
                message = "No account was found for this email address.",
            )
            else -> AuthResult.Error(
                code = "USER_NOT_FOUND_OR_DISABLED",
                message = "Account not found or no longer active.",
            )
        }

        is FirebaseAuthInvalidCredentialsException -> when (throwable.errorCode) {
            "ERROR_INVALID_EMAIL" -> AuthResult.Error(
                code = "INVALID_EMAIL",
                message = "Please enter a valid email address.",
            )
            else -> AuthResult.Error(
                code = "INVALID_CREDENTIALS",
                message = "Incorrect email or password. Please check your details and try again.",
            )
        }

        is FirebaseTooManyRequestsException -> AuthResult.Error(
            code = "TOO_MANY_REQUESTS",
            message = "Too many attempts. Please wait a moment before trying again.",
        )

        is FirebaseNetworkException -> AuthResult.Error(
            code = "NETWORK_ERROR",
            message = "Unable to connect. Please check your internet connection and try again.",
        )

        is FirebaseAuthException -> AuthResult.Error(
            code = throwable.errorCode.ifBlank { "FIREBASE_AUTH_ERROR" },
            message = "Authentication could not be completed. Please try again.",
        )

        is IllegalStateException -> AuthResult.Error(
            code = "AUTH_STATE_ERROR",
            message = throwable.message ?: "User session is currently unavailable.",
        )

        else -> AuthResult.Error(
            code = "UNKNOWN_AUTH_ERROR",
            message = "Something went wrong during authentication. Please try again.",
        )
    }
}
