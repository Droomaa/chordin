package com.chordin.app.data

import com.chordin.app.data.remote.dto.BarreDto
import com.chordin.app.data.remote.dto.ChordDataDto
import com.chordin.app.data.remote.dto.ChordDto
import com.chordin.app.data.remote.dto.StringDto

/** chord_data v1 seperti ChordCatalog.php: fingering dari senar 6 ke senar 1, x = muted. */
object ChordFixtures {
    fun data(fingering: String, fingers: Map<Int, Int>, barre: BarreDto? = null): ChordDataDto =
        ChordDataDto(
            schemaVersion = 1,
            strings = fingering.mapIndexed { index, c ->
                val string = 6 - index
                when {
                    c == 'x' -> StringDto(string, "muted")
                    c == '0' -> StringDto(string, "open")
                    else -> StringDto(string, "fretted", fret = c.digitToInt(), fingerId = fingers.getValue(string))
                }
            },
            barre = barre,
        )

    val C = ChordDto("c", "C", "basic", true, data("x32010", mapOf(5 to 3, 4 to 2, 2 to 1)))
    val G = ChordDto("g", "G", "basic", true, data("320003", mapOf(6 to 2, 5 to 1, 1 to 3)))
    val G7 = ChordDto("g7", "G7", "intermediate", true, data("320001", mapOf(6 to 3, 5 to 2, 1 to 1)))
    val F = ChordDto(
        "f", "F", "intermediate", false,
        data("133211", mapOf(6 to 1, 5 to 4, 4 to 3, 3 to 2, 2 to 1, 1 to 1), BarreDto(fret = 1, fromString = 6, toString = 1, fingerId = 1)),
    )
}
