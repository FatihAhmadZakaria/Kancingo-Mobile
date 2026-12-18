package com.kancingo.app.ui.auth

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.kancingo.app.BuildConfig
import com.kancingo.app.R
import com.kancingo.app.databinding.ActivityMainBinding
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: AuthViewModel by viewModels { AuthViewModelFactory() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.tvBackendUrl.text = getString(R.string.label_backend_url, BuildConfig.BACKEND_BASE_URL)
        setupListeners()
        observeUiState()
    }

    private fun setupListeners() {
        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text?.toString().orEmpty()
            val password = binding.etPassword.text?.toString().orEmpty()
            binding.etPassword.text?.clear()
            viewModel.login(email, password)
        }

        binding.btnRegister.setOnClickListener {
            val email = binding.etEmail.text?.toString().orEmpty()
            val password = binding.etPassword.text?.toString().orEmpty()
            binding.etPassword.text?.clear()
            viewModel.register(email, password)
        }

        binding.btnCheckToken.setOnClickListener {
            viewModel.checkIdTokenAvailability()
        }

        binding.btnTestBackend.setOnClickListener {
            viewModel.verifyBackendConnection()
        }

        binding.btnLogout.setOnClickListener {
            viewModel.logout()
        }
    }

    private fun observeUiState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.progressBar.isVisible = state.isCheckingSession || state.isLoading
                    binding.authFormContainer.isVisible = !state.isCheckingSession && !state.isAuthenticated
                    binding.sessionContainer.isVisible = !state.isCheckingSession && state.isAuthenticated

                    binding.btnLogin.isEnabled = !state.isLoading
                    binding.btnRegister.isEnabled = !state.isLoading
                    binding.btnCheckToken.isEnabled = !state.isLoading
                    binding.btnTestBackend.isEnabled = !state.isLoading
                    binding.btnLogout.isEnabled = !state.isLoading

                    binding.tvError.isVisible = !state.errorMessage.isNullOrBlank()
                    binding.tvError.text = state.errorMessage.orEmpty()

                    binding.tvStatus.isVisible = !state.statusMessage.isNullOrBlank()
                    binding.tvStatus.text = state.statusMessage.orEmpty()

                    val user = state.user
                    if (user != null) {
                        binding.tvUserEmail.text = getString(
                            R.string.label_user_email,
                            user.email ?: "-",
                        )
                        binding.tvUserUid.text = getString(R.string.label_firebase_uid, user.uid)
                    }

                    binding.tvTokenStatus.isVisible = !state.tokenStatusMessage.isNullOrBlank()
                    binding.tvTokenStatus.text = state.tokenStatusMessage.orEmpty()

                    binding.tvBackendStatus.isVisible = !state.backendStatusMessage.isNullOrBlank()
                    binding.tvBackendStatus.text = state.backendStatusMessage.orEmpty()
                }
            }
        }
    }
}
