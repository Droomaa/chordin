package com.chordin.app.data.repo

import com.chordin.app.data.FakeTokenStore
import com.chordin.app.data.SessionManager
import com.chordin.app.data.remote.ApiResult
import com.chordin.app.data.remote.AppError
import com.chordin.app.data.remote.ChordInApi
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SongRepositoryTest {

    private val server = MockWebServer()
    private lateinit var repo: SongRepository

    private fun detail(name: String, overridden: Boolean) = """
        {"data":{"id":34,"title":"Auld Lang Syne","artist":"Robert Burns","is_premium":true,"capo":0,"variant":"original","chords":[],
        "lyrics":[{"line_no":1,"section":"Verse","text":"And never brought to mind?","chords":[
          {"char_offset":4,"chord":{"slug":null,"name":"$name","is_trackable":false,"chord_data":null},"original":{"slug":"f","name":"F"},"is_overridden":$overridden}]}]}}
    """.trimIndent()

    private val resolved = """{"data":{"chord":{"slug":null,"name":"Fmaj7","is_trackable":false,"chord_data":null},"original":{"slug":"f","name":"F"},"is_overridden":true}}"""

    @Before
    fun setUp() {
        server.start()
        val api = ChordInApi.create(server.url("/api/v1/").toString(), OkHttpClient(), ChordInApi.json)
        repo = SongRepository(api, SessionManager(FakeTokenStore("tok")))
    }

    @After
    fun tearDown() = server.shutdown()

    private fun firstChordName(result: ApiResult<com.chordin.app.domain.SongSheet>): String =
        (result as ApiResult.Success).value.lines!!.single().chords.single().chord.name

    @Test
    fun `saveOverride sends PUT to original slug with replacement then reloads sheet`() = runTest {
        server.enqueue(MockResponse().setBody(resolved))
        server.enqueue(MockResponse().setBody(detail("Fmaj7", overridden = true)))

        val result = repo.saveOverride(34, "f", "Fmaj7")

        val put = server.takeRequest()
        assertEquals("PUT", put.method)
        assertEquals("/api/v1/songs/34/chord-overrides/f", put.path)
        assertEquals("""{"replacement":"Fmaj7"}""", put.body.readUtf8())
        val reload = server.takeRequest()
        assertEquals("GET", reload.method)
        assertEquals("/api/v1/songs/34", reload.path)
        assertEquals("Fmaj7", firstChordName(result))
    }

    @Test
    fun `resetOverride sends DELETE to original slug then reloads sheet`() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))
        server.enqueue(MockResponse().setBody(detail("F", overridden = false)))

        val result = repo.resetOverride(34, "f")

        val delete = server.takeRequest()
        assertEquals("DELETE", delete.method)
        assertEquals("/api/v1/songs/34/chord-overrides/f", delete.path)
        assertEquals("F", firstChordName(result))
    }

    @Test
    fun `resetAllOverrides sends DELETE then reloads sheet`() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))
        server.enqueue(MockResponse().setBody(detail("F", overridden = false)))

        val result = repo.resetAllOverrides(34)

        val delete = server.takeRequest()
        assertEquals("DELETE", delete.method)
        assertEquals("/api/v1/songs/34/chord-overrides", delete.path)
        assertEquals("/api/v1/songs/34", server.takeRequest().path)
        assertEquals("F", firstChordName(result))
    }

    @Test
    fun `403 maps to PremiumRequired and does not reload`() = runTest {
        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"message":"x","code":"PREMIUM_REQUIRED"}"""))

        val result = repo.saveOverride(34, "f", "Fmaj7")

        assertEquals(ApiResult.Failure(AppError.PremiumRequired), result)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `validation error keeps server message for the field`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(422)
                .setBody("""{"message":"x","code":"VALIDATION_ERROR","errors":{"replacement":["Format nama chord tidak valid."]}}"""),
        )

        val result = repo.saveOverride(34, "f", "H7")

        assertTrue(result is ApiResult.Failure)
        val error = (result as ApiResult.Failure).error as AppError.Validation
        assertEquals(listOf("Format nama chord tidak valid."), error.fields["replacement"])
    }
}
