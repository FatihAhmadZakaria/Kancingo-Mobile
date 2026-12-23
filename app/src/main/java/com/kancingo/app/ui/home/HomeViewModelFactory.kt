package com.kancingo.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.kancingo.app.auth.AuthRepositoryImpl
import com.kancingo.app.auth.FirebaseAuthDataSourceImpl
import com.kancingo.app.data.remote.BackendUserRepositoryImpl
import com.kancingo.app.data.remote.RetrofitClientFactory
import com.kancingo.app.data.session.AppBackendSessionStore

class HomeViewModelFactory : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
            val authRepository = AuthRepositoryImpl(FirebaseAuthDataSourceImpl())
            val apiService = RetrofitClientFactory.createApiService()
            val backendUserRepository = BackendUserRepositoryImpl(
                authRepository = authRepository,
                apiService = apiService,
            )
            return HomeViewModel(
                authRepository = authRepository,
                backendUserRepository = backendUserRepository,
                backendSessionStore = AppBackendSessionStore.instance,
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
