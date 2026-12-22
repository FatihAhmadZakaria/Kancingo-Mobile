package com.kancingo.app.ui.auth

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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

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
        val existingUser = AuthUser(
            uid = "uid_persisted",
            email = "persisted@kancingo.test",
            isEmailVerified = true,
            displayName = "Persisted User",
        )
        val authRepo = AuthRepositoryImpl(FakeFirebaseAuthDataSource(initialUser = existingUser))

        val vm = AuthViewModel(authRepo)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.isCheckingSession)
        assertTrue(state.isAuthenticated)
        assertEquals("uid_persisted", state.firebaseUid)
        assertEquals("Persisted User", state.user?.resolvedDisplayName)
    }

    @Test
    fun `mode toggle clears validation errors and register validates matching 8+ char passwords`() = runTest {
        val authRepo = AuthRepositoryImpl(FakeFirebaseAuthDataSource())
        val vm = AuthViewModel(authRepo)
        advanceUntilIdle()

        assertEquals(AuthMode.LOGIN, vm.uiState.value.mode)

        vm.toggleMode()
        assertEquals(AuthMode.REGISTER, vm.uiState.value.mode)

        vm.submitForm(
            fullName = "",
            email = "invalid-email",
            password = "short",
            confirmPassword = "mismatch",
        )
        assertNotNull(vm.uiState.value.fullNameError)
        assertNotNull(vm.uiState.value.emailError)
        assertNotNull(vm.uiState.value.passwordError)
        assertNotNull(vm.uiState.value.confirmPasswordError)
        assertFalse(vm.uiState.value.isAuthenticated)

        // Switching mode clears field errors
        vm.toggleMode()
        assertEquals(AuthMode.LOGIN, vm.uiState.value.mode)
        assertNull(vm.uiState.value.fullNameError)
        assertNull(vm.uiState.value.emailError)
        assertNull(vm.uiState.value.passwordError)
        assertNull(vm.uiState.value.confirmPasswordError)

        // Switch back to Register and submit valid details
        vm.toggleMode()
        vm.submitForm(
            fullName = "Ayu Lestari",
            email = "ayu@kancingo.test",
            password = "password123",
            confirmPassword = "password123",
        )
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isAuthenticated)
        assertEquals("Ayu Lestari", vm.uiState.value.user?.displayName)
        assertEquals("Email & Password", vm.uiState.value.user?.providerDisplayName)
    }

    @Test
    fun `google sign in and password reset update state cleanly`() = runTest {
        val dataSource = FakeFirebaseAuthDataSource()
        val authRepo = AuthRepositoryImpl(dataSource)
        val vm = AuthViewModel(authRepo)
        advanceUntilIdle()

        var resetCallbackSuccess: Boolean? = null
        vm.sendPasswordReset("member@kancingo.test") { success, _ ->
            resetCallbackSuccess = success
        }
        advanceUntilIdle()

        assertEquals(true, resetCallbackSuccess)
        assertTrue(vm.uiState.value.successMessage.orEmpty().contains("member@kancingo.test"))

        assertTrue(vm.onGoogleSignInStarted())
        assertFalse(vm.onGoogleSignInStarted()) // prevents repeated submission while loading
        vm.onGoogleSignInCancelled()
        assertFalse(vm.uiState.value.isLoading)

        assertTrue(vm.onGoogleSignInStarted())
        vm.signInWithGoogleIdToken("google-id-token-xyz")
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isAuthenticated)
        assertEquals("Google", vm.uiState.value.user?.providerDisplayName)

        vm.logout()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isAuthenticated)
        assertNull(vm.uiState.value.user)
    }
}
