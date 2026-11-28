package com.chordin.app.ui.learn

import com.chordin.app.data.remote.dto.ChordDataDto
import com.chordin.app.data.remote.dto.StringDto
import com.chordin.app.data.remote.dto.toTarget
import com.chordin.app.domain.ChordTarget

/**
 * Delapan chord open P0 untuk layar spike, disalin dari `backend/database/seeders/Data/ChordCatalog.php`
 * (fingering senar 6 -> 1, peta senar -> finger_id) dan diproses lewat parser `chord_data` yang sama.
 */
object SpikeChords {
    val all: List<ChordTarget> = listOf(
        chord("c", "C", "x32010", mapOf(5 to 3, 4 to 2, 2 to 1)),
        chord("g", "G", "320003", mapOf(6 to 2, 5 to 1, 1 to 3)),
        chord("d", "D", "xx0232", mapOf(3 to 1, 2 to 3, 1 to 2)),
        chord("a", "A", "x02220", mapOf(4 to 1, 3 to 2, 2 to 3)),
        chord("e", "E", "022100", mapOf(5 to 2, 4 to 3, 3 to 1)),
        chord("am", "Am", "x02210", mapOf(4 to 2, 3 to 3, 2 to 1)),
        chord("em", "Em", "022000", mapOf(5 to 2, 4 to 3)),
        chord("dm", "Dm", "xx0231", mapOf(3 to 2, 2 to 3, 1 to 1)),
    )

    private fun chord(slug: String, name: String, fingering: String, fingers: Map<Int, Int>): ChordTarget {
        require(fingering.length == 6) { "Fingering '$fingering' must have 6 characters" }
        val strings = fingering.mapIndexed { index, c ->
            val string = 6 - index
            when {
                c == 'x' -> StringDto(string, "muted")
                c == '0' -> StringDto(string, "open")
                else -> StringDto(string, "fretted", fret = c.digitToInt(), fingerId = fingers.getValue(string))
            }
        }
        return ChordDataDto(schemaVersion = 1, strings = strings).toTarget(slug, name)
    }
}
