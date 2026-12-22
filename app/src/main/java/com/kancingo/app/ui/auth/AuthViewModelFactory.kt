package com.kancingo.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.kancingo.app.auth.AuthRepositoryImpl
import com.kancingo.app.auth.FirebaseAuthDataSourceImpl

class AuthViewModelFactory : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
            val authRepository = AuthRepositoryImpl(FirebaseAuthDataSourceImpl())
            return AuthViewModel(authRepository = authRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
