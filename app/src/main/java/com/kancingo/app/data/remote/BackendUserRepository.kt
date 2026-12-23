package com.kancingo.app.data.remote

import com.google.gson.Gson
import com.kancingo.app.auth.AuthRepository
import com.kancingo.app.auth.AuthResult
import retrofit2.Response
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

interface BackendUserRepository {
    suspend fun fetchCurrentUserProfile(): BackendResult
}

/**
 * Retrieves a Firebase ID Token from the active FirebaseAuth session and calls
 * GET /api/v1/users/me with Authorization: Bearer <ID_TOKEN>.
 * Never uses Firebase UID as a token and never persists or logs ID Tokens.
 */
class BackendUserRepositoryImpl(
    private val authRepository: AuthRepository,
    private val apiService: KancingoApiService,
    private val gson: Gson = Gson(),
) : BackendUserRepository {

    override suspend fun fetchCurrentUserProfile(): BackendResult {
        val initialResult = executeWithToken(forceRefresh = false)
        // If a cached Firebase ID Token just expired, refresh once automatically before surfacing 401.
        if (initialResult is BackendResult.Unauthorized) {
            val refreshedToken = authRepository.getIdToken(forceRefresh = true)
            if (refreshedToken is AuthResult.Success) {
                return callEndpointWithToken(refreshedToken.data)
            }
        }
        return initialResult
    }

    private suspend fun executeWithToken(forceRefresh: Boolean): BackendResult {
        val tokenResult = authRepository.getIdToken(forceRefresh = forceRefresh)
        val idToken = when (tokenResult) {
            is AuthResult.Success -> tokenResult.data
            is AuthResult.Error -> return BackendResult.Unauthenticated(tokenResult.message)
        }
        return callEndpointWithToken(idToken)
    }

    private suspend fun callEndpointWithToken(idToken: String): BackendResult {
        val response = try {
            apiService.getCurrentUser(authorization = "Bearer $idToken")
        } catch (_: SocketTimeoutException) {
            return BackendResult.Timeout(
                message = "Waktu tunggu koneksi ke server habis. Silakan coba lagi.",
            )
        } catch (_: ConnectException) {
            return BackendResult.BackendOffline(
                message = "Server backend Kancingo tidak aktif atau tidak dapat dijangkau. Pastikan backend lokal berjalan lalu coba lagi.",
            )
        } catch (_: UnknownHostException) {
            return BackendResult.NetworkError(
                message = "Koneksi jaringan terputus atau alamat server tidak ditemukan. Periksa koneksi Anda lalu coba lagi.",
            )
        } catch (_: NoRouteToHostException) {
            return BackendResult.NetworkError(
                message = "Tidak ada rute jaringan ke server backend. Pastikan perangkat terhubung ke jaringan atau USB yang benar.",
            )
        } catch (_: IOException) {
            return BackendResult.NetworkError(
                message = "Koneksi jaringan terputus saat menghubungi server backend. Silakan coba lagi.",
            )
        } catch (_: Throwable) {
            return BackendResult.NetworkError(
                message = "Terjadi kesalahan saat menghubungi server backend.",
            )
        }

        return mapHttpResponse(response)
    }

    private fun mapHttpResponse(response: Response<ApiResponseDto<UserMeDto>>): BackendResult =
        when (response.code()) {
            200 -> {
                val body = response.body()
                val user = body?.data
                if (body != null && body.success && user != null) {
                    BackendResult.Success(
                        user = user,
                        message = body.message ?: "Sinkronisasi akun berhasil.",
                    )
                } else {
                    BackendResult.HttpError(
                        statusCode = 200,
                        errorCode = "INVALID_RESPONSE",
                        message = "Format respons server tidak sesuai.",
                    )
                }
            }

            401 -> {
                val parsed = parseErrorBody(response.errorBody()?.string())
                BackendResult.Unauthorized(
                    errorCode = parsed?.error?.code,
                    message = parsed?.error?.message
                        ?: "Sesi autentikasi ditolak server (401). Silakan coba lagi atau masuk ulang.",
                )
            }

            403 -> {
                val parsed = parseErrorBody(response.errorBody()?.string())
                BackendResult.Forbidden(
                    errorCode = parsed?.error?.code,
                    message = parsed?.error?.message
                        ?: "Akses akun tidak diizinkan oleh server (403).",
                )
            }

            500 -> {
                val parsed = parseErrorBody(response.errorBody()?.string())
                BackendResult.ServerError(
                    errorCode = parsed?.error?.code,
                    message = parsed?.error?.message
                        ?: "Terjadi kesalahan internal pada server backend (500). Silakan coba lagi nanti.",
                )
            }

            503 -> {
                val parsed = parseErrorBody(response.errorBody()?.string())
                BackendResult.ServiceUnavailable(
                    errorCode = parsed?.error?.code,
                    message = parsed?.error?.message
                        ?: "Layanan server backend sedang tidak tersedia (503). Silakan coba lagi.",
                )
            }

            else -> {
                val parsed = parseErrorBody(response.errorBody()?.string())
                BackendResult.HttpError(
                    statusCode = response.code(),
                    errorCode = parsed?.error?.code,
                    message = parsed?.error?.message
                        ?: "Permintaan ke server gagal (HTTP ${response.code()}).",
                )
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
