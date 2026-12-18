package com.kancingo.app.data.remote

import com.google.gson.Gson
import com.kancingo.app.auth.AuthRepository
import com.kancingo.app.auth.AuthResult
import java.io.IOException

interface BackendUserRepository {
    suspend fun fetchCurrentUserProfile(): BackendResult
}

/**
 * Retrieves a Firebase ID Token via getIdToken(false) and calls GET /api/v1/users/me
 * with Authorization: Bearer <ID_TOKEN>. Never persists or logs the token.
 */
class BackendUserRepositoryImpl(
    private val authRepository: AuthRepository,
    private val apiService: KancingoApiService,
    private val gson: Gson = Gson(),
) : BackendUserRepository {

    override suspend fun fetchCurrentUserProfile(): BackendResult {
        val tokenResult = authRepository.getIdToken(forceRefresh = false)
        val idToken = when (tokenResult) {
            is AuthResult.Success -> tokenResult.data
            is AuthResult.Error -> return BackendResult.Unauthenticated(tokenResult.message)
        }

        val response = try {
            apiService.getCurrentUser(authorization = "Bearer $idToken")
        } catch (_: IOException) {
            return BackendResult.NetworkError(
                message = "Tidak dapat terhubung ke server backend. Pastikan backend aktif dan BASE_URL benar.",
            )
        } catch (_: Throwable) {
            return BackendResult.NetworkError(
                message = "Terjadi kesalahan saat menghubungi backend.",
            )
        }

        return when (response.code()) {
            200 -> {
                val body = response.body()
                val user = body?.data
                if (body != null && body.success && user != null) {
                    BackendResult.Success(
                        user = user,
                        message = body.message ?: "Verifikasi backend berhasil.",
                    )
                } else {
                    BackendResult.HttpError(
                        statusCode = 200,
                        errorCode = "INVALID_RESPONSE",
                        message = "Format respons backend tidak sesuai.",
                    )
                }
            }

            401 -> {
                val parsed = parseErrorBody(response.errorBody()?.string())
                BackendResult.Unauthorized(
                    errorCode = parsed?.error?.code,
                    message = parsed?.error?.message ?: "Token autentikasi ditolak oleh backend (401).",
                )
            }

            403 -> {
                val parsed = parseErrorBody(response.errorBody()?.string())
                BackendResult.Forbidden(
                    errorCode = parsed?.error?.code,
                    message = parsed?.error?.message ?: "Akses ditolak oleh backend (403).",
                )
            }

            503 -> {
                val parsed = parseErrorBody(response.errorBody()?.string())
                BackendResult.ServiceUnavailable(
                    errorCode = parsed?.error?.code,
                    message = parsed?.error?.message ?: "Layanan autentikasi backend sedang tidak tersedia (503).",
                )
            }

            else -> {
                val parsed = parseErrorBody(response.errorBody()?.string())
                BackendResult.HttpError(
                    statusCode = response.code(),
                    errorCode = parsed?.error?.code,
                    message = parsed?.error?.message ?: "Permintaan backend gagal (HTTP ${response.code()}).",
                )
            }
        }
    }

    private fun parseErrorBody(raw: String?): ErrorResponseDto? {
        if (raw.isNullOrBlank()) return null
        return try {
            gson.fromJson(raw, ErrorResponseDto::class.java)
        } catch (_: Throwable) {
            null
        }
    }
}
