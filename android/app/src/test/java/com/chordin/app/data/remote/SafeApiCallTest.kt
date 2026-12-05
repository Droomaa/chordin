package com.chordin.app.data.remote

import com.chordin.app.data.FakeTokenStore
import com.chordin.app.data.SessionManager
import com.chordin.app.data.remote.dto.LoginRequestDto
import com.chordin.app.data.remote.dto.RegisterRequestDto
import com.chordin.app.data.remote.dto.UserDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

class SafeApiCallTest {

    private lateinit var server: MockWebServer
    private lateinit var api: ChordInApi
    private val store = FakeTokenStore("token-123")
    private val session = SessionManager(store)

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = apiFor(server.url("/api/v1/").toString())
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun apiFor(baseUrl: String): ChordInApi =
        ChordInApi.create(baseUrl, OkHttpClient(), ChordInApi.json)

    private fun enqueueError(status: Int, body: String) {
        server.enqueue(
            MockResponse().setResponseCode(status)
                .setHeader("Content-Type", "application/json")
                .setBody(body),
        )
    }

    @Test
    fun `success returns parsed value`() = runTest {
        server.enqueue(
            MockResponse().setHeader("Content-Type", "application/json").setBody(
                """{"data":{"id":7,"name":"Sandi","email":"s@x.io","is_premium":true,"extra":1}}""",
            ),
        )

        val result = safeApiCall(session) { api.me().data }

        assertEquals(ApiResult.Success(UserDto(7, "Sandi", "s@x.io", true)), result)
    }

    @Test
    fun `401 maps to Unauthenticated and clears token`() = runTest {
        enqueueError(401, """{"message":"Unauthenticated.","code":"UNAUTHENTICATED"}""")

        val result = safeApiCall(session) { api.me() }

        assertEquals(ApiResult.Failure(AppError.Unauthenticated), result)
        assertNull(store.token)
    }

    @Test
    fun `401 INVALID_CREDENTIALS maps to InvalidCredentials without clearing token`() = runTest {
        enqueueError(401, """{"message":"The provided credentials are incorrect.","code":"INVALID_CREDENTIALS"}""")

        val result = safeApiCall(session) { api.login(LoginRequestDto("a@b.io", "wrongpass")) }

        assertEquals(ApiResult.Failure(AppError.InvalidCredentials), result)
        assertEquals("token-123", store.token)
        assertEquals(0, store.clearCount)
    }

    @Test
    fun `403 PREMIUM_REQUIRED maps to PremiumRequired`() = runTest {
        enqueueError(403, """{"message":"A premium subscription is required.","code":"PREMIUM_REQUIRED"}""")

        val result = safeApiCall(session) { api.song(31) }

        assertEquals(ApiResult.Failure(AppError.PremiumRequired), result)
        assertEquals("token-123", store.token)
    }

    @Test
    fun `404 maps to NotFound`() = runTest {
        enqueueError(404, """{"message":"Resource not found.","code":"NOT_FOUND"}""")

        val result = safeApiCall(session) { api.chord("x9") }

        assertEquals(ApiResult.Failure(AppError.NotFound), result)
    }

    @Test
    fun `422 maps to Validation with field messages`() = runTest {
        enqueueError(
            422,
            """{"message":"The email has already been taken.","code":"VALIDATION_ERROR",
               "errors":{"email":["The email has already been taken."],
                         "password":["The password field must be at least 8 characters.","The password field confirmation does not match."]}}""",
        )

        val result = safeApiCall(session) {
            api.register(RegisterRequestDto("A", "a@b.io", "short", "other"))
        }

        assertEquals(
            ApiResult.Failure(
                AppError.Validation(
                    mapOf(
                        "email" to listOf("The email has already been taken."),
                        "password" to listOf(
                            "The password field must be at least 8 characters.",
                            "The password field confirmation does not match.",
                        ),
                    ),
                ),
            ),
            result,
        )
    }

    @Test
    fun `429 maps to TooManyRequests`() = runTest {
        enqueueError(429, """{"message":"Too many attempts. Please try again shortly.","code":"TOO_MANY_REQUESTS"}""")

        val result = safeApiCall(session) { api.login(LoginRequestDto("a@b.io", "password1")) }

        assertEquals(ApiResult.Failure(AppError.TooManyRequests), result)
    }

    @Test
    fun `500 maps to Server`() = runTest {
        server.enqueue(MockResponse().setResponseCode(500).setBody("<html>Server Error</html>"))

        val result = safeApiCall(session) { api.me() }

        assertEquals(ApiResult.Failure(AppError.Server), result)
        assertEquals("token-123", store.token)
    }

    @Test
    fun `malformed success body maps to Server`() = runTest {
        server.enqueue(MockResponse().setHeader("Content-Type", "application/json").setBody("""{"data":{"id":"x"}}"""))

        val result = safeApiCall(session) { api.me() }

        assertEquals(ApiResult.Failure(AppError.Server), result)
    }

    @Test
    fun `connection failure maps to Network`() = runTest {
        val deadUrl = server.url("/api/v1/").toString()
        server.shutdown()

        val result = safeApiCall(session) { apiFor(deadUrl).me() }

        assertEquals(ApiResult.Failure(AppError.Network), result)
        assertEquals("token-123", store.token)
    }

    @Test
    fun `cancellation is rethrown instead of mapped`() = runTest {
        try {
            safeApiCall(session) { throw CancellationException("cancelled") }
            fail("CancellationException harus diteruskan")
        } catch (_: CancellationException) {
            // diharapkan
        }
    }

    @Test
    fun `logout with 204 succeeds`() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))

        val result = safeApiCall(session) { api.logout() }

        assertEquals(ApiResult.Success(Unit), result)
    }
}
