package com.chordin.app.ui.common

import com.chordin.app.data.remote.AppError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ErrorMessagesTest {

    private val baseUrl = "http://10.0.2.2:8000/api/v1/"

    @Test
    fun `network error in debug includes base url`() {
        val text = ErrorMessages.forError(AppError.Network, debug = true, baseUrl = baseUrl)
        assertTrue(text.startsWith(ErrorMessages.NETWORK))
        assertTrue(text.endsWith(baseUrl))
    }

    @Test
    fun `network error in release hides base url`() {
        val text = ErrorMessages.forError(AppError.Network, debug = false, baseUrl = baseUrl)
        assertEquals(ErrorMessages.NETWORK, text)
        assertFalse(text.contains("10.0.2.2"))
    }

    @Test
    fun `too many requests uses fixed copy`() {
        assertEquals(
            "Terlalu banyak percobaan, coba lagi sebentar.",
            ErrorMessages.forError(AppError.TooManyRequests, debug = true, baseUrl = baseUrl),
        )
    }

    @Test
    fun `server error uses generic message`() {
        assertEquals(
            "Server sedang bermasalah. Coba lagi sebentar.",
            ErrorMessages.forError(AppError.Server, debug = true, baseUrl = baseUrl),
        )
    }

    @Test
    fun `only network error ever shows base url`() {
        val others = listOf(
            AppError.Unauthenticated, AppError.InvalidCredentials, AppError.PremiumRequired, AppError.NotFound,
            AppError.TooManyRequests, AppError.Server, AppError.Storage, AppError.Validation(emptyMap()),
        )
        others.forEach { error ->
            val text = ErrorMessages.forError(error, debug = true, baseUrl = baseUrl)
            assertTrue("$error should have copy", text.isNotBlank())
            assertFalse("$error leaked base url", text.contains(baseUrl))
        }
    }

    @Test
    fun `premium and session errors have their own copy`() {
        val premium = ErrorMessages.forError(AppError.PremiumRequired, debug = false, baseUrl = baseUrl)
        val session = ErrorMessages.forError(AppError.Unauthenticated, debug = false, baseUrl = baseUrl)
        val login = ErrorMessages.forError(AppError.InvalidCredentials, debug = false, baseUrl = baseUrl)
        assertTrue(premium.contains("ChordIn Plus"))
        assertEquals(3, setOf(premium, session, login).size)
    }
}
