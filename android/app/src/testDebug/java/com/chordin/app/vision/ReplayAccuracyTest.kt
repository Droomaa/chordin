package com.chordin.app.vision

import com.chordin.app.ui.learn.SpikeChords
import java.io.File
import java.util.Locale
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Gerbang akurasi M1 (Task 8): memutar ulang rekaman HP fisik di `src/test/resources/recordings/`.
 * Subfolder `bright/` dan `dim/` menandai kondisi cahaya. Di-skip bila belum ada rekaman.
 * Hasil ditulis ke stdout; salin tabelnya ke docs/accuracy-m1.md.
 */
class ReplayAccuracyTest {

    private fun loadClips(): List<LabeledClip> {
        val root = javaClass.classLoader?.getResource("recordings")?.let { File(it.toURI()) } ?: return emptyList()
        return root.walkTopDown()
            .filter { it.isFile && it.extension == "json" }
            .sortedBy { it.path }
            .map { file ->
                val lighting = file.parentFile?.name?.takeIf { it == "bright" || it == "dim" } ?: "unspecified"
                LabeledClip(RecordingFile.decode(file.readText()), lighting)
            }
            .toList()
    }

    @Test
    fun `m1 accuracy gate on recorded clips`() {
        val clips = loadClips()
        assumeTrue("No recordings in src/test/resources/recordings yet; record on a physical phone first", clips.isNotEmpty())

        val report = AccuracyReplay(SpikeChords.all).report(clips)
        println(report.toMarkdownTable())
        report.byLighting.forEach { (lighting, row) ->
            println("Cahaya $lighting: benar ${fmt(row.correctRate)}, salah lolos ${fmt(row.falsePositiveRate)} (${row.correctClips} + ${row.wrongClips} klip)")
        }
        println("Dataset lengkap (10 + 10 per chord): ${report.complete}; gerbang lulus: ${report.gatePassed}")

        val total = report.total
        assertTrue(
            "Benar terdeteksi ${fmt(total.correctRate)} < ${fmt(AccuracyReplay.MIN_CORRECT_RATE)}",
            (total.correctRate ?: 0.0) >= AccuracyReplay.MIN_CORRECT_RATE,
        )
        assertTrue(
            "Salah lolos ${fmt(total.falsePositiveRate)} > ${fmt(AccuracyReplay.MAX_FALSE_POSITIVE_RATE)}",
            (total.falsePositiveRate ?: 1.0) <= AccuracyReplay.MAX_FALSE_POSITIVE_RATE,
        )
    }

    private fun fmt(rate: Double?) = if (rate == null) "-" else String.format(Locale.ROOT, "%.0f%%", rate * 100)
}
