package com.chordin.app.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordNameRuleTest {

    @Test
    fun `accepts common chord names`() {
        listOf("C", "F#m", "Bbmaj7", "Fmaj7", "G/B", "Dsus2", "Cadd9", "Bdim", "C°", "Bø7", "E7(b9)").forEach {
            assertTrue("$it should be valid", ChordNameRule.isValid(it))
        }
    }

    @Test
    fun `rejects invalid names`() {
        listOf("", "H7", "asdf", "Am<script>", "C".repeat(17), " C", "c").forEach {
            assertFalse("'$it' should be invalid", ChordNameRule.isValid(it))
        }
    }

    @Test
    fun `sixteen characters is the maximum`() {
        // Sama dengan regex server: root + aksidental opsional + maksimal 14 karakter.
        assertTrue(ChordNameRule.isValid("C#" + "m".repeat(14)))
        assertFalse(ChordNameRule.isValid("C#" + "m".repeat(15)))
        assertTrue(ChordNameRule.isValid("C" + "m".repeat(14)))
        assertFalse(ChordNameRule.isValid("C" + "m".repeat(15)))
    }
}
