package com.chordin.app.ui.learn

import com.chordin.app.data.ChordFixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PracticeSessionTest {

    private val c = PracticeChord("c", "C", true, ChordFixtures.C.chordData)
    private val f = PracticeChord("f", "F", false, ChordFixtures.F.chordData)
    private val g = PracticeChord("g", "G", true, ChordFixtures.G.chordData)

    @Test
    fun `non trackable chords are filtered out keeping order`() {
        val session = PracticeSession("Lagu", listOf(c, f, g))

        assertEquals(listOf("c", "g"), session.playable.map { it.slug })
        assertEquals("c", session.current?.slug)
        assertEquals(0, session.index)
    }

    @Test
    fun `song with only non trackable chords is empty`() {
        val session = PracticeSession("Lagu", listOf(f))

        assertTrue(session.isEmpty)
        assertNull(session.current)
        assertFalse(session.isFinished)
    }

    @Test
    fun `song with no chords is empty`() {
        assertTrue(PracticeSession("Lagu", emptyList()).isEmpty)
    }

    @Test
    fun `chord without data or with invalid data is skipped instead of crashing`() {
        val noData = PracticeChord("x", "X", true, null)
        val broken = PracticeChord("y", "Y", true, ChordFixtures.C.chordData.copy(strings = ChordFixtures.C.chordData.strings.map { it.copy(fingerId = if (it.state == "fretted") 9 else null) }))

        assertEquals(listOf("c"), PracticeSession("Lagu", listOf(noData, broken, c)).playable.map { it.slug })
    }

    @Test
    fun `advance past last chord marks finished`() {
        val session = PracticeSession("Lagu", listOf(c, g))

        session.advance()
        assertEquals("g", session.current?.slug)
        assertFalse(session.isFinished)
        session.advance()

        assertTrue(session.isFinished)
        assertNull(session.current)
        session.advance()
        assertEquals(2, session.index)
    }

    @Test
    fun `skip moves to next like advance`() {
        val session = PracticeSession("Lagu", listOf(c, g))

        session.skip()

        assertEquals(1, session.index)
        assertEquals("g", session.current?.slug)
    }

    @Test
    fun `repeated chords in a song stay in sequence`() {
        assertEquals(listOf("c", "g", "c"), PracticeSession("Lagu", listOf(c, g, c)).playable.map { it.slug })
    }
}
