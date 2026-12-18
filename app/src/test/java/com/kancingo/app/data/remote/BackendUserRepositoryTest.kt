package com.kancingo.app.data.remote

import com.kancingo.app.auth.AuthRepositoryImpl
import com.kancingo.app.auth.AuthUser
import com.kancingo.app.auth.FakeFirebaseAuthDataSource
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BackendUserRepositoryTest {

    private lateinit var mockWebServer: MockWebServer

    @Before
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()
    }

    @After
    fun tearDown() {
        mockWebServer.shutdown()
    }

    private fun createRepository(
        signedIn: Boolean = true,
        token: String = "mock-firebase-jwt-token",
    ): BackendUserRepositoryImpl {
        val initialUser = if (signedIn) {
            AuthUser(uid = "firebase_uid_123", email = "user@kancingo.test", isEmailVerified = true)
        } else {
            null
        }
        val dataSource = FakeFirebaseAuthDataSource(initialUser = initialUser).apply {
            nextToken = token
        }
        val authRepo = AuthRepositoryImpl(dataSource)
        val apiService = RetrofitClientFactory.createApiService(
            baseUrl = mockWebServer.url("/").toString(),
        )
        return BackendUserRepositoryImpl(authRepository = authRepo, apiService = apiService)
    }

    @Test
    fun `fetchCurrentUserProfile sends Bearer token and parses HTTP 200 response`() = runTest {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "success": true,
                      "data": {
                        "id": "11111111-1111-1111-1111-111111111111",
                        "firebase_uid": "firebase_uid_123",
                        "created_at": "2026-12-17T01:00:00Z",
                        "updated_at": "2026-12-17T01:00:00Z",
                        "policy_limits": {
                          "max_requested_minutes": 30,
                          "max_approved_minutes": 15,
                          "max_requests_per_hour": 5,
                          "max_requests_per_day": 10,
                          "evidence_retention_days": 30
                        }
                      },
                      "message": "Data pengguna berhasil diambil."
                    }
                    """.trimIndent(),
                ),
        )

        val repo = createRepository(signedIn = true, token = "mock-firebase-jwt-token")
        val result = repo.fetchCurrentUserProfile()

        val recordedRequest = mockWebServer.takeRequest()
        assertEquals("GET", recordedRequest.method)
        assertEquals("/api/v1/users/me", recordedRequest.path)
        assertEquals("Bearer mock-firebase-jwt-token", recordedRequest.getHeader("Authorization"))

        assertTrue(result is BackendResult.Success)
        val success = result as BackendResult.Success
        assertEquals("firebase_uid_123", success.user.firebaseUid)
        assertEquals(15, success.user.policyLimits.maxApprovedMinutes)
    }

    @Test
    fun `fetchCurrentUserProfile handles HTTP 401 403 and 503 cleanly`() = runTest {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(401)
                .setBody("""{"success":false,"error":{"code":"INVALID_TOKEN","message":"Token autentikasi tidak valid."}}"""),
        )
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(403)
                .setBody("""{"success":false,"error":{"code":"USER_DISABLED","message":"Akun pengguna telah dinonaktifkan."}}"""),
        )
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(503)
                .setBody("""{"success":false,"error":{"code":"FIREBASE_UNAVAILABLE","message":"Layanan Firebase gangguan."}}"""),
        )

        val repo = createRepository(signedIn = true)

        val r401 = repo.fetchCurrentUserProfile()
        assertTrue(r401 is BackendResult.Unauthorized)
        assertEquals("INVALID_TOKEN", (r401 as BackendResult.Unauthorized).errorCode)

        val r403 = repo.fetchCurrentUserProfile()
        assertTrue(r403 is BackendResult.Forbidden)
        assertEquals("USER_DISABLED", (r403 as BackendResult.Forbidden).errorCode)

        val r503 = repo.fetchCurrentUserProfile()
        assertTrue(r503 is BackendResult.ServiceUnavailable)
        assertEquals("FIREBASE_UNAVAILABLE", (r503 as BackendResult.ServiceUnavailable).errorCode)
    }

    @Test
    fun `fetchCurrentUserProfile returns Unauthenticated without HTTP request when signed out`() = runTest {
        val repo = createRepository(signedIn = false)

        val result = repo.fetchCurrentUserProfile()

        assertTrue(result is BackendResult.Unauthenticated)
        assertEquals(0, mockWebServer.requestCount)
    }
}
