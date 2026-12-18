package com.kancingo.app.data.remote

import com.google.gson.annotations.SerializedName

data class ApiResponseDto<T>(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("data") val data: T? = null,
    @SerializedName("message") val message: String? = null,
)

data class ErrorResponseDto(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("error") val error: ErrorDetailDto? = null,
)

data class ErrorDetailDto(
    @SerializedName("code") val code: String? = null,
    @SerializedName("message") val message: String? = null,
)

data class PolicyLimitsDto(
    @SerializedName("max_requested_minutes") val maxRequestedMinutes: Int,
    @SerializedName("max_approved_minutes") val maxApprovedMinutes: Int,
    @SerializedName("max_requests_per_hour") val maxRequestsPerHour: Int,
    @SerializedName("max_requests_per_day") val maxRequestsPerDay: Int,
    @SerializedName("evidence_retention_days") val evidenceRetentionDays: Int,
)

data class UserMeDto(
    @SerializedName("id") val id: String,
    @SerializedName("firebase_uid") val firebaseUid: String,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("updated_at") val updatedAt: String,
    @SerializedName("policy_limits") val policyLimits: PolicyLimitsDto,
)
