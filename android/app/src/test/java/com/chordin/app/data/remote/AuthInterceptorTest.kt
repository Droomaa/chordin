package com.chordin.app.data.remote

import com.chordin.app.data.FakeTokenStore
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class AuthInterceptorTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun apiWith(store: FakeTokenStore): ChordInApi {
        val client = OkHttpClient.Builder().addInterceptor(AuthInterceptor(store)).build()
        return ChordInApi.create(server.url("/api/v1/").toString(), client, ChordInApi.json)
    }

    private fun enqueueUser() {
        server.enqueue(
            MockResponse().setHeader("Content-Type", "application/json")
                .setBody("""{"data":{"id":1,"name":"A","email":"a@b.io","is_premium":false}}"""),
        )
    }

    @Test
    fun `adds bearer header when token exists`() = runTest {
        enqueueUser()

        apiWith(FakeTokenStore("tok-1")).me()

        val request = server.takeRequest()
        assertEquals("Bearer tok-1", request.getHeader("Authorization"))
        assertEquals("application/json", request.getHeader("Accept"))
        assertEquals("/api/v1/me", request.path)
    }

    @Test
    fun `keeps an explicit authorization header`() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))

        apiWith(FakeTokenStore("stored-token")).revokeToken("Bearer fresh-token")

        val request = server.takeRequest()
        assertEquals("Bearer fresh-token", request.getHeader("Authorization"))
        assertEquals("/api/v1/auth/logout", request.path)
    }

    @Test
    fun `omits authorization header without token`() = runTest {
        enqueueUser()

        apiWith(FakeTokenStore(null)).me()

        val request = server.takeRequest()
        assertNull(request.getHeader("Authorization"))
        assertEquals("application/json", request.getHeader("Accept"))
    }
}
