package com.chordin.app.ui.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthLabelsTest {

    @Test
    fun `throttle copy matches global constraint verbatim`() {
        assertEquals("Terlalu banyak percobaan, coba lagi sebentar.", authMessageText(AuthMessage.TOO_MANY_REQUESTS))
    }

    @Test
    fun `network copy shows base url only in debug`() {
        val url = "http://192.168.1.5:8000/api/v1/"
        assertTrue(authMessageText(AuthMessage.NETWORK, debug = true, baseUrl = url).endsWith(url))
        assertFalse(authMessageText(AuthMessage.NETWORK, debug = false, baseUrl = url).contains(url))
    }

    @Test
    fun `every message has distinct non blank copy`() {
        val texts = AuthMessage.entries.map(::authMessageText)
        assertTrue(texts.all { it.isNotBlank() })
        assertEquals(texts.size, texts.toSet().size)
    }
}
