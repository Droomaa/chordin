package com.chordin.app.ui.subscribe

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SubscribeBenefitsTest {

    @Test
    fun `lists ngulik chord and not lyrics`() {
        assertEquals(listOf("Chord original", "Ngulik chord", "Tablatur", "Request Lagu"), SubscribeBenefits.map { it.title })
        assertFalse(SubscribeBenefits.single { it.kind == BenefitKind.NGULIK }.comingSoon)
        assertFalse(SubscribeBenefits.any { it.title.contains("lirik", ignoreCase = true) })
    }
}
