package com.kancingo.app.data.remote

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header

interface KancingoApiService {

    @GET("api/v1/users/me")
    suspend fun getCurrentUser(
        @Header("Authorization") authorization: String,
    ): Response<ApiResponseDto<UserMeDto>>
}
