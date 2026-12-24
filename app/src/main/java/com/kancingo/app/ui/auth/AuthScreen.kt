package com.kancingo.app.ui.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kancingo.app.R
import com.kancingo.app.ui.components.AuthFeedbackBanner
import com.kancingo.app.ui.components.KancingoBrandHeader
import com.kancingo.app.ui.theme.KancingoColors
import com.kancingo.app.ui.theme.KancingoTheme

@Composable
fun AuthScreen(
    state: AuthUiState,
    onToggleMode: () -> Unit,
    onClearFullNameError: () -> Unit,
    onClearEmailError: () -> Unit,
    onClearPasswordError: () -> Unit,
    onClearConfirmPasswordError: () -> Unit,
    onSubmitForm: (fullName: String, email: String, password: String, confirmPassword: String) -> Unit,
    onGoogleSignInClick: () -> Unit,
    onSendPasswordReset: (
        email: String,
        onComplete: (success: Boolean, errorMessage: String?) -> Unit,
    ) -> Unit,
    onRetryBackendSync: () -> Unit,
    onLogoutClick: () -> Unit,
) {
    val showBackendSyncState = state.isSyncingBackend || state.hasBackendSyncFailure

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KancingoColors.WarmWhite),
    ) {
        when {
            state.isCheckingSession -> {
                CircularProgressIndicator(
                    color = KancingoColors.EarthBrown,
                    strokeWidth = 2.8.dp,
                    modifier = Modifier
                        .size(32.dp)
                        .align(Alignment.Center),
                )
            }

            showBackendSyncState -> {
                BackendSyncContent(
                    isSyncing = state.isSyncingBackend,
                    errorMessage = state.backendSyncError,
                    onRetryClick = onRetryBackendSync,
                    onLogoutClick = onLogoutClick,
                )
            }

            else -> {
                UnifiedAuthFormContent(
                    state = state,
                    onToggleMode = onToggleMode,
                    onClearFullNameError = onClearFullNameError,
                    onClearEmailError = onClearEmailError,
                    onClearPasswordError = onClearPasswordError,
                    onClearConfirmPasswordError = onClearConfirmPasswordError,
                    onSubmitForm = onSubmitForm,
                    onGoogleSignInClick = onGoogleSignInClick,
                    onSendPasswordReset = onSendPasswordReset,
                )
            }
        }
    }
}

