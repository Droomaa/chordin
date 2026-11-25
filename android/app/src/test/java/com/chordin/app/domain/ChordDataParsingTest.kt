package com.chordin.app.domain

import com.chordin.app.data.remote.dto.ChordDataDto
import com.chordin.app.data.remote.dto.toTarget
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordDataParsingTest {

    private val json = Json { ignoreUnknownKeys = true }

    // C Major (x32010), contoh chord_data v1 dari PRD.
    private val cMajorJson = """
        {
          "schema_version": 1,
          "strings": [
            { "string": 6, "state": "muted" },
            { "string": 5, "state": "fretted", "fret": 3, "finger_id": 3 },
            { "string": 4, "state": "fretted", "fret": 2, "finger_id": 2 },
            { "string": 3, "state": "open" },
            { "string": 2, "state": "fretted", "fret": 1, "finger_id": 1 },
            { "string": 1, "state": "open" }
          ],
          "barre": null
        }
    """.trimIndent()

    private fun parse(raw: String): ChordDataDto = json.decodeFromString(ChordDataDto.serializer(), raw)

    @Test
    fun `c major json parses into three finger targets`() {
        val target = parse(cMajorJson).toTarget(slug = "c-major", name = "C Major")

        assertEquals("c-major", target.slug)
        assertEquals("C Major", target.name)
        assertEquals(
            listOf(
                FingerTarget(FingerId.INDEX, 2, 1),
                FingerTarget(FingerId.MIDDLE, 4, 2),
                FingerTarget(FingerId.RING, 5, 3),
            ),
            target.fingers,
        )
    }

    @Test
    fun `muted and open strings produce no finger targets`() {
        val target = parse(cMajorJson).toTarget(slug = "c-major", name = "C Major")

        assertTrue(target.fingers.none { it.string == 6 || it.string == 3 || it.string == 1 })
    }

    @Test
    fun `snake case fields are mapped including barre`() {
        val dto = parse(
            """
            {
              "schema_version": 1,
              "strings": [ { "string": 1, "state": "fretted", "fret": 1, "finger_id": 1 } ],
              "barre": { "fret": 1, "from_string": 6, "to_string": 1, "finger_id": 1 }
            }
            """.trimIndent(),
        )

        assertEquals(1, dto.schemaVersion)
        assertEquals(1, dto.strings.single().fingerId)
        assertEquals(6, dto.barre?.fromString)
        assertEquals(1, dto.barre?.toString)
    }

    @Test
    fun `fretted string with unknown finger id is rejected`() {
        val dto = parse(
            """
            {
              "schema_version": 1,
              "strings": [ { "string": 2, "state": "fretted", "fret": 1, "finger_id": 5 } ]
            }
            """.trimIndent(),
        )

        assertThrows(IllegalArgumentException::class.java) { dto.toTarget("x", "X") }
    }

    @Test
    fun `finger ids map to mediapipe fingertip landmarks`() {
        assertEquals(listOf(1 to 8, 2 to 12, 3 to 16, 4 to 20), FingerId.entries.map { it.id to it.landmark })
    }
}
