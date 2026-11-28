package com.chordin.app.vision

import com.chordin.app.domain.ChordTarget
import java.util.Locale

/** Satu klip rekaman beserta kondisi cahaya (nama folder: `bright`, `dim`, atau lainnya). */
data class LabeledClip(val recording: RecordingFile, val lighting: String)

data class AccuracyRow(
    val chordSlug: String,
    val correctClips: Int,
    val correctPerfect: Int,
    val wrongClips: Int,
    val wrongPerfect: Int,
) {
    /** Klip benar yang mencapai Perfect, atau null tanpa klip benar. */
    val correctRate: Double? get() = if (correctClips == 0) null else correctPerfect.toDouble() / correctClips

    /** Klip salah yang (keliru) mencapai Perfect, atau null tanpa klip salah. */
    val falsePositiveRate: Double? get() = if (wrongClips == 0) null else wrongPerfect.toDouble() / wrongClips

    val complete: Boolean
        get() = correctClips >= AccuracyReplay.CLIPS_PER_LABEL && wrongClips >= AccuracyReplay.CLIPS_PER_LABEL

    val targetsMet: Boolean
        get() {
            val correct = correctRate ?: return false
            val falsePositive = falsePositiveRate ?: return false
            return correct >= AccuracyReplay.MIN_CORRECT_RATE && falsePositive <= AccuracyReplay.MAX_FALSE_POSITIVE_RATE
        }

    val passed: Boolean get() = complete && targetsMet

    operator fun plus(o: AccuracyRow) = AccuracyRow(
        chordSlug,
        correctClips + o.correctClips,
        correctPerfect + o.correctPerfect,
        wrongClips + o.wrongClips,
        wrongPerfect + o.wrongPerfect,
    )
}

data class AccuracyReport(
    val rows: List<AccuracyRow>,
    val total: AccuracyRow,
    val byLighting: Map<String, AccuracyRow>,
) {
    /** Setiap chord punya minimal [AccuracyReplay.CLIPS_PER_LABEL] klip benar dan salah. */
    val complete: Boolean get() = rows.all { it.complete }

    /** Gerbang M1: dataset lengkap dan target total (bukan per chord) tercapai. */
    val gatePassed: Boolean get() = complete && total.targetsMet

    fun toMarkdownTable(): String = buildString {
        appendLine("| Chord | Klip benar | Klip salah | Benar terdeteksi | Salah lolos | Keputusan |")
        appendLine("| --- | --- | --- | --- | --- | --- |")
        rows.forEach { appendLine(it.toMarkdownRow(it.chordSlug, chordDecision(it))) }
        appendLine(total.toMarkdownRow("Total", gateDecision()))
    }

    private fun chordDecision(row: AccuracyRow) = when {
        !row.complete -> "data kurang"
        row.passed -> "lacak"
        else -> "tandai tidak dilacak"
    }

    private fun gateDecision() = when {
        !complete -> "data kurang"
        gatePassed -> "go"
        else -> "no-go"
    }

    private fun AccuracyRow.toMarkdownRow(name: String, decision: String) =
        "| $name | $correctClips | $wrongClips | ${percent(correctPerfect, correctRate)} | " +
            "${percent(wrongPerfect, falsePositiveRate)} | $decision |"

    private fun percent(count: Int, rate: Double?) =
        if (rate == null) "-" else String.format(Locale.ROOT, "%.0f%% (%d)", rate * 100, count)
}

/**
 * Memutar ulang rekaman landmark lewat [TrackerEngine] (mesin baru per klip) dan menghitung
 * metrik akurasi M1 (PRD bagian Strategi pengujian dan validasi akurasi). Kode bantu tes, bukan produksi.
 */
class AccuracyReplay(chords: List<ChordTarget>) {

    private val chords: List<ChordTarget> = chords.toList()
    private val bySlug = chords.associateBy { it.slug }

    fun reachesPerfect(clip: LabeledClip): Boolean {
        val target = targetOf(clip)
        val mapper = requireNotNull(FretboardMapper.create(clip.recording.toCalibration())) {
            "Degenerate calibration in recording for '${clip.recording.chordSlug}'"
        }
        val engine = TrackerEngine(mapper, target)
        return clip.recording.toFrames().any { engine.process(it).perfect }
    }

    fun report(clips: List<LabeledClip>): AccuracyReport {
        val scored = clips.map { it to reachesPerfect(it) }
        fun rowOf(slug: String, items: List<Pair<LabeledClip, Boolean>>): AccuracyRow {
            val correct = items.filter { it.first.recording.label == RecordingFile.LABEL_CORRECT }
            val wrong = items.filter { it.first.recording.label == RecordingFile.LABEL_WRONG }
            return AccuracyRow(slug, correct.size, correct.count { it.second }, wrong.size, wrong.count { it.second })
        }
        val rows = chords.map { chord -> rowOf(chord.slug, scored.filter { it.first.recording.chordSlug == chord.slug }) }
        val total = rowOf("total", scored)
        val byLighting = scored.groupBy { it.first.lighting }.mapValues { (lighting, items) -> rowOf(lighting, items) }
        return AccuracyReport(rows, total, byLighting)
    }

    private fun targetOf(clip: LabeledClip): ChordTarget =
        requireNotNull(bySlug[clip.recording.chordSlug]) {
            "Unknown chord '${clip.recording.chordSlug}'; expected one of ${bySlug.keys}"
        }

    companion object {
        /** PRD Tujuan #5: benar terdeteksi minimal 80%, salah terdeteksi benar maksimal 10%. */
        const val MIN_CORRECT_RATE = 0.80
        const val MAX_FALSE_POSITIVE_RATE = 0.10

        /** PRD: 10 klip benar dan 10 klip salah per chord. */
        const val CLIPS_PER_LABEL = 10
    }
}
