package com.kancingo.app.ui.auth

import com.kancingo.app.auth.AuthRepositoryImpl
import com.kancingo.app.auth.AuthUser
import com.kancingo.app.auth.FakeFirebaseAuthDataSource
import com.kancingo.app.data.remote.BackendResult
import com.kancingo.app.data.remote.BackendUserRepository
import com.kancingo.app.data.remote.PolicyLimitsDto
import com.kancingo.app.data.remote.UserMeDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeBackendUserRepository(
    var nextResult: BackendResult,
) : BackendUserRepository {
    override suspend fun fetchCurrentUserProfile(): BackendResult = nextResult
}

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `restores existing Firebase session on app startup`() = runTest {
        val existingUser = AuthUser(uid = "uid_persisted", email = "persisted@kancingo.test", isEmailVerified = true)
        val authRepo = AuthRepositoryImpl(FakeFirebaseAuthDataSource(initialUser = existingUser))
        val backendRepo = FakeBackendUserRepository(BackendResult.Unauthenticated("unused"))

        val vm = AuthViewModel(authRepo, backendRepo)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.isCheckingSession)
        assertTrue(state.isAuthenticated)
        assertEquals("uid_persisted", state.firebaseUid)
    }

    @Test
    fun `login token check does not expose raw token and logout clears state`() = runTest {
        val secretToken = "eyJhbGciOiJSUzI1NiJ9.super_secret_token_payload.sig"
        val dataSource = FakeFirebaseAuthDataSource().apply { nextToken = secretToken }
        val authRepo = AuthRepositoryImpl(dataSource)
        val backendRepo = FakeBackendUserRepository(
            BackendResult.Success(
                user = UserMeDto(
                    id = "uuid-1",
                    firebaseUid = "uid_logged_in_1",
                    createdAt = "2026-12-17T00:00:00Z",
                    updatedAt = "2026-12-17T00:00:00Z",
                    policyLimits = PolicyLimitsDto(30, 15, 5, 10, 30),
                ),
                message = "OK",
            ),
        )

        val vm = AuthViewModel(authRepo, backendRepo)
        advanceUntilIdle()

        vm.login("user@kancingo.test", "secret123")
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isAuthenticated)
        assertEquals("uid_logged_in_1", vm.uiState.value.firebaseUid)

        vm.checkIdTokenAvailability()
        advanceUntilIdle()
        val tokenMsg = vm.uiState.value.tokenStatusMessage.orEmpty()
        assertTrue(tokenMsg.contains("berhasil diperoleh"))
        assertFalse(tokenMsg.contains(secretToken))

        vm.verifyBackendConnection()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.backendStatusMessage.orEmpty().contains("HTTP 200 OK"))

        vm.logout()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isAuthenticated)
        assertNull(vm.uiState.value.firebaseUid)
        assertNull(vm.uiState.value.tokenStatusMessage)
        assertNull(vm.uiState.value.backendStatusMessage)
    }
}
