package com.kancingo.app.ui.auth

import com.kancingo.app.auth.AuthRepositoryImpl
import com.kancingo.app.auth.AuthUser
import com.kancingo.app.auth.FakeFirebaseAuthDataSource
import com.kancingo.app.data.remote.BackendResult
import com.kancingo.app.data.remote.BackendUserRepository
import com.kancingo.app.data.remote.PolicyLimitsDto
import com.kancingo.app.data.remote.UserMeDto
import com.kancingo.app.data.session.InMemoryBackendSessionStore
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class CountingBackendUserRepository(
    var handler: () -> BackendResult,
) : BackendUserRepository {
    var callCount: Int = 0
        private set

    override suspend fun fetchCurrentUserProfile(): BackendResult {
        callCount += 1
        return handler()
    }
}

private fun sampleUserMe(firebaseUid: String): UserMeDto = UserMeDto(
    id = "uuid-backend-$firebaseUid",
    firebaseUid = firebaseUid,
    createdAt = "2026-12-23T01:00:00Z",
    updatedAt = "2026-12-23T01:00:00Z",
    policyLimits = PolicyLimitsDto(
        maxRequestedMinutes = 30,
        maxApprovedMinutes = 15,
        maxRequestsPerHour = 5,
        maxRequestsPerDay = 10,
        evidenceRetentionDays = 30,
    ),
)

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
    fun `restores existing Firebase session on app startup and syncs backend once`() = runTest {
        val existingUser = AuthUser(
            uid = "uid_persisted",
            email = "persisted@kancingo.test",
            isEmailVerified = true,
            displayName = "Persisted User",
        )
        val authRepo = AuthRepositoryImpl(FakeFirebaseAuthDataSource(initialUser = existingUser))
        val backendRepo = CountingBackendUserRepository {
            BackendResult.Success(sampleUserMe("uid_persisted"), "OK")
        }
        val sessionStore = InMemoryBackendSessionStore()

        val vm = AuthViewModel(authRepo, backendRepo, sessionStore)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.isCheckingSession)
        assertTrue(state.isAuthenticated)
        assertTrue(state.isReadyForHome)
        assertEquals(1, backendRepo.callCount)
        assertEquals("uid_persisted", state.backendUser?.firebaseUid)
        assertEquals(15, sessionStore.getForFirebaseUid("uid_persisted")?.policyLimits?.maxApprovedMinutes)
    }

    @Test
    fun `register and email login sync backend once without duplicate requests`() = runTest {
        val dataSource = FakeFirebaseAuthDataSource()
        val authRepo = AuthRepositoryImpl(dataSource)
        val backendRepo = CountingBackendUserRepository {
            val uid = authRepo.getFirebaseUid() ?: "unknown"
            BackendResult.Success(sampleUserMe(uid), "OK")
        }
        val sessionStore = InMemoryBackendSessionStore()

        val vm = AuthViewModel(authRepo, backendRepo, sessionStore)
        advanceUntilIdle()

        assertEquals(AuthMode.LOGIN, vm.uiState.value.mode)
        vm.toggleMode()
        assertEquals(AuthMode.REGISTER, vm.uiState.value.mode)

        // Validation errors do not call backend
        vm.submitForm("", "invalid-email", "short", "mismatch")
        assertNotNull(vm.uiState.value.fullNameError)
        assertNotNull(vm.uiState.value.emailError)
        assertNotNull(vm.uiState.value.passwordError)
        assertNotNull(vm.uiState.value.confirmPasswordError)
        assertEquals(0, backendRepo.callCount)

        // Valid register triggers exactly ONE /api/v1/users/me call
        vm.submitForm("Ayu Lestari", "ayu@kancingo.test", "password123", "password123")
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isReadyForHome)
        assertEquals("uid_registered_1", vm.uiState.value.backendUser?.firebaseUid)
        assertEquals(1, backendRepo.callCount)

        // Logout clears backend session store
        vm.logout()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isAuthenticated)
        assertNull(sessionStore.session.value)

        // Email login triggers exactly ONE /api/v1/users/me call
        vm.setMode(AuthMode.LOGIN)
        vm.submitForm("", "ayu@kancingo.test", "password123", "")
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isReadyForHome)
        assertEquals("uid_logged_in_1", vm.uiState.value.backendUser?.firebaseUid)
        assertEquals(2, backendRepo.callCount)
    }

    @Test
    fun `google sign in syncs backend and preserves Firebase session when backend is offline`() = runTest {
        val dataSource = FakeFirebaseAuthDataSource()
        val authRepo = AuthRepositoryImpl(dataSource)
        var backendAvailable = false
        val backendRepo = CountingBackendUserRepository {
            if (!backendAvailable) {
                BackendResult.BackendOffline("Server backend tidak aktif.")
            } else {
                BackendResult.Success(sampleUserMe("uid_google_1"), "OK")
            }
        }
        val sessionStore = InMemoryBackendSessionStore()

        val vm = AuthViewModel(authRepo, backendRepo, sessionStore)
        advanceUntilIdle()

        assertTrue(vm.onGoogleSignInStarted())
        vm.signInWithGoogleIdToken("google-id-token-xyz")
        advanceUntilIdle()

        // Firebase login succeeded, backend failed -> DO NOT clear Firebase session!
        assertTrue(vm.uiState.value.isAuthenticated)
        assertNotNull(authRepo.getCurrentUser())
        assertFalse(vm.uiState.value.isReadyForHome)
        assertTrue(vm.uiState.value.hasBackendSyncFailure)
        assertEquals("Server backend tidak aktif.", vm.uiState.value.backendSyncError)
        assertEquals(1, backendRepo.callCount)

        // User taps Retry once backend comes online -> succeeds and transitions to Home
        backendAvailable = true
        vm.retryBackendSync()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isReadyForHome)
        assertFalse(vm.uiState.value.hasBackendSyncFailure)
        assertEquals("uid_google_1", sessionStore.getForFirebaseUid("uid_google_1")?.firebaseUid)
        assertEquals(2, backendRepo.callCount)
    }
}
