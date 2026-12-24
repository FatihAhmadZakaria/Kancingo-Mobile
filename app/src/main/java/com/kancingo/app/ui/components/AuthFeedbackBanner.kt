package com.kancingo.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kancingo.app.R
import com.kancingo.app.ui.theme.KancingoColors

/**
 * Reusable calm banner displaying authentication errors or Sage Green positive confirmations.
 */
@Composable
fun AuthFeedbackBanner(
    errorMessage: String?,
    successMessage: String?,
    modifier: Modifier = Modifier,
) {
    val isError = !errorMessage.isNullOrBlank()
    val message = if (isError) errorMessage else successMessage

    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier,
    ) {
        val bgColor = if (isError) KancingoColors.ErrorSurface else KancingoColors.SageGreenSurface
        val borderColor = if (isError) KancingoColors.ErrorBorder else KancingoColors.SageGreen
        val textColor = if (isError) KancingoColors.ErrorTerracotta else KancingoColors.SageGreenText
        val iconRes = if (isError) R.drawable.ic_status_alert else R.drawable.ic_status_check

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = bgColor,
            border = BorderStroke(1.dp, borderColor),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Image(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(18.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = message.orEmpty(),
                    color = textColor,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                )
            }
        }
    }
}
