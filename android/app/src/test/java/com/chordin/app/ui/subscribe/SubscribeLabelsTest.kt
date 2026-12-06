package com.chordin.app.ui.subscribe

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SubscribeLabelsTest {

    @Test
    fun `network copy shows base url only in debug`() {
        val url = "http://192.168.1.5:8000/api/v1/"
        assertTrue(subscribeMessageText(SubscribeMessage.NETWORK, debug = true, baseUrl = url).endsWith(url))
        assertFalse(subscribeMessageText(SubscribeMessage.NETWORK, debug = false, baseUrl = url).contains(url))
    }

    @Test
    fun `every message has distinct non blank copy`() {
        val texts = SubscribeMessage.entries.map(::subscribeMessageText)
        assertTrue(texts.all { it.isNotBlank() })
        assertEquals(texts.size, texts.toSet().size)
    }

    @Test
    fun `benefits follow prd f5 and mark later features as coming soon`() {
        assertEquals(
            listOf("Chord original", "Ngulik chord", "Tablatur", "Request Lagu"),
            SubscribeBenefits.map { it.title },
        )
        assertEquals(listOf(false, false, true, true), SubscribeBenefits.map { it.comingSoon })
    }
}
