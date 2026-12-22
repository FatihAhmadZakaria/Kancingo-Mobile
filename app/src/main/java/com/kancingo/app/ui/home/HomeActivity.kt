package com.kancingo.app.ui.home

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.kancingo.app.R
import com.kancingo.app.auth.GoogleCredentialHelper
import com.kancingo.app.databinding.ActivityHomeBinding
import com.kancingo.app.ui.auth.MainActivity
import kotlinx.coroutines.launch

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private val viewModel: HomeViewModel by viewModels { HomeViewModelFactory() }

    private var hasNavigatedToAuth: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applySystemBarInsets()
        setupListeners()
        observeUiState()
    }

    private fun applySystemBarInsets() {
        val basePaddingHorizontal = resources.getDimensionPixelSize(R.dimen.screen_horizontal_padding)
        val basePaddingVertical = resources.getDimensionPixelSize(R.dimen.screen_vertical_padding)

        ViewCompat.setOnApplyWindowInsetsListener(binding.homeRootFrame) { _, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.homeContentRoot.updatePadding(
                left = basePaddingHorizontal + insets.left,
                top = basePaddingVertical + insets.top,
                right = basePaddingHorizontal + insets.right,
                bottom = basePaddingVertical + insets.bottom,
            )
            windowInsets
        }
    }

    private fun setupListeners() {
        binding.btnLogout.setOnClickListener {
            viewModel.logout {
                GoogleCredentialHelper.clearCredentialSession(applicationContext)
            }
        }
    }

    private fun observeUiState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    if (state.isSignedOut) {
                        navigateToAuthentication()
                        return@collect
                    }

                    val user = state.user
                    if (user != null) {
                        val displayName = user.resolvedDisplayName
                            ?: getString(R.string.home_welcome_fallback_name)
                        binding.tvWelcomeUser.text = getString(R.string.home_welcome_title, displayName)
                        binding.tvHomeEmail.text = user.email
                            ?: getString(R.string.home_value_unavailable)
                        binding.tvHomeProvider.text = user.providerDisplayName
                    }

                    binding.btnLogout.isEnabled = !state.isLoggingOut
                    binding.logoutProgress.isVisible = state.isLoggingOut
                    binding.btnLogout.text = if (state.isLoggingOut) {
                        ""
                    } else {
                        getString(R.string.action_logout)
                    }
                }
            }
        }
    }

    private fun navigateToAuthentication() {
        if (hasNavigatedToAuth) return
        hasNavigatedToAuth = true
        val intent = MainActivity.createIntent(this).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    companion object {
        fun createIntent(context: Context): Intent = Intent(context, HomeActivity::class.java)
    }
}
