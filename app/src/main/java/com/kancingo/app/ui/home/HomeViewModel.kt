package com.kancingo.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kancingo.app.auth.AuthRepository
import com.kancingo.app.auth.AuthUser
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

class HomeViewModel(
    private val authRepository: AuthRepository,
    private val backendUserRepository: BackendUserRepository,
    private val backendSessionStore: BackendSessionStore = AppBackendSessionStore.instance,
    private val currentHourProvider: () -> Int = { GreetingProvider.currentHourOfDay() },
) : ViewModel() {

    private val initialUser = authRepository.getCurrentUser()
    private val _uiState = MutableStateFlow(
        HomeUiState(
            isCheckingSession = true,
            user = initialUser,
            backendUser = initialUser?.let { backendSessionStore.getForFirebaseUid(it.uid) },
            greeting = GreetingProvider.resolve(currentHourProvider()),
        ),
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var syncJob: Job? = null
    private var syncingUid: String? = null

    init {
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
                            isSyncingBackend = false,
                            isLoggingOut = false,
                            user = null,
                            backendUser = null,
                            backendSyncError = null,
                        )
                    }
                } else {
                    val cached = backendSessionStore.getForFirebaseUid(currentUser.uid)
                    _uiState.update { state ->
                        state.copy(
                            isCheckingSession = false,
                            user = currentUser,
                            backendUser = cached ?: state.backendUser?.takeIf { it.firebaseUid == currentUser.uid },
                        )
                    }
                    if (cached == null) {
                        syncBackend(currentUser, forceRetry = false)
                    }
                }
            }
        }
    }

    fun selectTab(tab: HomeTab) {
        if (_uiState.value.selectedTab == tab) return
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun refreshGreeting(hourOfDay: Int = currentHourProvider()) {
        val updatedGreeting = GreetingProvider.resolve(hourOfDay)
        if (_uiState.value.greeting != updatedGreeting) {
            _uiState.update { it.copy(greeting = updatedGreeting) }
        }
    }

    fun retryBackendSync() {
        val currentUser = _uiState.value.user ?: authRepository.getCurrentUser() ?: return
        syncBackend(currentUser, forceRetry = true)
    }

    private fun syncBackend(user: AuthUser, forceRetry: Boolean) {
        if (!forceRetry && syncingUid == user.uid && syncJob?.isActive == true) return
        if (!forceRetry && !_uiState.value.backendSyncError.isNullOrBlank()) return

        syncJob?.cancel()
        syncingUid = user.uid
        _uiState.update {
            it.copy(
                isSyncingBackend = true,
                backendSyncError = null,
            )
        }

        syncJob = viewModelScope.launch {
            try {
                when (val result = backendUserRepository.fetchCurrentUserProfile()) {
                    is BackendResult.Success -> {
                        backendSessionStore.save(result.user)
                        _uiState.update {
                            it.copy(
                                isSyncingBackend = false,
                                backendUser = result.user,
                                backendSyncError = null,
                            )
                        }
                    }

                    else -> {
                        // Do not clear Firebase session when backend is temporarily unavailable
                        val message = when (result) {
                            is BackendResult.BackendOffline -> result.message
                            is BackendResult.NetworkError -> result.message
                            is BackendResult.Timeout -> result.message
                            is BackendResult.Unauthorized -> result.message
                            is BackendResult.Forbidden -> result.message
                            is BackendResult.ServerError -> result.message
                            is BackendResult.ServiceUnavailable -> result.message
                            is BackendResult.HttpError -> result.message
                            is BackendResult.Unauthenticated -> result.message
                            is BackendResult.Success -> null
                        }
                        _uiState.update {
                            it.copy(
                                isSyncingBackend = false,
                                backendSyncError = message,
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

    fun logout(onBeforeFirebaseSignOut: (suspend () -> Unit)? = null) {
        if (_uiState.value.isLoggingOut) return
        viewModelScope.launch {
            syncJob?.cancel()
            syncJob = null
            syncingUid = null
            _uiState.update { it.copy(isLoggingOut = true) }
            backendSessionStore.clear()
            onBeforeFirebaseSignOut?.invoke()
            authRepository.logout()
            _uiState.update {
                it.copy(
                    isCheckingSession = false,
                    isSyncingBackend = false,
                    isLoggingOut = false,
                    user = null,
                    backendUser = null,
                    backendSyncError = null,
                )
            }
        }
    }
}
