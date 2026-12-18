package com.kancingo.app.auth

sealed interface AuthResult<out T> {
    data class Success<T>(val data: T) : AuthResult<T>
    data class Error(
        val code: String,
        val message: String,
    ) : AuthResult<Nothing>
}
