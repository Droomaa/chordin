package com.chordin.app.data.remote.dto

import com.chordin.app.domain.ChordTarget
import com.chordin.app.domain.FingerId
import com.chordin.app.domain.FingerTarget
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Representasi `chord_data` v1 dari API (lihat PRD, "Format chord_data v1"). */
@Serializable
data class ChordDataDto(
    @SerialName("schema_version") val schemaVersion: Int,
    @SerialName("strings") val strings: List<StringDto>,
    @SerialName("barre") val barre: BarreDto? = null,
)

@Serializable
data class StringDto(
    @SerialName("string") val string: Int,
    @SerialName("state") val state: String,
    @SerialName("fret") val fret: Int? = null,
    @SerialName("finger_id") val fingerId: Int? = null,
)

@Serializable
data class BarreDto(
    @SerialName("fret") val fret: Int,
    @SerialName("from_string") val fromString: Int,
    @SerialName("to_string") val toString: Int,
    @SerialName("finger_id") val fingerId: Int,
)

private const val STATE_FRETTED = "fretted"

/**
 * Menurunkan target jari dari senar berstatus `fretted`, urut menurut `finger.id`.
 * Melempar [IllegalArgumentException] bila senar fretted tidak punya `fret`/`finger_id` yang valid.
 */
fun ChordDataDto.toTarget(slug: String, name: String): ChordTarget {
    val fingers = strings
        .filter { it.state == STATE_FRETTED }
        .map { s ->
            val fret = requireNotNull(s.fret) { "Fretted string ${s.string} has no fret" }
            val fingerId = requireNotNull(s.fingerId) { "Fretted string ${s.string} has no finger_id" }
            FingerTarget(finger = FingerId.fromId(fingerId), string = s.string, fret = fret)
        }
        .sortedBy { it.finger.id }
    return ChordTarget(slug = slug, name = name, fingers = fingers)
}
