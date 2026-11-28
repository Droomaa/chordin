package com.chordin.app.vision

import com.chordin.app.domain.FingerId
import com.chordin.app.ui.learn.SpikeChords
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AccuracyReplayTest {

    // Kalibrasi identitas: koordinat overlay = koordinat fretboard.
    private val identity = Calibration(Point2(0f, 0f), Point2(0f, 1f), Point2(1f, 0f), Point2(1f, 1f))

    private val correctC = frame(
        FingerId.INDEX to Point2(0.112f, 0.8f),
        FingerId.MIDDLE to Point2(0.329f, 0.4f),
        FingerId.RING to Point2(0.535f, 0.2f),
    )

    // Telunjuk bergeser satu senar (senar 3, bukan senar 2).
    private val wrongC = frame(
        FingerId.INDEX to Point2(0.112f, 0.6f),
        FingerId.MIDDLE to Point2(0.329f, 0.4f),
        FingerId.RING to Point2(0.535f, 0.2f),
    )

    private fun frame(vararg tips: Pair<FingerId, Point2>): HandFrame {
        val landmarks = MutableList(HandFrame.LANDMARK_COUNT) { Point2(0f, 0f) }
        tips.forEach { (finger, p) -> landmarks[finger.landmark] = p }
        return HandFrame(landmarks)
    }

    private fun clip(slug: String, label: String, frames: List<HandFrame?>, lighting: String = "bright") =
        LabeledClip(RecordingFile.of(slug, label, identity, frames), lighting)

    private val replay = AccuracyReplay(SpikeChords.all)

    @Test
    fun `clip reaches perfect only with ten consecutive correct frames`() {
        assertTrue(replay.reachesPerfect(clip("c", RecordingFile.LABEL_CORRECT, List(10) { correctC })))
        assertFalse(replay.reachesPerfect(clip("c", RecordingFile.LABEL_CORRECT, List(9) { correctC })))
        assertFalse(
            replay.reachesPerfect(
                clip("c", RecordingFile.LABEL_CORRECT, List(5) { correctC } + null + List(5) { correctC }),
            ),
        )
    }

    @Test
    fun `wrong finger never reaches perfect`() {
        assertFalse(replay.reachesPerfect(clip("c", RecordingFile.LABEL_WRONG, List(30) { wrongC })))
    }

    @Test
    fun `each clip starts from a fresh engine`() {
        val nine = clip("c", RecordingFile.LABEL_CORRECT, List(9) { correctC })
        replay.reachesPerfect(nine)
        assertFalse(replay.reachesPerfect(nine))
    }

    @Test
    fun `report counts rates per chord and in total`() {
        val clips = listOf(
            clip("c", RecordingFile.LABEL_CORRECT, List(12) { correctC }),
            clip("c", RecordingFile.LABEL_CORRECT, List(12) { correctC }),
            clip("c", RecordingFile.LABEL_CORRECT, List(3) { correctC }),
            clip("c", RecordingFile.LABEL_CORRECT, listOf(null)),
            clip("c", RecordingFile.LABEL_WRONG, List(12) { wrongC }),
            clip("c", RecordingFile.LABEL_WRONG, List(12) { correctC }),
        )
        val report = replay.report(clips)
        val c = report.rows.single { it.chordSlug == "c" }

        assertEquals(4, c.correctClips)
        assertEquals(2, c.correctPerfect)
        assertEquals(0.5, c.correctRate!!, 1e-9)
        assertEquals(2, c.wrongClips)
        assertEquals(1, c.wrongPerfect)
        assertEquals(0.5, c.falsePositiveRate!!, 1e-9)
        assertEquals(0.5, report.total.correctRate!!, 1e-9)
    }

    @Test
    fun `rates are null when a chord has no clips of a label`() {
        val report = replay.report(listOf(clip("g", RecordingFile.LABEL_CORRECT, listOf(null))))
        assertNull(report.rows.single { it.chordSlug == "g" }.falsePositiveRate)
        assertNull(report.rows.single { it.chordSlug == "c" }.correctRate)
    }

    @Test
    fun `report lists all eight chords in prd order`() {
        assertEquals(SpikeChords.all.map { it.slug }, replay.report(emptyList()).rows.map { it.chordSlug })
    }

    @Test
    fun `chord passes only with enough clips and both targets met`() {
        val ten = List(10) { clip("c", RecordingFile.LABEL_CORRECT, List(10) { correctC }) } +
            List(10) { clip("c", RecordingFile.LABEL_WRONG, List(10) { wrongC }) }
        val c = replay.report(ten).rows.single { it.chordSlug == "c" }
        assertTrue(c.complete)
        assertTrue(c.passed)

        val short = replay.report(ten.drop(1)).rows.single { it.chordSlug == "c" }
        assertFalse(short.complete)
        assertFalse(short.passed)
    }

    @Test
    fun `gate needs a complete dataset and both total targets`() {
        val all = SpikeChords.all.flatMap { chord ->
            List(10) { clip(chord.slug, RecordingFile.LABEL_CORRECT, emptyList()) } +
                List(10) { clip(chord.slug, RecordingFile.LABEL_WRONG, emptyList()) }
        }
        val report = replay.report(all)
        assertTrue(report.complete)
        // Tidak ada klip benar yang mencapai Perfect: 0% < 80%.
        assertFalse(report.gatePassed)
    }

    @Test
    fun `lighting breakdown counts clips per condition`() {
        val report = replay.report(
            listOf(
                clip("c", RecordingFile.LABEL_CORRECT, List(10) { correctC }, lighting = "bright"),
                clip("c", RecordingFile.LABEL_CORRECT, listOf(null), lighting = "dim"),
            ),
        )
        assertEquals(1.0, report.byLighting.getValue("bright").correctRate!!, 1e-9)
        assertEquals(0.0, report.byLighting.getValue("dim").correctRate!!, 1e-9)
    }

    @Test
    fun `markdown table has a row per chord plus total`() {
        val table = replay.report(emptyList()).toMarkdownTable()
        val rows = table.lines().filter { it.startsWith("|") }
        // Header, pemisah, 8 chord, total.
        assertEquals(2 + 8 + 1, rows.size)
        assertTrue(rows.last().contains("Total"))
    }

    @Test
    fun `unknown chord slug fails loudly`() {
        assertThrows(IllegalArgumentException::class.java) {
            replay.report(listOf(clip("f", RecordingFile.LABEL_CORRECT, emptyList())))
        }
    }
}
