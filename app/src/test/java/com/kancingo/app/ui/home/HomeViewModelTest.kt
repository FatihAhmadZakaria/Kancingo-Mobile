package com.kancingo.app.ui.home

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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class StubHomeBackendRepository(
    var handler: () -> BackendResult,
) : BackendUserRepository {
    var callCount: Int = 0
        private set

    override suspend fun fetchCurrentUserProfile(): BackendResult {
        callCount += 1
        return handler()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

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
    fun `reuses already synced backend session without redundant HTTP call and clears on logout`() = runTest {
        val initialUser = AuthUser(
            uid = "uid_home_1",
            email = "calm@kancingo.test",
            isEmailVerified = true,
            displayName = "Budi Santoso",
            providerId = AuthUser.PROVIDER_GOOGLE,
        )
        val syncedUser = UserMeDto(
            id = "backend-uuid-1",
            firebaseUid = "uid_home_1",
            createdAt = "2026-12-23T01:00:00Z",
            updatedAt = "2026-12-23T01:00:00Z",
            policyLimits = PolicyLimitsDto(30, 15, 5, 10, 30),
        )
        val sessionStore = InMemoryBackendSessionStore().apply { save(syncedUser) }
        val backendRepo = StubHomeBackendRepository {
            BackendResult.Success(syncedUser, "OK")
        }

        val dataSource = FakeFirebaseAuthDataSource(initialUser = initialUser)
        val vm = HomeViewModel(
            authRepository = AuthRepositoryImpl(dataSource),
            backendUserRepository = backendRepo,
            backendSessionStore = sessionStore,
            currentHourProvider = { 8 },
        )
        advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.isSignedOut)
        assertEquals(0, backendRepo.callCount)
        assertEquals(TimeOfDayGreeting.MORNING, state.greeting)
        assertEquals(HomeTab.HOME, state.selectedTab)
        assertEquals(CapybaraMoodUiState.Unavailable, state.capybaraMoodState)
        assertTrue(state.protectionStatusState is ProtectionStatusUiState.Loaded)
        assertEquals(
            15,
            (state.protectionStatusState as ProtectionStatusUiState.Loaded).policyLimits.maxApprovedMinutes,
        )
        assertEquals(
            TimeBankUiState.Unavailable(policyMaxApprovedMinutes = 15),
            state.timeBankState,
        )
        assertEquals("Budi Santoso", state.user?.resolvedDisplayName)

        var clearedCredentialSession = false
        vm.logout {
            clearedCredentialSession = true
        }
        advanceUntilIdle()

        assertTrue(clearedCredentialSession)
        assertTrue(vm.uiState.value.isSignedOut)
        assertNull(vm.uiState.value.user)
        assertNull(vm.uiState.value.backendUser)
        assertNull(sessionStore.session.value)
    }

    @Test
    fun `exposes error state when backend sync fails and recovers cleanly on retry`() = runTest {
        val initialUser = AuthUser(
            uid = "uid_retry_1",
            email = "retry@kancingo.test",
            isEmailVerified = true,
            displayName = "Sari",
        )
        val syncedUser = UserMeDto(
            id = "backend-uuid-retry",
            firebaseUid = "uid_retry_1",
            createdAt = "2026-12-23T02:00:00Z",
            updatedAt = "2026-12-23T02:00:00Z",
            policyLimits = PolicyLimitsDto(25, 10, 3, 8, 14),
        )
        var shouldFail = true
        val backendRepo = StubHomeBackendRepository {
            if (shouldFail) {
                BackendResult.BackendOffline("Server backend tidak aktif.")
            } else {
                BackendResult.Success(syncedUser, "OK")
            }
        }
        val sessionStore = InMemoryBackendSessionStore()
        val vm = HomeViewModel(
            authRepository = AuthRepositoryImpl(FakeFirebaseAuthDataSource(initialUser = initialUser)),
            backendUserRepository = backendRepo,
            backendSessionStore = sessionStore,
            currentHourProvider = { 16 },
        )
        advanceUntilIdle()

        assertEquals(1, backendRepo.callCount)
        assertEquals(TimeOfDayGreeting.EVENING, vm.uiState.value.greeting)
        assertTrue(vm.uiState.value.protectionStatusState is ProtectionStatusUiState.Error)
        assertTrue(vm.uiState.value.timeBankState is TimeBankUiState.Error)

        shouldFail = false
        vm.retryBackendSync()
        advanceUntilIdle()

        assertEquals(2, backendRepo.callCount)
        val protectionState = vm.uiState.value.protectionStatusState
        assertTrue(protectionState is ProtectionStatusUiState.Loaded)
        assertEquals(10, (protectionState as ProtectionStatusUiState.Loaded).policyLimits.maxApprovedMinutes)
        assertEquals(
            TimeBankUiState.Unavailable(policyMaxApprovedMinutes = 10),
            vm.uiState.value.timeBankState,
        )
    }

    @Test
    fun `switches bottom navigation tabs, refreshes greeting, and computes TimeBank progress`() = runTest {
        val initialUser = AuthUser(
            uid = "uid_nav_1",
            email = "nav@kancingo.test",
            isEmailVerified = true,
        )
        val syncedUser = UserMeDto(
            id = "backend-uuid-nav",
            firebaseUid = "uid_nav_1",
            createdAt = "2026-12-23T02:00:00Z",
            updatedAt = "2026-12-23T02:00:00Z",
            policyLimits = PolicyLimitsDto(30, 15, 5, 10, 30),
        )
        val sessionStore = InMemoryBackendSessionStore().apply { save(syncedUser) }
        val vm = HomeViewModel(
            authRepository = AuthRepositoryImpl(FakeFirebaseAuthDataSource(initialUser = initialUser)),
            backendUserRepository = StubHomeBackendRepository { BackendResult.Success(syncedUser, "OK") },
            backendSessionStore = sessionStore,
            currentHourProvider = { 9 },
        )
        advanceUntilIdle()

        vm.selectTab(HomeTab.LOCKER)
        assertEquals(HomeTab.LOCKER, vm.uiState.value.selectedTab)

        vm.selectTab(HomeTab.STATS)
        assertEquals(HomeTab.STATS, vm.uiState.value.selectedTab)

        vm.selectTab(HomeTab.SETTINGS)
        assertEquals(HomeTab.SETTINGS, vm.uiState.value.selectedTab)

        vm.refreshGreeting(20)
        assertEquals(TimeOfDayGreeting.NIGHT, vm.uiState.value.greeting)

        val availableTimeBank = TimeBankUiState.Available(
            remainingMinutes = 45,
            usedMinutes = 15,
            totalMinutes = 60,
        )
        assertEquals(25, availableTimeBank.progressPercent)
    }
}
