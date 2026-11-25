package com.chordin.app.vision

import com.chordin.app.domain.ChordTarget
import com.chordin.app.domain.FingerId
import com.chordin.app.domain.FingerTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackerEngineTest {

    private val identity = FretboardMapper.create(
        Calibration(Point2(0f, 0f), Point2(0f, 1f), Point2(1f, 0f), Point2(1f, 1f)),
    )!!

    private val cMajor = ChordTarget(
        "c-major", "C Major",
        listOf(
            FingerTarget(FingerId.INDEX, 2, 1),
            FingerTarget(FingerId.MIDDLE, 4, 2),
            FingerTarget(FingerId.RING, 5, 3),
        ),
    )

    private val correctTips = mapOf(
        FingerId.INDEX to Point2(0.112f, 0.8f),
        FingerId.MIDDLE to Point2(0.329f, 0.4f),
        FingerId.RING to Point2(0.535f, 0.2f),
    )

    private fun frame(tips: Map<FingerId, Point2>): HandFrame {
        val landmarks = MutableList(HandFrame.LANDMARK_COUNT) { Point2(0f, 0f) }
        tips.forEach { (finger, p) -> landmarks[finger.landmark] = p }
        return HandFrame(landmarks)
    }

    private val correctFrame = frame(correctTips)

    @Test
    fun `perfect only on tenth consecutive correct frame`() {
        val engine = TrackerEngine(identity, cMajor)
        val perfect = List(10) { engine.process(correctFrame).perfect }
        assertEquals(List(9) { false } + true, perfect)
    }

    @Test
    fun `null frame mid hold resets`() {
        val engine = TrackerEngine(identity, cMajor)
        repeat(5) { engine.process(correctFrame) }

        val lost = engine.process(null)
        assertFalse(lost.handVisible)
        assertFalse(lost.perfect)
        assertEquals(cMajor.fingers.associate { it.finger to FingerStatus.MISSING }, lost.evaluation.perFinger)
        assertTrue(lost.tips.values.all { it == null })

        repeat(9) { assertFalse("frame ${it + 1} after null", engine.process(correctFrame).perfect) }
        assertTrue(engine.process(correctFrame).perfect)
    }

    @Test
    fun `single wrong frame resets hold`() {
        val engine = TrackerEngine(identity, cMajor)
        repeat(5) { engine.process(correctFrame) }

        val wrong = engine.process(frame(correctTips + (FingerId.INDEX to Point2(0.9f, 0.8f))))
        assertEquals(FingerStatus.WRONG, wrong.evaluation.perFinger.getValue(FingerId.INDEX))
        assertFalse(wrong.perfect)

        // EMA (alpha 0.4) menunda pemulihan satu frame: u telunjuk 0.425 -> 0.300 (masih di luar
        // batas sel 0.269, WRONG) -> 0.225 (CORRECT). Hold mulai lagi dari frame kedua, sehingga
        // perfect pertama muncul pada frame benar ke-11 setelah frame salah.
        val afterWrong = List(11) { engine.process(correctFrame) }
        assertEquals(FingerStatus.WRONG, afterWrong.first().evaluation.perFinger.getValue(FingerId.INDEX))
        assertEquals(List(10) { false } + true, afterWrong.map { it.perfect })
    }

    @Test
    fun `tip mapped outside fretboard is MISSING even right after a correct frame`() {
        val engine = TrackerEngine(identity, cMajor)
        engine.process(correctFrame)

        // Tanpa penyaringan, EMA akan menarik 1.5 ke dalam [0, 1] dan menghasilkan WRONG.
        val out = engine.process(frame(correctTips + (FingerId.RING to Point2(1.5f, 0.2f))))
        assertEquals(FingerStatus.MISSING, out.evaluation.perFinger.getValue(FingerId.RING))
        assertNull(out.tips.getValue(FingerId.RING))
        assertTrue(out.handVisible)
    }

    @Test
    fun `non finite landmark is MISSING and does not poison smoothing`() {
        val engine = TrackerEngine(identity, cMajor)
        engine.process(correctFrame)

        val nan = engine.process(frame(correctTips + (FingerId.RING to Point2(Float.NaN, 0.2f))))
        assertEquals(FingerStatus.MISSING, nan.evaluation.perFinger.getValue(FingerId.RING))
        assertNull(nan.tips.getValue(FingerId.RING))

        val recovered = engine.process(correctFrame)
        assertEquals(FingerStatus.CORRECT, recovered.evaluation.perFinger.getValue(FingerId.RING))
    }

    @Test
    fun `point on homography vanishing line is MISSING without crashing`() {
        // Mapper (x, y) -> (x, y) / (0.5x + 1): garis hilangnya x = -2, tempat w = 0.
        val perspective = FretboardMapper.create(
            Calibration(Point2(0f, 0f), Point2(0f, 1f), Point2(2f, 0f), Point2(2f, 2f)),
        )!!
        val engine = TrackerEngine(perspective, cMajor)

        val out = engine.process(frame(mapOf(FingerId.RING to Point2(-2f, 0.5f))))
        assertEquals(FingerStatus.MISSING, out.evaluation.perFinger.getValue(FingerId.RING))
        assertNull(out.tips.getValue(FingerId.RING))
    }

    @Test
    fun `reset clears hold progress`() {
        val engine = TrackerEngine(identity, cMajor)
        repeat(9) { engine.process(correctFrame) }
        engine.reset()
        repeat(9) { assertFalse(engine.process(correctFrame).perfect) }
        assertTrue(engine.process(correctFrame).perfect)
    }

    @Test
    fun `hand frame requires 21 landmarks`() {
        assertThrows(IllegalArgumentException::class.java) { HandFrame(List(20) { Point2(0f, 0f) }) }
    }
}
