package com.kancingo.app.auth

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeFirebaseAuthDataSource(
    initialUser: AuthUser? = null,
) : FirebaseAuthDataSource {

    private val state = MutableStateFlow(initialUser)
    var lastForceRefreshArg: Boolean? = null
    var nextToken: String = "fake-firebase-id-token-value"
    var nextError: Throwable? = null

    override fun getCurrentUser(): AuthUser? = state.value

    override fun observeAuthState(): Flow<AuthUser?> = state.asStateFlow()

    override suspend fun register(email: String, password: String): AuthUser {
        nextError?.let { throw it }
        val user = AuthUser(uid = "uid_registered_1", email = email, isEmailVerified = false)
        state.value = user
        return user
    }

    override suspend fun login(email: String, password: String): AuthUser {
        nextError?.let { throw it }
        val user = AuthUser(uid = "uid_logged_in_1", email = email, isEmailVerified = true)
        state.value = user
        return user
    }

    override fun logout() {
        state.value = null
    }

    override suspend fun getIdToken(forceRefresh: Boolean): String {
        lastForceRefreshArg = forceRefresh
        nextError?.let { throw it }
        if (state.value == null) throw IllegalStateException("Pengguna belum login.")
        return nextToken
    }
}

class AuthRepositoryTest {

    @Test
    fun `register succeeds with valid email and password`() = runTest {
        val dataSource = FakeFirebaseAuthDataSource()
        val repository = AuthRepositoryImpl(dataSource)

        val result = repository.register("  user@kancingo.test ", "secret123")

        assertTrue(result is AuthResult.Success)
        val user = (result as AuthResult.Success).data
        assertEquals("uid_registered_1", user.uid)
        assertEquals("user@kancingo.test", user.email)
        assertEquals("uid_registered_1", repository.getFirebaseUid())
    }

    @Test
    fun `register rejects invalid email and weak password before calling Firebase`() = runTest {
        val dataSource = FakeFirebaseAuthDataSource()
        val repository = AuthRepositoryImpl(dataSource)

        val invalidEmail = repository.register("bukan-email", "secret123")
        assertTrue(invalidEmail is AuthResult.Error)
        assertEquals("INVALID_EMAIL", (invalidEmail as AuthResult.Error).code)

        val weakPassword = repository.register("user@kancingo.test", "12345")
        assertTrue(weakPassword is AuthResult.Error)
        assertEquals("WEAK_PASSWORD", (weakPassword as AuthResult.Error).code)
        assertNull(repository.getCurrentUser())
    }

    @Test
    fun `login and logout update auth state and session persistence`() = runTest {
        val dataSource = FakeFirebaseAuthDataSource()
        val repository = AuthRepositoryImpl(dataSource)

        val loginResult = repository.login("user@kancingo.test", "password123")
        assertTrue(loginResult is AuthResult.Success)
        assertEquals("uid_logged_in_1", repository.observeAuthState().first()?.uid)

        repository.logout()
        assertNull(repository.getCurrentUser())
        assertNull(repository.getFirebaseUid())
        assertNull(repository.observeAuthState().first())
    }

    @Test
    fun `getIdToken uses forceRefresh false by default and rejects when signed out`() = runTest {
        val signedOutRepo = AuthRepositoryImpl(FakeFirebaseAuthDataSource(initialUser = null))
        val signedOutResult = signedOutRepo.getIdToken(false)
        assertTrue(signedOutResult is AuthResult.Error)
        assertEquals("UNAUTHENTICATED", (signedOutResult as AuthResult.Error).code)

        val existingUser = AuthUser(uid = "uid_existing", email = "a@b.com", isEmailVerified = true)
        val dataSource = FakeFirebaseAuthDataSource(initialUser = existingUser)
        val signedInRepo = AuthRepositoryImpl(dataSource)

        val tokenResult = signedInRepo.getIdToken()
        assertTrue(tokenResult is AuthResult.Success)
        assertEquals("fake-firebase-id-token-value", (tokenResult as AuthResult.Success).data)
        assertFalse(dataSource.lastForceRefreshArg!!)
    }
}
