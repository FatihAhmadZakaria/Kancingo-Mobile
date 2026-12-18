package com.kancingo.app.auth

import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    fun getCurrentUser(): AuthUser?
    fun getFirebaseUid(): String?
    fun observeAuthState(): Flow<AuthUser?>
    suspend fun register(email: String, password: String): AuthResult<AuthUser>
    suspend fun login(email: String, password: String): AuthResult<AuthUser>
    fun logout()
    suspend fun getIdToken(forceRefresh: Boolean = false): AuthResult<String>
}

class AuthRepositoryImpl(
    private val dataSource: FirebaseAuthDataSource,
) : AuthRepository {

    override fun getCurrentUser(): AuthUser? = dataSource.getCurrentUser()

    override fun getFirebaseUid(): String? = dataSource.getCurrentUser()?.uid

    override fun observeAuthState(): Flow<AuthUser?> = dataSource.observeAuthState()

    override suspend fun register(email: String, password: String): AuthResult<AuthUser> {
        val cleanEmail = email.trim()
        validateCredentials(cleanEmail, password)?.let { return it }

        return try {
            AuthResult.Success(dataSource.register(cleanEmail, password))
        } catch (t: Throwable) {
            AuthErrorMapper.map(t)
        }
    }

    override suspend fun login(email: String, password: String): AuthResult<AuthUser> {
        val cleanEmail = email.trim()
        validateCredentials(cleanEmail, password)?.let { return it }

        return try {
            AuthResult.Success(dataSource.login(cleanEmail, password))
        } catch (t: Throwable) {
            AuthErrorMapper.map(t)
        }
    }

    override fun logout() {
        dataSource.logout()
    }

    override suspend fun getIdToken(forceRefresh: Boolean): AuthResult<String> {
        if (dataSource.getCurrentUser() == null) {
            return AuthResult.Error(
                code = "UNAUTHENTICATED",
                message = "Pengguna belum login.",
            )
        }
        return try {
            val token = dataSource.getIdToken(forceRefresh)
            if (token.isBlank()) {
                AuthResult.Error(
                    code = "EMPTY_TOKEN",
                    message = "Firebase ID Token tidak tersedia.",
                )
            } else {
                AuthResult.Success(token)
            }
        } catch (t: Throwable) {
            AuthErrorMapper.map(t)
        }
    }

    private fun validateCredentials(email: String, password: String): AuthResult.Error? {
        if (email.isBlank() || !EMAIL_REGEX.matches(email)) {
            return AuthResult.Error(
                code = "INVALID_EMAIL",
                message = "Format email tidak valid.",
            )
        }
        if (password.length < MIN_PASSWORD_LENGTH) {
            return AuthResult.Error(
                code = "WEAK_PASSWORD",
                message = "Password minimal $MIN_PASSWORD_LENGTH karakter.",
            )
        }
        return null
    }

    companion object {
        private const val MIN_PASSWORD_LENGTH = 6
        private val EMAIL_REGEX =
            Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    }
}
