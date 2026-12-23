package com.kancingo.app.ui.auth

enum class AuthMode {
    LOGIN,
    REGISTER,
}

enum class AuthBusyAction {
    EMAIL_SUBMIT,
    GOOGLE_SIGN_IN,
    PASSWORD_RESET,
    BACKEND_SYNC,
}
