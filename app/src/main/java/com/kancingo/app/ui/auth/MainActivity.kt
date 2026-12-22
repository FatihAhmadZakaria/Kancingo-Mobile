package com.kancingo.app.ui.auth

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.core.widget.doAfterTextChanged
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.transition.AutoTransition
import androidx.transition.TransitionManager
import com.google.android.material.textfield.TextInputLayout
import com.kancingo.app.R
import com.kancingo.app.auth.GoogleCredentialHelper
import com.kancingo.app.auth.GoogleCredentialResult
import com.kancingo.app.databinding.ActivityMainBinding
import com.kancingo.app.ui.home.HomeActivity
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: AuthViewModel by viewModels { AuthViewModelFactory() }

    private var lastRenderedMode: AuthMode? = null
    private var hasNavigatedToHome: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applyKeyboardAndSystemBarInsets()
        setupInputListeners()
        setupActionListeners()
        observeUiState()
    }

    private fun applyKeyboardAndSystemBarInsets() {
        val basePaddingStart = resources.getDimensionPixelSize(R.dimen.screen_horizontal_padding)
        val basePaddingEnd = resources.getDimensionPixelSize(R.dimen.screen_horizontal_padding)
        val basePaddingVertical = resources.getDimensionPixelSize(R.dimen.screen_vertical_padding)

        ViewCompat.setOnApplyWindowInsetsListener(binding.authRootFrame) { _, windowInsets ->
            val insets = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime(),
            )
            binding.authContentRoot.updatePadding(
                left = basePaddingStart + insets.left,
                top = basePaddingVertical + insets.top,
                right = basePaddingEnd + insets.right,
                bottom = basePaddingVertical + insets.bottom,
            )
            windowInsets
        }
    }

    private fun setupInputListeners() {
        binding.etFullName.doAfterTextChanged {
            viewModel.clearFullNameError()
        }
        binding.etEmail.doAfterTextChanged {
            viewModel.clearEmailError()
        }
        binding.etPassword.doAfterTextChanged {
            viewModel.clearPasswordError()
        }
        binding.etConfirmPassword.doAfterTextChanged {
            viewModel.clearConfirmPasswordError()
        }

        binding.etPassword.setOnEditorActionListener { _, actionId, _ ->
            if ((actionId == EditorInfo.IME_ACTION_DONE) &&
                (viewModel.uiState.value.mode == AuthMode.LOGIN)
            ) {
                submitCurrentForm()
                true
            } else {
                false
            }
        }

        binding.etConfirmPassword.setOnEditorActionListener { _, actionId, _ ->
            if ((actionId == EditorInfo.IME_ACTION_DONE) &&
                (viewModel.uiState.value.mode == AuthMode.REGISTER)
            ) {
                submitCurrentForm()
                true
            } else {
                false
            }
        }
    }

    private fun setupActionListeners() {
        binding.btnPrimarySubmit.setOnClickListener {
            submitCurrentForm()
        }

        binding.btnForgotPassword.setOnClickListener {
            if (viewModel.uiState.value.isLoading) return@setOnClickListener
            val currentEmail = binding.etEmail.text?.toString().orEmpty()
            PasswordResetDialog.show(
                context = this,
                initialEmail = currentEmail,
            ) { email, onComplete ->
                viewModel.sendPasswordReset(email, onComplete)
            }
        }

        binding.btnGoogleSignIn.setOnClickListener {
            launchGoogleSignIn()
        }

        binding.modeSwitchContainer.setOnClickListener {
            if (viewModel.uiState.value.isLoading) return@setOnClickListener
            hideKeyboard()
            viewModel.toggleMode()
        }
    }

    private fun submitCurrentForm() {
        if (viewModel.uiState.value.isLoading) return
        hideKeyboard()
        viewModel.submitForm(
            fullName = binding.etFullName.text?.toString().orEmpty(),
            email = binding.etEmail.text?.toString().orEmpty(),
            password = binding.etPassword.text?.toString().orEmpty(),
            confirmPassword = binding.etConfirmPassword.text?.toString().orEmpty(),
        )
    }

    private fun launchGoogleSignIn() {
        hideKeyboard()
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

    private fun observeUiState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    if (state.isAuthenticated) {
                        navigateToHome()
                        return@collect
                    }

                    binding.sessionLoadingIndicator.isVisible = state.isCheckingSession
                    binding.authScrollView.isVisible = !state.isCheckingSession

                    renderMode(state.mode)
                    renderFieldErrors(state)
                    renderLoadingAndActions(state)
                    binding.feedbackBanner.render(
                        errorMessage = state.errorMessage,
                        successMessage = state.successMessage,
                    )
                }
            }
        }
    }

    private fun renderMode(mode: AuthMode) {
        val previousMode = lastRenderedMode
        if (previousMode == mode) return
        lastRenderedMode = mode

        if (previousMode != null) {
            val transition = AutoTransition().apply {
                duration = 220L
                interpolator = FastOutSlowInInterpolator()
            }
            TransitionManager.beginDelayedTransition(binding.authContentRoot, transition)
            binding.etConfirmPassword.text?.clear()
        }

        val isRegister = mode == AuthMode.REGISTER

        binding.tvHeading.setText(
            if (isRegister) R.string.auth_register_heading else R.string.auth_login_heading,
        )
        binding.tvSubtitle.setText(
            if (isRegister) R.string.auth_register_subtitle else R.string.auth_login_subtitle,
        )

        binding.tilFullName.isVisible = isRegister
        binding.tilConfirmPassword.isVisible = isRegister
        binding.btnForgotPassword.isVisible = !isRegister

        binding.etPassword.imeOptions = if (isRegister) {
            EditorInfo.IME_ACTION_NEXT
        } else {
            EditorInfo.IME_ACTION_DONE
        }
        binding.etPassword.nextFocusForwardId = if (isRegister) {
            R.id.etConfirmPassword
        } else {
            0
        }

        binding.tvSwitchPrompt.setText(
            if (isRegister) {
                R.string.auth_switch_to_login_prompt
            } else {
                R.string.auth_switch_to_register_prompt
            },
        )
        binding.tvSwitchAction.setText(
            if (isRegister) {
                R.string.auth_switch_to_login_action
            } else {
                R.string.auth_switch_to_register_action
            },
        )
    }

    private fun renderFieldErrors(state: AuthUiState) {
        binding.tilFullName.setCleanError(state.fullNameError)
        binding.tilEmail.setCleanError(state.emailError)
        binding.tilPassword.setCleanError(state.passwordError)
        binding.tilConfirmPassword.setCleanError(state.confirmPasswordError)
    }

    private fun renderLoadingAndActions(state: AuthUiState) {
        val isBusy = state.isLoading
        val isEmailSubmitting = state.busyAction == AuthBusyAction.EMAIL_SUBMIT
        val isGoogleSubmitting = state.busyAction == AuthBusyAction.GOOGLE_SIGN_IN

        binding.etFullName.isEnabled = !isBusy
        binding.etEmail.isEnabled = !isBusy
        binding.etPassword.isEnabled = !isBusy
        binding.etConfirmPassword.isEnabled = !isBusy
        binding.btnForgotPassword.isEnabled = !isBusy
        binding.modeSwitchContainer.isEnabled = !isBusy

        binding.btnPrimarySubmit.isEnabled = !isBusy
        binding.primaryButtonProgress.isVisible = isEmailSubmitting
        binding.btnPrimarySubmit.text = when {
            isEmailSubmitting -> ""
            state.mode == AuthMode.REGISTER -> getString(R.string.auth_action_register)
            else -> getString(R.string.auth_action_login)
        }

        binding.btnGoogleSignIn.isEnabled = !isBusy
        binding.googleButtonProgress.isVisible = isGoogleSubmitting
        if (isGoogleSubmitting) {
            binding.btnGoogleSignIn.text = ""
            binding.btnGoogleSignIn.icon = null
        } else {
            binding.btnGoogleSignIn.setText(R.string.auth_action_continue_google)
            binding.btnGoogleSignIn.setIconResource(R.drawable.ic_google_logo)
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

    private fun hideKeyboard() {
        val focused = currentFocus ?: binding.root
        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(focused.windowToken, 0)
        focused.clearFocus()
    }

    private fun TextInputLayout.setCleanError(errorText: String?) {
        if (errorText.isNullOrBlank()) {
            error = null
            isErrorEnabled = false
        } else {
            isErrorEnabled = true
            error = errorText
        }
    }

    companion object {
        fun createIntent(context: Context): Intent = Intent(context, MainActivity::class.java)
    }
}
