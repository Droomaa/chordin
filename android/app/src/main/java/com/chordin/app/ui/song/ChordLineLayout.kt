package com.chordin.app.ui.song

/**
 * Perhitungan posisi chord di atas lirik, murni tanpa Compose agar diuji di JVM. Server memberi offset
 * chord sebagai indeks code point Unicode, sedangkan `String` Kotlin dan TextLayout memakai indeks UTF-16.
 */
object ChordLineLayout {

    /** Indeks UTF-16 untuk code point ke-[codePointOffset], dijepit ke `0..text.length`. */
    fun utf16Index(text: String, codePointOffset: Int): Int {
        if (codePointOffset <= 0) return 0
        val total = text.codePointCount(0, text.length)
        if (codePointOffset >= total) return text.length
        return text.offsetByCodePoints(0, codePointOffset)
    }

    /**
     * Posisi x tiap label chord. [starts] dan [widths] berurutan dari kiri ke kanan; label yang akan
     * menimpa label sebelumnya digeser ke kanan sehingga jarak antarlabel minimal [minGap].
     */
    fun place(starts: List<Float>, widths: List<Float>, minGap: Float): List<Float> {
        require(starts.size == widths.size) { "starts and widths must have the same size" }
        val placed = ArrayList<Float>(starts.size)
        starts.forEachIndexed { i, start ->
            val earliest = if (i == 0) start else placed[i - 1] + widths[i - 1] + minGap
            placed += maxOf(start, earliest)
        }
        return placed
    }
}
