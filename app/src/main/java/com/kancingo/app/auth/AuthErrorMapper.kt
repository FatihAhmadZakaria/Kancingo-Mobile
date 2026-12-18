package com.kancingo.app.auth

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException

/**
 * Maps Firebase Auth exceptions into safe user-facing errors without exposing
 * internal tokens, passwords, or raw credential details.
 */
object AuthErrorMapper {

    fun map(throwable: Throwable): AuthResult.Error = when (throwable) {
        is FirebaseAuthWeakPasswordException -> AuthResult.Error(
            code = "WEAK_PASSWORD",
            message = "Password terlalu lemah. Gunakan minimal 6 karakter.",
        )

        is FirebaseAuthUserCollisionException -> AuthResult.Error(
            code = "EMAIL_ALREADY_IN_USE",
            message = "Email sudah terdaftar. Silakan login menggunakan akun tersebut.",
        )

        is FirebaseAuthInvalidCredentialsException -> AuthResult.Error(
            code = "INVALID_CREDENTIALS",
            message = "Email atau password tidak valid.",
        )

        is FirebaseAuthInvalidUserException -> AuthResult.Error(
            code = "USER_NOT_FOUND_OR_DISABLED",
            message = "Akun tidak ditemukan atau telah dinonaktifkan.",
        )

        is FirebaseNetworkException -> AuthResult.Error(
            code = "NETWORK_ERROR",
            message = "Tidak dapat terhubung ke layanan Firebase. Periksa koneksi internet Anda.",
        )

        is FirebaseAuthException -> AuthResult.Error(
            code = throwable.errorCode.ifBlank { "FIREBASE_AUTH_ERROR" },
            message = "Autentikasi Firebase gagal. Silakan coba kembali.",
        )

        is IllegalStateException -> AuthResult.Error(
            code = "AUTH_STATE_ERROR",
            message = throwable.message ?: "Sesi pengguna tidak tersedia.",
        )

        else -> AuthResult.Error(
            code = "UNKNOWN_AUTH_ERROR",
            message = "Terjadi kesalahan saat memproses autentikasi.",
        )
    }
}
