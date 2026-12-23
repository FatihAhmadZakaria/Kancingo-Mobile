package com.kancingo.app.ui.auth

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.kancingo.app.auth.GoogleCredentialHelper
import com.kancingo.app.auth.GoogleCredentialResult
import com.kancingo.app.ui.home.HomeActivity
import com.kancingo.app.ui.theme.KancingoTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: AuthViewModel by viewModels { AuthViewModelFactory() }
    private var hasNavigatedToHome: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )

        setContent {
            KancingoTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(state.isReadyForHome) {
                    if (state.isReadyForHome) {
                        navigateToHome()
                    }
                }

                AuthScreen(
                    state = state,
                    onToggleMode = viewModel::toggleMode,
                    onClearFullNameError = viewModel::clearFullNameError,
                    onClearEmailError = viewModel::clearEmailError,
                    onClearPasswordError = viewModel::clearPasswordError,
                    onClearConfirmPasswordError = viewModel::clearConfirmPasswordError,
                    onSubmitForm = viewModel::submitForm,
                    onGoogleSignInClick = ::launchGoogleSignIn,
                    onSendPasswordReset = viewModel::sendPasswordReset,
                    onRetryBackendSync = viewModel::retryBackendSync,
                    onLogoutClick = {
                        viewModel.logout {
                            GoogleCredentialHelper.clearCredentialSession(applicationContext)
                        }
                    },
                )
            }
        }
    }

    private fun launchGoogleSignIn() {
        if (!viewModel.onGoogleSignInStarted()) return

        lifecycleScope.launch {
            when (val credentialResult = GoogleCredentialHelper.requestGoogleIdToken(this@MainActivity)) {
                is GoogleCredentialResult.Success -> {
                    viewModel.signInWithGoogleIdToken(credentialResult.idToken)
                }

                is GoogleCredentialResult.Cancelled -> {
                    viewModel.onGoogleSignInCancelled()
                }

                is GoogleCredentialResult.Failure -> {
                    viewModel.onGoogleSignInFailed(credentialResult.message)
                }
            }
        }
    }

    private fun navigateToHome() {
        if (hasNavigatedToHome) return
        hasNavigatedToHome = true
        val intent = HomeActivity.createIntent(this).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    companion object {
        fun createIntent(context: Context): Intent = Intent(context, MainActivity::class.java)
    }
}
