package com.kancingo.app.ui.components

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.LayoutInflater
import android.widget.LinearLayout
import com.kancingo.app.databinding.ViewBrandHeaderBinding

/**
 * Reusable minimalist Kancingo brand header combining the small capybara mascot
 * logo with the Kancingo wordmark.
 */
class KancingoBrandHeaderView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        ViewBrandHeaderBinding.inflate(LayoutInflater.from(context), this)
    }
}
