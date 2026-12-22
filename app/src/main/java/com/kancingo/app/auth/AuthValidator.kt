package com.kancingo.app.auth

/**
 * Pure validation rules for Kancingo authentication forms.
 */
object AuthValidator {

    const val MIN_PASSWORD_LENGTH = 8

    private val EMAIL_REGEX =
        Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun validateFullName(fullName: String): String? {
        val trimmed = fullName.trim()
        if (trimmed.isEmpty()) {
            return "Full name is required."
        }
        if (trimmed.length < 2) {
            return "Please enter at least 2 characters for your name."
        }
        return null
    }

    fun validateEmail(email: String): String? {
        val trimmed = email.trim()
        if (trimmed.isEmpty()) {
            return "Email address is required."
        }
        if (!EMAIL_REGEX.matches(trimmed)) {
            return "Please enter a valid email address."
        }
        return null
    }

    fun validatePassword(password: String): String? {
        if (password.isEmpty()) {
            return "Password is required."
        }
        if (password.length < MIN_PASSWORD_LENGTH) {
            return "Password must be at least $MIN_PASSWORD_LENGTH characters."
        }
        return null
    }

    fun validateConfirmPassword(password: String, confirmPassword: String): String? {
        if (confirmPassword.isEmpty()) {
            return "Please confirm your password."
        }
        if (password != confirmPassword) {
            return "Passwords do not match."
        }
        return null
    }
}
