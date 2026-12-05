package com.chordin.app.ui.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthLabelsTest {

    @Test
    fun `throttle copy matches global constraint verbatim`() {
        assertEquals("Terlalu banyak percobaan, coba lagi sebentar.", authMessageText(AuthMessage.TOO_MANY_REQUESTS))
    }

    @Test
    fun `every message has distinct non blank copy`() {
        val texts = AuthMessage.entries.map(::authMessageText)
        assertTrue(texts.all { it.isNotBlank() })
        assertEquals(texts.size, texts.toSet().size)
    }
}
