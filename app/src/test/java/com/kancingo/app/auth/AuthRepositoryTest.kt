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
    var lastPasswordResetEmail: String? = null
    var lastGoogleIdToken: String? = null
    var nextToken: String = "fake-firebase-id-token-value"
    var nextError: Throwable? = null

    override fun getCurrentUser(): AuthUser? = state.value

    override fun observeAuthState(): Flow<AuthUser?> = state.asStateFlow()

    override suspend fun register(email: String, password: String, fullName: String): AuthUser {
        nextError?.let { throw it }
        val user = AuthUser(
            uid = "uid_registered_1",
            email = email,
            isEmailVerified = false,
            displayName = fullName.ifBlank { null },
            providerId = AuthUser.PROVIDER_PASSWORD,
        )
        state.value = user
        return user
    }

    override suspend fun login(email: String, password: String): AuthUser {
        nextError?.let { throw it }
        val user = AuthUser(
            uid = "uid_logged_in_1",
            email = email,
            isEmailVerified = true,
            displayName = "Kancingo Member",
            providerId = AuthUser.PROVIDER_PASSWORD,
        )
        state.value = user
        return user
    }

    override suspend fun signInWithGoogle(googleIdToken: String): AuthUser {
        nextError?.let { throw it }
        lastGoogleIdToken = googleIdToken
        val user = AuthUser(
            uid = "uid_google_1",
            email = "google.user@kancingo.test",
            isEmailVerified = true,
            displayName = "Capybara Calm",
            providerId = AuthUser.PROVIDER_GOOGLE,
        )
        state.value = user
        return user
    }

    override suspend fun sendPasswordResetEmail(email: String) {
        nextError?.let { throw it }
        lastPasswordResetEmail = email
    }

    override fun logout() {
        state.value = null
    }

    override suspend fun getIdToken(forceRefresh: Boolean): String {
        lastForceRefreshArg = forceRefresh
        nextError?.let { throw it }
        if (state.value == null) throw IllegalStateException("User is not signed in.")
        return nextToken
    }
}

class AuthRepositoryTest {

    @Test
    fun `registerWithProfile succeeds with full name, valid email, and 8+ character password`() = runTest {
        val dataSource = FakeFirebaseAuthDataSource()
        val repository = AuthRepositoryImpl(dataSource)

        val result = repository.registerWithProfile(
            fullName = "  Ayu Lestari ",
            email = "  user@kancingo.test ",
            password = "secret123",
        )

        assertTrue(result is AuthResult.Success)
        val user = (result as AuthResult.Success).data
        assertEquals("uid_registered_1", user.uid)
        assertEquals("user@kancingo.test", user.email)
        assertEquals("Ayu Lestari", user.displayName)
        assertEquals("Email & Password", user.providerDisplayName)
        assertEquals("uid_registered_1", repository.getFirebaseUid())
    }

    @Test
    fun `register rejects blank name, invalid email, and passwords shorter than 8 characters`() = runTest {
        val dataSource = FakeFirebaseAuthDataSource()
        val repository = AuthRepositoryImpl(dataSource)

        val blankName = repository.registerWithProfile("   ", "user@kancingo.test", "secret123")
        assertTrue(blankName is AuthResult.Error)
        assertEquals("INVALID_NAME", (blankName as AuthResult.Error).code)

        val invalidEmail = repository.register("not-an-email", "secret123")
        assertTrue(invalidEmail is AuthResult.Error)
        assertEquals("INVALID_EMAIL", (invalidEmail as AuthResult.Error).code)

        val sevenCharPassword = repository.register("user@kancingo.test", "1234567")
        assertTrue(sevenCharPassword is AuthResult.Error)
        assertEquals("WEAK_PASSWORD", (sevenCharPassword as AuthResult.Error).code)
        assertNull(repository.getCurrentUser())
    }

    @Test
    fun `signInWithGoogle exchanges Google ID token and sets Google provider`() = runTest {
        val dataSource = FakeFirebaseAuthDataSource()
        val repository = AuthRepositoryImpl(dataSource)

        val blankTokenResult = repository.signInWithGoogle(" ")
        assertTrue(blankTokenResult is AuthResult.Error)

        val googleResult = repository.signInWithGoogle("valid-google-id-token")
        assertTrue(googleResult is AuthResult.Success)
        val user = (googleResult as AuthResult.Success).data
        assertEquals("uid_google_1", user.uid)
        assertEquals("Capybara Calm", user.resolvedDisplayName)
        assertEquals("Google", user.providerDisplayName)
        assertEquals("valid-google-id-token", dataSource.lastGoogleIdToken)
    }

    @Test
    fun `sendPasswordResetEmail validates email format before calling Firebase`() = runTest {
        val dataSource = FakeFirebaseAuthDataSource()
        val repository = AuthRepositoryImpl(dataSource)

        val invalid = repository.sendPasswordResetEmail("bad-email")
        assertTrue(invalid is AuthResult.Error)
        assertNull(dataSource.lastPasswordResetEmail)

        val valid = repository.sendPasswordResetEmail("  reset@kancingo.test  ")
        assertTrue(valid is AuthResult.Success)
        assertEquals("reset@kancingo.test", dataSource.lastPasswordResetEmail)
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
