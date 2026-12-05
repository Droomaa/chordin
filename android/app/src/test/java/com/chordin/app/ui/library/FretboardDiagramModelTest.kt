package com.chordin.app.ui.library

import com.chordin.app.data.ChordFixtures
import com.chordin.app.data.remote.dto.BarreDto
import org.junit.Assert.assertEquals
import org.junit.Test

class FretboardDiagramModelTest {

    @Test
    fun `c major yields dots (5,3,3) (4,2,2) (2,1,1), muted 6, open 3 and 1`() {
        val model = FretboardDiagramModel.from(ChordFixtures.C.chordData)

        assertEquals(listOf(Dot(5, 3, 3), Dot(4, 2, 2), Dot(2, 1, 1)), model.dots)
        assertEquals(listOf(6), model.muted)
        assertEquals(listOf(3, 1), model.open)
        assertEquals(null, model.barre)
    }

    @Test
    fun `f major keeps barre info and drops dots covered by the barre`() {
        val model = FretboardDiagramModel.from(ChordFixtures.F.chordData)

        assertEquals(BarreDto(fret = 1, fromString = 6, toString = 1, fingerId = 1), model.barre)
        assertEquals(listOf(Dot(5, 3, 4), Dot(4, 3, 3), Dot(3, 2, 2)), model.dots)
        assertEquals(emptyList<Int>(), model.muted)
        assertEquals(emptyList<Int>(), model.open)
    }
}
