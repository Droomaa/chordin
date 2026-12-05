package com.chordin.app.ui.home

import com.chordin.app.domain.SongSummary
import org.junit.Assert.assertEquals
import org.junit.Test

class SongTapTest {

    private val free = SongSummary(7, "Lagu", "Artis", rank = 1, isPremium = false, isLocked = false)

    @Test
    fun `free song opens learn`() {
        assertEquals("learn/song/7", SongTap.destination(free))
    }

    @Test
    fun `locked premium song opens subscribe`() {
        assertEquals("subscribe?origin=home", SongTap.destination(free.copy(isPremium = true, isLocked = true)))
    }

    @Test
    fun `unlocked premium song opens learn`() {
        assertEquals("learn/song/7", SongTap.destination(free.copy(isPremium = true, isLocked = false)))
    }
}
