package com.kancingo.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kancingo.app.auth.AuthRepository
import com.kancingo.app.auth.AuthResult
import com.kancingo.app.data.remote.BackendResult
import com.kancingo.app.data.remote.BackendUserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val backendUserRepository: BackendUserRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AuthUiState(
            isCheckingSession = true,
            user = authRepository.getCurrentUser(),
        ),
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        observeAuthSession()
    }

    private fun observeAuthSession() {
        viewModelScope.launch {
            authRepository.observeAuthState().collect { currentUser ->
                _uiState.update { state ->
                    if (currentUser == null) {
                        state.copy(
                            isCheckingSession = false,
                            user = null,
                            tokenStatusMessage = null,
                            backendStatusMessage = null,
                        )
                    } else {
                        state.copy(
                            isCheckingSession = false,
                            user = currentUser,
                        )
                    }
                }
            }
        }
    }

    fun register(email: String, password: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    statusMessage = null,
                )
            }
            when (val result = authRepository.register(email, password)) {
                is AuthResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        isCheckingSession = false,
                        user = result.data,
                        statusMessage = "Registrasi berhasil.",
                        errorMessage = null,
                    )
                }

                is AuthResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = result.message,
                        statusMessage = null,
                    )
                }
            }
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    statusMessage = null,
                )
            }
            when (val result = authRepository.login(email, password)) {
                is AuthResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        isCheckingSession = false,
                        user = result.data,
                        statusMessage = "Login berhasil.",
                        errorMessage = null,
                    )
                }

                is AuthResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = result.message,
                        statusMessage = null,
                    )
                }
            }
        }
    }

    fun logout() {
        authRepository.logout()
        _uiState.update {
            it.copy(
                isLoading = false,
                isCheckingSession = false,
                user = null,
                errorMessage = null,
                statusMessage = "Anda telah keluar dari akun.",
                tokenStatusMessage = null,
                backendStatusMessage = null,
            )
        }
    }

    fun checkIdTokenAvailability() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, errorMessage = null)
            }
            when (val result = authRepository.getIdToken(forceRefresh = false)) {
                is AuthResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        // Never expose or log the raw Firebase ID Token
                        tokenStatusMessage = "Firebase ID Token berhasil diperoleh (disembunyikan demi keamanan).",
                    )
                }

                is AuthResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        tokenStatusMessage = "Gagal memperoleh ID Token: ${result.message}",
                    )
                }
            }
        }
    }

    fun verifyBackendConnection() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    backendStatusMessage = "Menghubungi /api/v1/users/me...",
                )
            }
            val message = when (val result = backendUserRepository.fetchCurrentUserProfile()) {
                is BackendResult.Success ->
                    "HTTP 200 OK — UID terverifikasi backend: ${result.user.firebaseUid} " +
                        "(maks. persetujuan: ${result.user.policyLimits.maxApprovedMinutes} menit)"

                is BackendResult.Unauthenticated ->
                    "Belum terautentikasi: ${result.message}"

                is BackendResult.Unauthorized ->
                    "HTTP 401 Unauthorized (${result.errorCode ?: "UNAUTHORIZED"}): ${result.message}"

                is BackendResult.Forbidden ->
                    "HTTP 403 Forbidden (${result.errorCode ?: "FORBIDDEN"}): ${result.message}"

                is BackendResult.ServiceUnavailable ->
                    "HTTP 503 Service Unavailable (${result.errorCode ?: "SERVICE_UNAVAILABLE"}): ${result.message}"

                is BackendResult.HttpError ->
                    "HTTP ${result.statusCode} (${result.errorCode ?: "HTTP_ERROR"}): ${result.message}"

                is BackendResult.NetworkError ->
                    "Gagal koneksi jaringan: ${result.message}"
            }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    backendStatusMessage = message,
                )
            }
        }
    }
}
