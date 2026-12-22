package com.kancingo.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.kancingo.app.auth.AuthRepositoryImpl
import com.kancingo.app.auth.FirebaseAuthDataSourceImpl

class HomeViewModelFactory : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
            val authRepository = AuthRepositoryImpl(FirebaseAuthDataSourceImpl())
            return HomeViewModel(authRepository = authRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
