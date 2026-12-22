package com.kancingo.app.auth

import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    fun getCurrentUser(): AuthUser?
    fun getFirebaseUid(): String?
    fun observeAuthState(): Flow<AuthUser?>
    suspend fun register(email: String, password: String, fullName: String = ""): AuthResult<AuthUser>
    suspend fun registerWithProfile(fullName: String, email: String, password: String): AuthResult<AuthUser>
    suspend fun login(email: String, password: String): AuthResult<AuthUser>
    suspend fun signInWithGoogle(googleIdToken: String): AuthResult<AuthUser>
    suspend fun sendPasswordResetEmail(email: String): AuthResult<Unit>
    fun logout()
    suspend fun getIdToken(forceRefresh: Boolean = false): AuthResult<String>
}

class AuthRepositoryImpl(
    private val dataSource: FirebaseAuthDataSource,
) : AuthRepository {

    override fun getCurrentUser(): AuthUser? = dataSource.getCurrentUser()

    override fun getFirebaseUid(): String? = dataSource.getCurrentUser()?.uid

    override fun observeAuthState(): Flow<AuthUser?> = dataSource.observeAuthState()

    override suspend fun register(
        email: String,
        password: String,
        fullName: String,
    ): AuthResult<AuthUser> {
        val cleanEmail = email.trim()
        val cleanName = fullName.trim()
        validateCredentials(cleanEmail, password)?.let { return it }

        return try {
            AuthResult.Success(dataSource.register(cleanEmail, password, cleanName))
        } catch (t: Throwable) {
            AuthErrorMapper.map(t)
        }
    }

    override suspend fun registerWithProfile(
        fullName: String,
        email: String,
        password: String,
    ): AuthResult<AuthUser> {
        val cleanName = fullName.trim()
        AuthValidator.validateFullName(cleanName)?.let { message ->
            return AuthResult.Error(code = "INVALID_NAME", message = message)
        }
        return register(email = email, password = password, fullName = cleanName)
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

    override suspend fun signInWithGoogle(googleIdToken: String): AuthResult<AuthUser> {
        if (googleIdToken.isBlank()) {
            return AuthResult.Error(
                code = "INVALID_GOOGLE_TOKEN",
                message = "Google authentication token was not received. Please try again.",
            )
        }
        return try {
            AuthResult.Success(dataSource.signInWithGoogle(googleIdToken))
        } catch (t: Throwable) {
            AuthErrorMapper.map(t)
        }
    }

    override suspend fun sendPasswordResetEmail(email: String): AuthResult<Unit> {
        val cleanEmail = email.trim()
        AuthValidator.validateEmail(cleanEmail)?.let { message ->
            return AuthResult.Error(code = "INVALID_EMAIL", message = message)
        }
        return try {
            dataSource.sendPasswordResetEmail(cleanEmail)
            AuthResult.Success(Unit)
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
                message = "User is not signed in.",
            )
        }
        return try {
            val token = dataSource.getIdToken(forceRefresh)
            if (token.isBlank()) {
                AuthResult.Error(
                    code = "EMPTY_TOKEN",
                    message = "Firebase ID Token is unavailable.",
                )
            } else {
                AuthResult.Success(token)
            }
        } catch (t: Throwable) {
            AuthErrorMapper.map(t)
        }
    }

    private fun validateCredentials(email: String, password: String): AuthResult.Error? {
        AuthValidator.validateEmail(email)?.let { message ->
            return AuthResult.Error(code = "INVALID_EMAIL", message = message)
        }
        AuthValidator.validatePassword(password)?.let { message ->
            return AuthResult.Error(code = "WEAK_PASSWORD", message = message)
        }
        return null
    }
}
