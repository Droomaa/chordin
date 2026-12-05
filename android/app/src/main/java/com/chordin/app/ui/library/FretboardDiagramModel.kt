package com.chordin.app.ui.library

import com.chordin.app.data.remote.dto.BarreDto
import com.chordin.app.data.remote.dto.ChordDataDto

/** Satu titik jari: senar 1-6, fret 1-5, nomor jari 1-4. */
data class Dot(val string: Int, val fret: Int, val finger: Int)

/**
 * Data gambar diagram fretboard, urut dari senar 6 ke senar 1 seperti `chord_data`.
 * Titik yang tertutup barre (fret dan jari sama) tidak diulang; barre digambar sebagai garis.
 */
data class FretboardDiagramModel(
    val dots: List<Dot>,
    val muted: List<Int>,
    val open: List<Int>,
    val barre: BarreDto?,
) {
    companion object {
        fun from(data: ChordDataDto): FretboardDiagramModel {
            val barre = data.barre
            val dots = data.strings
                .filter { it.state == "fretted" && it.fret != null && it.fingerId != null }
                .map { Dot(it.string, it.fret!!, it.fingerId!!) }
                .filterNot { barre != null && it.fret == barre.fret && it.finger == barre.fingerId && it.string in barre.strings() }
            return FretboardDiagramModel(
                dots = dots,
                muted = data.strings.filter { it.state == "muted" }.map { it.string },
                open = data.strings.filter { it.state == "open" }.map { it.string },
                barre = barre,
            )
        }

        private fun BarreDto.strings(): IntRange = minOf(fromString, toString)..maxOf(fromString, toString)
    }
}
