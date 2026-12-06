package com.chordin.app.ui.song

import org.junit.Assert.assertEquals
import org.junit.Test

class ChordLineLayoutTest {

    @Test
    fun `ascii offset maps to same index`() {
        assertEquals(3, ChordLineLayout.utf16Index("Amazing", 3))
    }

    @Test
    fun `offset after an emoji converts to utf16 index`() {
        assertEquals(2, ChordLineLayout.utf16Index("😀a", 1))
    }

    @Test
    fun `offset beyond text clamps to length`() {
        assertEquals(4, ChordLineLayout.utf16Index("sing", 9))
        assertEquals(0, ChordLineLayout.utf16Index("", 2))
    }

    @Test
    fun `non overlapping chords keep their x`() {
        assertEquals(listOf(0f, 50f), ChordLineLayout.place(listOf(0f, 50f), listOf(20f, 20f), minGap = 4f))
    }

    @Test
    fun `overlapping chord shifts right by min gap`() {
        assertEquals(listOf(0f, 24f), ChordLineLayout.place(listOf(0f, 10f), listOf(20f, 20f), minGap = 4f))
    }

    @Test
    fun `shift cascades to later chords`() {
        assertEquals(
            listOf(0f, 24f, 48f, 100f),
            ChordLineLayout.place(listOf(0f, 10f, 30f, 100f), listOf(20f, 20f, 10f, 10f), minGap = 4f),
        )
    }
}
