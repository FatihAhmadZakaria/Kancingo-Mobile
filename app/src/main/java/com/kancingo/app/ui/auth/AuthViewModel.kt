package com.kancingo.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kancingo.app.auth.AuthRepository
import com.kancingo.app.auth.AuthResult
import com.kancingo.app.auth.AuthUser
import com.kancingo.app.auth.AuthValidator
import com.kancingo.app.data.remote.BackendResult
import com.kancingo.app.data.remote.BackendUserRepository
import com.kancingo.app.data.session.AppBackendSessionStore
import com.kancingo.app.data.session.BackendSessionStore
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val backendUserRepository: BackendUserRepository,
    private val backendSessionStore: BackendSessionStore = AppBackendSessionStore.instance,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AuthUiState(
            isCheckingSession = true,
            user = authRepository.getCurrentUser(),
        ),
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var syncJob: Job? = null
    private var syncingUid: String? = null

    init {
        observeAuthSession()
    }

    private fun observeAuthSession() {
        viewModelScope.launch {
            authRepository.observeAuthState().collect { currentUser ->
                if (currentUser == null) {
                    syncJob?.cancel()
                    syncJob = null
                    syncingUid = null
                    backendSessionStore.clear()
                    _uiState.update { state ->
                        state.copy(
                            isCheckingSession = false,
                            busyAction = if (state.busyAction == AuthBusyAction.BACKEND_SYNC) {
                                null
                            } else {
                                state.busyAction
                            },
                            user = null,
                            backendUser = null,
                            backendSyncError = null,
                        )
                    }
                } else {
                    syncBackendForUser(currentUser, forceRetry = false)
                }
            }
        }
    }

    private fun syncBackendForUser(user: AuthUser, forceRetry: Boolean) {
        val cached = backendSessionStore.getForFirebaseUid(user.uid)
        if (!forceRetry && cached != null) {
            _uiState.update { state ->
                state.copy(
                    isCheckingSession = false,
                    busyAction = null,
                    user = user,
                    backendUser = cached,
                    backendSyncError = null,
                    errorMessage = null,
                )
            }
            return
        }

        // Prevent duplicate in-flight /api/v1/users/me requests for the same user
        if (!forceRetry && syncingUid == user.uid && syncJob?.isActive == true) {
            return
        }

        // Do not auto-loop failed syncs on repeated auth state emissions; wait for explicit retry
        val currentState = _uiState.value
        if (!forceRetry &&
            currentState.user?.uid == user.uid &&
            !currentState.backendSyncError.isNullOrBlank()
        ) {
            return
        }

        syncJob?.cancel()
        syncingUid = user.uid
        _uiState.update { state ->
            state.copy(
                isCheckingSession = false,
                busyAction = AuthBusyAction.BACKEND_SYNC,
                user = user,
                backendUser = null,
                backendSyncError = null,
                errorMessage = null,
                successMessage = null,
            )
        }

        syncJob = viewModelScope.launch {
            try {
                when (val result = backendUserRepository.fetchCurrentUserProfile()) {
                    is BackendResult.Success -> {
                        if (authRepository.getFirebaseUid() != user.uid && _uiState.value.user?.uid != user.uid) {
                            return@launch
                        }
                        backendSessionStore.save(result.user)
                        _uiState.update { state ->
                            state.copy(
                                isCheckingSession = false,
                                busyAction = null,
                                user = user,
                                backendUser = result.user,
                                backendSyncError = null,
                                errorMessage = null,
                            )
                        }
                    }

                    else -> {
                        // Keep the active Firebase session intact so the user can retry without re-logging in
                        _uiState.update { state ->
                            state.copy(
                                isCheckingSession = false,
                                busyAction = null,
                                user = user,
                                backendUser = null,
                                backendSyncError = mapBackendFailureMessage(result),
                            )
                        }
                    }
                }
            } finally {
                if (syncingUid == user.uid) {
                    syncingUid = null
                }
            }
        }
    }

    private fun mapBackendFailureMessage(result: BackendResult): String = when (result) {
        is BackendResult.Success -> ""
        is BackendResult.BackendOffline -> result.message
        is BackendResult.NetworkError -> result.message
        is BackendResult.Timeout -> result.message
        is BackendResult.Unauthorized -> result.message
        is BackendResult.Forbidden -> result.message
        is BackendResult.ServerError -> result.message
        is BackendResult.ServiceUnavailable -> result.message
        is BackendResult.HttpError -> result.message
        is BackendResult.Unauthenticated -> result.message
    }

    fun retryBackendSync() {
        if (_uiState.value.isSyncingBackend) return
        val activeUser = _uiState.value.user ?: authRepository.getCurrentUser() ?: return
        syncBackendForUser(activeUser, forceRetry = true)
    }

    fun toggleMode() {
        val nextMode = when (_uiState.value.mode) {
            AuthMode.LOGIN -> AuthMode.REGISTER
            AuthMode.REGISTER -> AuthMode.LOGIN
        }
        setMode(nextMode)
    }

    fun setMode(targetMode: AuthMode) {
        if (_uiState.value.isLoading || (_uiState.value.mode == targetMode)) return
        _uiState.update { state ->
            state.copy(
                mode = targetMode,
                fullNameError = null,
                emailError = null,
                passwordError = null,
                confirmPasswordError = null,
                errorMessage = null,
                successMessage = null,
            )
        }
    }

    fun clearFullNameError() {
        if (_uiState.value.fullNameError != null) {
            _uiState.update { it.copy(fullNameError = null) }
        }
    }

    fun clearEmailError() {
        if (_uiState.value.emailError != null) {
            _uiState.update { it.copy(emailError = null) }
        }
    }

    fun clearPasswordError() {
        if (_uiState.value.passwordError != null) {
            _uiState.update { it.copy(passwordError = null) }
        }
    }

    fun clearConfirmPasswordError() {
        if (_uiState.value.confirmPasswordError != null) {
            _uiState.update { it.copy(confirmPasswordError = null) }
        }
    }

    fun submitForm(
        fullName: String,
        email: String,
        password: String,
        confirmPassword: String,
    ) {
        if (_uiState.value.isLoading) return
        when (_uiState.value.mode) {
            AuthMode.LOGIN -> login(email = email, password = password)
            AuthMode.REGISTER -> register(
                fullName = fullName,
                email = email,
                password = password,
                confirmPassword = confirmPassword,
            )
        }
    }

    fun login(email: String, password: String) {
        if (_uiState.value.isLoading) return

        val emailError = AuthValidator.validateEmail(email)
        val passwordError = AuthValidator.validatePassword(password)
        if (emailError != null || passwordError != null) {
            _uiState.update {
                it.copy(
                    emailError = emailError,
                    passwordError = passwordError,
                    errorMessage = null,
                    successMessage = null,
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    busyAction = AuthBusyAction.EMAIL_SUBMIT,
                    fullNameError = null,
                    emailError = null,
                    passwordError = null,
                    confirmPasswordError = null,
                    errorMessage = null,
                    successMessage = null,
                )
            }
            when (val result = authRepository.login(email, password)) {
                is AuthResult.Success -> syncBackendForUser(result.data, forceRetry = true)

                is AuthResult.Error -> _uiState.update {
                    it.copy(
                        busyAction = null,
                        errorMessage = result.message,
                    )
                }
            }
        }
    }

    fun register(
        fullName: String,
        email: String,
        password: String,
        confirmPassword: String,
    ) {
        if (_uiState.value.isLoading) return

        val nameError = AuthValidator.validateFullName(fullName)
        val emailError = AuthValidator.validateEmail(email)
        val passwordError = AuthValidator.validatePassword(password)
        val confirmError = AuthValidator.validateConfirmPassword(password, confirmPassword)

        if (nameError != null || emailError != null || passwordError != null || confirmError != null) {
            _uiState.update {
                it.copy(
                    fullNameError = nameError,
                    emailError = emailError,
                    passwordError = passwordError,
                    confirmPasswordError = confirmError,
                    errorMessage = null,
                    successMessage = null,
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    busyAction = AuthBusyAction.EMAIL_SUBMIT,
                    fullNameError = null,
                    emailError = null,
                    passwordError = null,
                    confirmPasswordError = null,
                    errorMessage = null,
                    successMessage = null,
                )
            }
            when (val result = authRepository.registerWithProfile(fullName, email, password)) {
                is AuthResult.Success -> syncBackendForUser(result.data, forceRetry = true)

                is AuthResult.Error -> _uiState.update {
                    it.copy(
                        busyAction = null,
                        errorMessage = result.message,
                    )
                }
            }
        }
    }

    fun onGoogleSignInStarted(): Boolean {
        if (_uiState.value.isLoading) return false
        _uiState.update {
            it.copy(
                busyAction = AuthBusyAction.GOOGLE_SIGN_IN,
                fullNameError = null,
                emailError = null,
                passwordError = null,
                confirmPasswordError = null,
                errorMessage = null,
                successMessage = null,
            )
        }
        return true
    }

    fun onGoogleSignInCancelled() {
        _uiState.update {
            it.copy(busyAction = null)
        }
    }

    fun onGoogleSignInFailed(message: String) {
        _uiState.update {
            it.copy(
                busyAction = null,
                errorMessage = message,
                successMessage = null,
            )
        }
    }

    fun signInWithGoogleIdToken(googleIdToken: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    busyAction = AuthBusyAction.GOOGLE_SIGN_IN,
                    errorMessage = null,
                    successMessage = null,
                )
            }
            when (val result = authRepository.signInWithGoogle(googleIdToken)) {
                is AuthResult.Success -> syncBackendForUser(result.data, forceRetry = true)

                is AuthResult.Error -> _uiState.update {
                    it.copy(
                        busyAction = null,
                        errorMessage = result.message,
                    )
                }
            }
        }
    }

    fun sendPasswordReset(
        email: String,
        onResult: ((success: Boolean, errorMessage: String?) -> Unit)? = null,
    ) {
        if (_uiState.value.isLoading) return

        val emailValidationError = AuthValidator.validateEmail(email)
        if (emailValidationError != null) {
            if (onResult != null) {
                onResult(false, emailValidationError)
            } else {
                _uiState.update {
                    it.copy(
                        emailError = emailValidationError,
                        errorMessage = null,
                        successMessage = null,
                    )
                }
            }
            return
        }

        val cleanEmail = email.trim()
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    busyAction = AuthBusyAction.PASSWORD_RESET,
                    errorMessage = null,
                    successMessage = null,
                )
            }
            when (val result = authRepository.sendPasswordResetEmail(cleanEmail)) {
                is AuthResult.Success -> {
                    _uiState.update {
                        it.copy(
                            busyAction = null,
                            errorMessage = null,
                            successMessage = "Password reset link sent to $cleanEmail. Please check your inbox.",
                        )
                    }
                    onResult?.invoke(true, null)
                }

                is AuthResult.Error -> {
                    _uiState.update {
                        it.copy(
                            busyAction = null,
                            errorMessage = if (onResult == null) result.message else null,
                        )
                    }
                    onResult?.invoke(false, result.message)
                }
            }
        }
    }

    fun logout(onBeforeFirebaseSignOut: (suspend () -> Unit)? = null) {
        viewModelScope.launch {
            syncJob?.cancel()
            syncJob = null
            syncingUid = null
            backendSessionStore.clear()
            onBeforeFirebaseSignOut?.invoke()
            authRepository.logout()
            _uiState.update {
                it.copy(
                    busyAction = null,
                    isCheckingSession = false,
                    user = null,
                    backendUser = null,
                    backendSyncError = null,
                    errorMessage = null,
                    successMessage = null,
                )
            }
        }
    }
}
