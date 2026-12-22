package com.kancingo.app.ui.home

import com.kancingo.app.auth.AuthRepositoryImpl
import com.kancingo.app.auth.AuthUser
import com.kancingo.app.auth.FakeFirebaseAuthDataSource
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
    fun `exposes authenticated user profile and marks signed out after logout`() = runTest {
        val initialUser = AuthUser(
            uid = "uid_home_1",
            email = "calm@kancingo.test",
            isEmailVerified = true,
            displayName = "Budi Santoso",
            providerId = AuthUser.PROVIDER_GOOGLE,
        )
        val dataSource = FakeFirebaseAuthDataSource(initialUser = initialUser)
        val vm = HomeViewModel(AuthRepositoryImpl(dataSource))
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isSignedOut)
        assertEquals("Budi Santoso", vm.uiState.value.user?.resolvedDisplayName)
        assertEquals("calm@kancingo.test", vm.uiState.value.user?.email)
        assertEquals("Google", vm.uiState.value.user?.providerDisplayName)

        var clearedCredentialSession = false
        vm.logout {
            clearedCredentialSession = true
        }
        advanceUntilIdle()

        assertTrue(clearedCredentialSession)
        assertTrue(vm.uiState.value.isSignedOut)
        assertNull(vm.uiState.value.user)
    }
}
