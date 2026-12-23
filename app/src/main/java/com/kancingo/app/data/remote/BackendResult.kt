package com.kancingo.app.data.remote

sealed interface BackendResult {
    data class Success(
        val user: UserMeDto,
        val message: String,
    ) : BackendResult

    data class Unauthenticated(
        val message: String,
    ) : BackendResult

    data class Unauthorized(
        val errorCode: String?,
        val message: String,
    ) : BackendResult

    data class Forbidden(
        val errorCode: String?,
        val message: String,
    ) : BackendResult

    data class ServerError(
        val errorCode: String?,
        val message: String,
    ) : BackendResult

    data class ServiceUnavailable(
        val errorCode: String?,
        val message: String,
    ) : BackendResult

    data class Timeout(
        val message: String,
    ) : BackendResult

    data class BackendOffline(
        val message: String,
    ) : BackendResult

    data class NetworkError(
        val message: String,
    ) : BackendResult

    data class HttpError(
        val statusCode: Int,
        val errorCode: String?,
        val message: String,
    ) : BackendResult
}
