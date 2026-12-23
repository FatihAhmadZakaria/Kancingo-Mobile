package com.kancingo.app.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kancingo.app.R
import com.kancingo.app.ui.theme.KancingoColors

/**
 * Minimalist Jetpack Compose dialog for sending a Firebase password reset email.
 */
@Composable
fun PasswordResetDialog(
    initialEmail: String,
    onDismiss: () -> Unit,
    onSendReset: (
        email: String,
        onComplete: (success: Boolean, errorMessage: String?) -> Unit,
    ) -> Unit,
) {
    var email by remember { mutableStateOf(initialEmail.trim()) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    fun submit() {
        if (isSubmitting) return
        emailError = null
        isSubmitting = true
        onSendReset(email) { success, errorMessage ->
            if (success) {
                isSubmitting = false
                onDismiss()
            } else {
                isSubmitting = false
                emailError = errorMessage
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !isSubmitting,
            dismissOnClickOutside = !isSubmitting,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(18.dp),
            color = KancingoColors.SurfaceWhite,
            border = BorderStroke(1.dp, KancingoColors.BorderWarm),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.reset_password_title),
                    color = KancingoColors.AuthTextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(id = R.string.reset_password_description),
                    color = KancingoColors.AuthTextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )

                Spacer(modifier = Modifier.height(18.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        if (emailError != null) emailError = null
                    },
                    enabled = !isSubmitting,
                    singleLine = true,
                    isError = emailError != null,
                    label = { Text(text = stringResource(id = R.string.hint_email)) },
                    supportingText = emailError?.let { error ->
                        { Text(text = error, color = KancingoColors.ErrorTerracotta) }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = KancingoColors.EarthBrown,
                        unfocusedBorderColor = KancingoColors.BorderWarm,
                        focusedLabelColor = KancingoColors.EarthBrown,
                        unfocusedLabelColor = KancingoColors.AuthTextSecondary,
                        cursorColor = KancingoColors.EarthBrown,
                        errorBorderColor = KancingoColors.ErrorTerracotta,
                        errorLabelColor = KancingoColors.ErrorTerracotta,
                        focusedContainerColor = KancingoColors.SurfaceWhite,
                        unfocusedContainerColor = KancingoColors.SurfaceWhite,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isSubmitting,
                    ) {
                        Text(
                            text = stringResource(id = R.string.reset_password_cancel),
                            color = KancingoColors.AuthTextSecondary,
                            fontWeight = FontWeight.Medium,
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = { submit() },
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KancingoColors.EarthBrown,
                            contentColor = KancingoColors.WarmWhite,
                            disabledContainerColor = KancingoColors.EarthBrownDisabled,
                            disabledContentColor = KancingoColors.WarmWhite,
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                        modifier = Modifier.height(46.dp),
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                color = KancingoColors.WarmWhite,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Text(
                                text = stringResource(id = R.string.reset_password_send),
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
    }
}
