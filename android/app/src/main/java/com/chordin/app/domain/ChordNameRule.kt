package com.chordin.app.domain

/**
 * Validasi nama chord pengganti ngulik untuk umpan balik cepat di layar. Pola dan panjang sama persis dengan
 * `SaveChordOverrideRequest` di server; server tetap penentu.
 */
object ChordNameRule {
    const val MAX_LENGTH = 16

    private val pattern = Regex("^[A-G](#|b)?[A-Za-z0-9#b+()/°ø-]{0,14}$")

    fun isValid(name: String): Boolean = name.length <= MAX_LENGTH && pattern.matches(name)
}
