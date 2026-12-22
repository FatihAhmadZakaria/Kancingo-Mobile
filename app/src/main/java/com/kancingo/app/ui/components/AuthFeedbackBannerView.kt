package com.kancingo.app.ui.components

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.LayoutInflater
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.kancingo.app.R
import com.kancingo.app.databinding.ViewAuthFeedbackBannerBinding

/**
 * Reusable calm banner displaying user-facing authentication errors or positive confirmations.
 */
class AuthFeedbackBannerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val binding = ViewAuthFeedbackBannerBinding.inflate(LayoutInflater.from(context), this)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.TOP
        val horizontalPadding = (14 * resources.displayMetrics.density).toInt()
        val verticalPadding = (12 * resources.displayMetrics.density).toInt()
        setPadding(horizontalPadding, verticalPadding, horizontalPadding, verticalPadding)
        isVisible = false
    }

    fun render(errorMessage: String?, successMessage: String?) {
        when {
            !errorMessage.isNullOrBlank() -> {
                background = ContextCompat.getDrawable(context, R.drawable.bg_feedback_error)
                binding.ivBannerIcon.setImageResource(R.drawable.ic_status_alert)
                binding.tvBannerMessage.setTextColor(
                    ContextCompat.getColor(context, R.color.kancingo_error),
                )
                binding.tvBannerMessage.text = errorMessage
                isVisible = true
            }

            !successMessage.isNullOrBlank() -> {
                background = ContextCompat.getDrawable(context, R.drawable.bg_feedback_success)
                binding.ivBannerIcon.setImageResource(R.drawable.ic_status_check)
                binding.tvBannerMessage.setTextColor(
                    ContextCompat.getColor(context, R.color.kancingo_sage_green_text),
                )
                binding.tvBannerMessage.text = successMessage
                isVisible = true
            }

            else -> {
                binding.tvBannerMessage.text = ""
                isVisible = false
            }
        }
    }
}
