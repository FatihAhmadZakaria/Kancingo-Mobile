package com.kancingo.app.ui.auth

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.appcompat.app.AlertDialog
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.kancingo.app.R
import com.kancingo.app.databinding.DialogPasswordResetBinding

/**
 * Minimalist dialog for sending a Firebase password reset email.
 */
object PasswordResetDialog {

    fun show(
        context: Context,
        initialEmail: String,
        onSendReset: (
            email: String,
            onComplete: (success: Boolean, errorMessage: String?) -> Unit,
        ) -> Unit,
    ) {
        val binding = DialogPasswordResetBinding.inflate(LayoutInflater.from(context))
        if (initialEmail.isNotBlank()) {
            binding.etResetEmail.setText(initialEmail.trim())
            binding.etResetEmail.setSelection(binding.etResetEmail.text?.length ?: 0)
        }

        val dialog = AlertDialog.Builder(context)
            .setView(binding.root)
            .setCancelable(true)
            .create()

        dialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())

        fun setSubmitting(submitting: Boolean) {
            dialog.setCanceledOnTouchOutside(!submitting)
            dialog.setCancelable(!submitting)
            binding.etResetEmail.isEnabled = !submitting
            binding.btnResetCancel.isEnabled = !submitting
            binding.btnResetSubmit.isEnabled = !submitting
            binding.btnResetSubmit.text = if (submitting) {
                ""
            } else {
                context.getString(R.string.reset_password_send)
            }
            binding.resetProgress.isVisible = submitting
        }

        fun submit() {
            val email = binding.etResetEmail.text?.toString().orEmpty()
            binding.tilResetEmail.error = null
            setSubmitting(true)
            onSendReset(email) { success, errorMessage ->
                if (!dialog.isShowing) return@onSendReset
                if (success) {
                    dialog.dismiss()
                } else {
                    setSubmitting(false)
                    binding.tilResetEmail.error = errorMessage
                }
            }
        }

        binding.etResetEmail.doAfterTextChanged {
            if (binding.tilResetEmail.error != null) {
                binding.tilResetEmail.error = null
            }
        }

        binding.etResetEmail.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE && binding.btnResetSubmit.isEnabled) {
                submit()
                true
            } else {
                false
            }
        }

        binding.btnResetCancel.setOnClickListener {
            dialog.dismiss()
        }

        binding.btnResetSubmit.setOnClickListener {
            submit()
        }

        dialog.show()
        val marginPx = (24 * context.resources.displayMetrics.density).toInt()
        val maxWidthPx = (420 * context.resources.displayMetrics.density).toInt()
        val screenWidth = context.resources.displayMetrics.widthPixels
        val targetWidth = (screenWidth - marginPx * 2).coerceAtMost(maxWidthPx)
        dialog.window?.setLayout(targetWidth, ViewGroup.LayoutParams.WRAP_CONTENT)
    }
}