@Composable
private fun UnifiedAuthFormContent(
    state: AuthUiState,
    onToggleMode: () -> Unit,
    onClearFullNameError: () -> Unit,
    onClearEmailError: () -> Unit,
    onClearPasswordError: () -> Unit,
    onClearConfirmPasswordError: () -> Unit,
    onSubmitForm: (fullName: String, email: String, password: String, confirmPassword: String) -> Unit,
    onGoogleSignInClick: () -> Unit,
    onSendPasswordReset: (
        email: String,
        onComplete: (success: Boolean, errorMessage: String?) -> Unit,
    ) -> Unit,
) {
    var fullName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var confirmPasswordVisible by rememberSaveable { mutableStateOf(false) }
    var showPasswordResetDialog by remember { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isRegister = state.mode == AuthMode.REGISTER
    val isBusy = state.isLoading
    val isEmailSubmitting = state.busyAction == AuthBusyAction.EMAIL_SUBMIT
    val isGoogleSubmitting = state.busyAction == AuthBusyAction.GOOGLE_SIGN_IN

    LaunchedEffect(state.mode) {
        confirmPassword = ""
    }

    fun submit() {
        if (isBusy) return
        keyboardController?.hide()
        focusManager.clearFocus()
        onSubmitForm(fullName, email, password, confirmPassword)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
    ) {
        // 1. Small capybara logo and Kancingo wordmark
        KancingoBrandHeader()

        Spacer(modifier = Modifier.height(34.dp))

        // 2 & 3. Heading + short supporting description
        AnimatedContent(
            targetState = state.mode,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "AuthHeadingTransition",
        ) { mode ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(
                        id = if (mode == AuthMode.REGISTER) {
                            R.string.auth_register_heading
                        } else {
                            R.string.auth_login_heading
                        },
                    ),
                    color = KancingoColors.AuthTextPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.3).sp,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(
                        id = if (mode == AuthMode.REGISTER) {
                            R.string.auth_register_subtitle
                        } else {
                            R.string.auth_login_subtitle
                        },
                    ),
                    color = KancingoColors.AuthTextSecondary,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                )
            }
        }

        AuthFeedbackBanner(
            errorMessage = state.errorMessage,
            successMessage = state.successMessage,
            modifier = Modifier.padding(top = 18.dp),
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Full Name (Register mode only)
        AnimatedVisibility(
            visible = isRegister,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                KancingoAuthTextField(
                    value = fullName,
                    onValueChange = {
                        fullName = it
                        onClearFullNameError()
                    },
                    label = stringResource(id = R.string.hint_full_name),
                    errorText = state.fullNameError,
                    enabled = !isBusy,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) },
                    ),
                )
                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        // Email input
        KancingoAuthTextField(
            value = email,
            onValueChange = {
                email = it
                onClearEmailError()
            },
            label = stringResource(id = R.string.hint_email),
            errorText = state.emailError,
            enabled = !isBusy,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) },
            ),
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Password input with show/hide toggle
        KancingoAuthTextField(
            value = password,
            onValueChange = {
                password = it
                onClearPasswordError()
            },
            label = stringResource(id = R.string.hint_password),
            errorText = state.passwordError,
            enabled = !isBusy,
            visualTransformation = if (passwordVisible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) {
                            Icons.Outlined.VisibilityOff
                        } else {
                            Icons.Outlined.Visibility
                        },
                        contentDescription = null,
                        tint = KancingoColors.AuthTextSecondary,
                    )
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = if (isRegister) ImeAction.Next else ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) },
                onDone = { submit() },
            ),
        )

        // Confirm Password input (Register mode only)
        AnimatedVisibility(
            visible = isRegister,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(14.dp))
                KancingoAuthTextField(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        onClearConfirmPasswordError()
                    },
                    label = stringResource(id = R.string.hint_confirm_password),
                    errorText = state.confirmPasswordError,
                    enabled = !isBusy,
                    visualTransformation = if (confirmPasswordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                            Icon(
                                imageVector = if (confirmPasswordVisible) {
                                    Icons.Outlined.VisibilityOff
                                } else {
                                    Icons.Outlined.Visibility
                                },
                                contentDescription = null,
                                tint = KancingoColors.AuthTextSecondary,
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { submit() },
                    ),
                )
            }
        }

        // Forgot Password text button (Login mode only)
        AnimatedVisibility(
            visible = !isRegister,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = { showPasswordResetDialog = true },
                    enabled = !isBusy,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.auth_action_forgot_password),
                        color = KancingoColors.EarthBrown,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Full-width primary Login / Register button
        Button(
            onClick = { submit() },
            enabled = !isBusy,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = KancingoColors.EarthBrown,
                contentColor = KancingoColors.WarmWhite,
                disabledContainerColor = KancingoColors.EarthBrownDisabled,
                disabledContentColor = KancingoColors.WarmWhite,
            ),
            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
        ) {
            if (isEmailSubmitting) {
                CircularProgressIndicator(
                    color = KancingoColors.WarmWhite,
                    strokeWidth = 2.2.dp,
                    modifier = Modifier.size(20.dp),
                )
            } else {
                Text(
                    text = stringResource(
                        id = if (isRegister) R.string.auth_action_register else R.string.auth_action_login,
                    ),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        // Horizontal OR divider
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                thickness = 1.dp,
                color = KancingoColors.BorderWarm,
            )
            Text(
                text = stringResource(id = R.string.auth_divider_or),
                color = KancingoColors.AuthTextHint,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                thickness = 1.dp,
                color = KancingoColors.BorderWarm,
            )
        }

        // Outlined Continue with Google button
        OutlinedButton(
            onClick = {
                keyboardController?.hide()
                focusManager.clearFocus()
                onGoogleSignInClick()
            },
            enabled = !isBusy,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = KancingoColors.SurfaceWhite,
                contentColor = KancingoColors.AuthTextPrimary,
            ),
            border = BorderStroke(1.dp, KancingoColors.BorderWarm),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
        ) {
            if (isGoogleSubmitting) {
                CircularProgressIndicator(
                    color = KancingoColors.EarthBrown,
                    strokeWidth = 2.2.dp,
                    modifier = Modifier.size(20.dp),
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.ic_google_logo),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(id = R.string.auth_action_continue_google),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f, fill = true))
        Spacer(modifier = Modifier.height(24.dp))

        // Bottom mode toggle prompt
        Row(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .clip(RoundedCornerShape(10.dp))
                .clickable(
                    enabled = !isBusy,
                    role = Role.Button,
                    onClick = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                        onToggleMode()
                    },
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(
                    id = if (isRegister) {
                        R.string.auth_switch_to_login_prompt
                    } else {
                        R.string.auth_switch_to_register_prompt
                    },
                ),
                color = KancingoColors.AuthTextSecondary,
                fontSize = 14.sp,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(
                    id = if (isRegister) {
                        R.string.auth_switch_to_login_action
                    } else {
                        R.string.auth_switch_to_register_action
                    },
                ),
                color = KancingoColors.EarthBrown,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }

    if (showPasswordResetDialog) {
        PasswordResetDialog(
            initialEmail = email,
            onDismiss = { showPasswordResetDialog = false },
            onSendReset = onSendPasswordReset,
        )
    }
}

