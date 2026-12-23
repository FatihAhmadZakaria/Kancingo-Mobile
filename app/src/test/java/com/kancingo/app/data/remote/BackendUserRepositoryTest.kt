package com.kancingo.app.data.remote

import com.kancingo.app.auth.AuthRepositoryImpl
import com.kancingo.app.auth.AuthUser
import com.kancingo.app.auth.FakeFirebaseAuthDataSource
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.ServerSocket
import java.util.concurrent.TimeUnit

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
        baseUrl: String = mockWebServer.url("/").toString(),
        okHttpClient: OkHttpClient = RetrofitClientFactory.createOkHttpClient(),
    ): Pair<BackendUserRepositoryImpl, FakeFirebaseAuthDataSource> {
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
            baseUrl = baseUrl,
            okHttpClient = okHttpClient,
        )
        return BackendUserRepositoryImpl(authRepository = authRepo, apiService = apiService) to dataSource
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
                        "created_at": "2026-12-23T01:00:00Z",
                        "updated_at": "2026-12-23T01:00:00Z",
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

        val (repo, _) = createRepository(signedIn = true, token = "mock-firebase-jwt-token")
        val result = repo.fetchCurrentUserProfile()

        val recordedRequest = mockWebServer.takeRequest()
        assertEquals("GET", recordedRequest.method)
        assertEquals("/api/v1/users/me", recordedRequest.path)
        assertEquals("Bearer mock-firebase-jwt-token", recordedRequest.getHeader("Authorization"))

        assertTrue(result is BackendResult.Success)
        val success = result as BackendResult.Success
        assertEquals("11111111-1111-1111-1111-111111111111", success.user.id)
        assertEquals("firebase_uid_123", success.user.firebaseUid)
        assertEquals(15, success.user.policyLimits.maxApprovedMinutes)
        assertEquals(30, success.user.policyLimits.evidenceRetentionDays)
    }

    @Test
    fun `fetchCurrentUserProfile refreshes token once on 401 and handles 401 403 500 503`() = runTest {
        // 401 followed by 401 after force-refresh retry -> Unauthorized
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(401)
                .setBody("""{"success":false,"error":{"code":"TOKEN_EXPIRED","message":"Token kedaluwarsa."}}"""),
        )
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
                .setResponseCode(500)
                .setBody("""{"success":false,"error":{"code":"INTERNAL_SERVER_ERROR","message":"Kesalahan internal."}}"""),
        )
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(503)
                .setBody("""{"success":false,"error":{"code":"FIREBASE_UNAVAILABLE","message":"Layanan Firebase gangguan."}}"""),
        )

        val (repo, dataSource) = createRepository(signedIn = true)

        val r401 = repo.fetchCurrentUserProfile()
        assertTrue(r401 is BackendResult.Unauthorized)
        assertEquals("INVALID_TOKEN", (r401 as BackendResult.Unauthorized).errorCode)
        assertEquals(true, dataSource.lastForceRefreshArg)

        val r403 = repo.fetchCurrentUserProfile()
        assertTrue(r403 is BackendResult.Forbidden)
        assertEquals("USER_DISABLED", (r403 as BackendResult.Forbidden).errorCode)

        val r500 = repo.fetchCurrentUserProfile()
        assertTrue(r500 is BackendResult.ServerError)
        assertEquals("INTERNAL_SERVER_ERROR", (r500 as BackendResult.ServerError).errorCode)

        val r503 = repo.fetchCurrentUserProfile()
        assertTrue(r503 is BackendResult.ServiceUnavailable)
        assertEquals("FIREBASE_UNAVAILABLE", (r503 as BackendResult.ServiceUnavailable).errorCode)
    }

    @Test
    fun `fetchCurrentUserProfile handles request timeout and offline backend`() = runTest {
        // 1. Timeout test using short read timeout
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBodyDelay(500, TimeUnit.MILLISECONDS)
                .setBody("""{"success":true,"data":null}"""),
        )
        val fastTimeoutClient = OkHttpClient.Builder()
            .connectTimeout(1, TimeUnit.SECONDS)
            .readTimeout(100, TimeUnit.MILLISECONDS)
            .build()
        val (timeoutRepo, _) = createRepository(okHttpClient = fastTimeoutClient)
        val timeoutResult = timeoutRepo.fetchCurrentUserProfile()
        assertTrue(timeoutResult is BackendResult.Timeout)

        // 2. Backend offline test targeting an unused localhost port
        val unusedPort = ServerSocket(0).use { it.localPort }
        val (offlineRepo, _) = createRepository(baseUrl = "http://127.0.0.1:$unusedPort/")
        val offlineResult = offlineRepo.fetchCurrentUserProfile()
        assertTrue(
            offlineResult is BackendResult.BackendOffline || offlineResult is BackendResult.NetworkError,
        )
    }

    @Test
    fun `fetchCurrentUserProfile returns Unauthenticated without HTTP request when signed out`() = runTest {
        val (repo, _) = createRepository(signedIn = false)

        val result = repo.fetchCurrentUserProfile()

        assertTrue(result is BackendResult.Unauthenticated)
        assertEquals(0, mockWebServer.requestCount)
    }
}