@Composable
private fun KancingoAuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    errorText: String?,
    enabled: Boolean,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = true,
        isError = !errorText.isNullOrBlank(),
        label = { Text(text = label) },
        supportingText = if (!errorText.isNullOrBlank()) {
            { Text(text = errorText, color = KancingoColors.ErrorTerracotta) }
        } else {
            null
        },
        visualTransformation = visualTransformation,
        trailingIcon = trailingIcon,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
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
            disabledContainerColor = KancingoColors.SurfaceWhite,
            focusedTextColor = KancingoColors.AuthTextPrimary,
            unfocusedTextColor = KancingoColors.AuthTextPrimary,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun BackendSyncContent(
    isSyncing: Boolean,
    errorMessage: String?,
    onRetryClick: () -> Unit,
    onLogoutClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = KancingoColors.SurfaceWhite,
            border = BorderStroke(1.dp, KancingoColors.BorderWarm),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                KancingoBrandHeader()

                Spacer(modifier = Modifier.height(24.dp))

                if (isSyncing) {
                    CircularProgressIndicator(
                        color = KancingoColors.EarthBrown,
                        strokeWidth = 2.6.dp,
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                }

                Text(
                    text = stringResource(
                        id = if (isSyncing) {
                            R.string.backend_sync_loading_title
                        } else {
                            R.string.backend_sync_error_title
                        },
                    ),
                    color = KancingoColors.AuthTextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (isSyncing) {
                        stringResource(id = R.string.backend_sync_loading_message)
                    } else {
                        errorMessage ?: stringResource(id = R.string.backend_sync_error_fallback)
                    },
                    color = KancingoColors.AuthTextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center,
                )

                if (!isSyncing) {
                    Spacer(modifier = Modifier.height(22.dp))
                    Button(
                        onClick = onRetryClick,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KancingoColors.EarthBrown,
                            contentColor = KancingoColors.WarmWhite,
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.backend_sync_action_retry),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = onLogoutClick,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, KancingoColors.EarthBrown),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = KancingoColors.SurfaceWhite,
                            contentColor = KancingoColors.EarthBrown,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.action_logout),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Login Mode", showSystemUi = true)
@Composable
private fun AuthScreenLoginPreview() {
    KancingoTheme {
        AuthScreen(
            state = AuthUiState(
                mode = AuthMode.LOGIN,
                isCheckingSession = false,
            ),
            onToggleMode = {},
            onClearFullNameError = {},
            onClearEmailError = {},
            onClearPasswordError = {},
            onClearConfirmPasswordError = {},
            onSubmitForm = { _, _, _, _ -> },
            onGoogleSignInClick = {},
            onSendPasswordReset = { _, _ -> },
            onRetryBackendSync = {},
            onLogoutClick = {},
        )
    }
}

@Preview(name = "Register Mode", showSystemUi = true)
@Composable
private fun AuthScreenRegisterPreview() {
    KancingoTheme {
        AuthScreen(
            state = AuthUiState(
                mode = AuthMode.REGISTER,
                isCheckingSession = false,
            ),
            onToggleMode = {},
            onClearFullNameError = {},
            onClearEmailError = {},
            onClearPasswordError = {},
            onClearConfirmPasswordError = {},
            onSubmitForm = { _, _, _, _ -> },
            onGoogleSignInClick = {},
            onSendPasswordReset = { _, _ -> },
            onRetryBackendSync = {},
            onLogoutClick = {},
        )
    }
}
