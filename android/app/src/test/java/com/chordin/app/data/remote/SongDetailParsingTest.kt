package com.chordin.app.data.remote

import com.chordin.app.data.remote.dto.DataEnvelope
import com.chordin.app.data.remote.dto.SongDetailDto
import com.chordin.app.data.remote.dto.SongDto
import com.chordin.app.data.repo.toSheet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SongDetailParsingTest {

    private val cData = """{"schema_version":1,"strings":[{"string":6,"state":"muted"},{"string":5,"state":"fretted","fret":3,"finger_id":3},{"string":4,"state":"fretted","fret":2,"finger_id":2},{"string":3,"state":"open"},{"string":2,"state":"fretted","fret":1,"finger_id":1},{"string":1,"state":"open"}],"barre":null}"""

    private fun chord(slug: String?, name: String, trackable: Boolean, data: String?, original: String, originalName: String, overridden: Boolean) =
        """{"chord":{"slug":${slug?.let { "\"$it\"" } ?: "null"},"name":"$name","is_trackable":$trackable,"chord_data":${data ?: "null"}},"original":{"slug":"$original","name":"$originalName"},"is_overridden":$overridden}"""

    private fun detail(lyrics: String) = """
        {"data":{"id":34,"title":"Auld Lang Syne","artist":"Robert Burns","is_premium":true,"capo":0,"tablature":null,"variant":"original",
        "chords":[{"position":1,"label":null,${chord("c", "C", true, cData, "c", "C", false).removeSurrounding("{", "}")}},
                  {"position":2,"label":null,${chord(null, "Fmaj7", false, null, "f", "F", true).removeSurrounding("{", "}")}}],
        "lyrics":$lyrics}}
    """.trimIndent()

    private fun parse(json: String): SongDetailDto =
        ChordInApi.json.decodeFromString(DataEnvelope.serializer(SongDetailDto.serializer()), json).data

    @Test
    fun `parses lyrics lines with section text and chord offsets`() {
        val lyrics = """[
            {"line_no":1,"section":"Verse","text":"Should auld acquaintance be forgot","chords":[{"char_offset":7,${chord("c", "C", true, cData, "c", "C", false).removeSurrounding("{", "}")}}]},
            {"line_no":2,"section":null,"text":"","chords":[]}
        ]"""

        val sheet = parse(detail(lyrics)).toSheet()
        val lines = sheet.lines!!

        assertEquals(34L, sheet.id)
        assertEquals("Auld Lang Syne", sheet.title)
        assertTrue(sheet.isPremium)
        assertEquals(listOf(1, 2), lines.map { it.lineNo })
        assertEquals("Verse", lines[0].section)
        assertNull(lines[1].section)
        assertEquals("Should auld acquaintance be forgot", lines[0].text)
        assertEquals(7, lines[0].chords.single().charOffset)
        assertEquals("C", lines[0].chords.single().chord.name)
        assertTrue(lines[0].chords.single().chord.data != null)
        assertEquals(emptyList<Any>(), lines[1].chords)
    }

    @Test
    fun `lyrics null parses as no lines`() {
        assertNull(parse(detail("null")).toSheet().lines)
    }

    @Test
    fun `overridden chord without chord data parses as non trackable with original name`() {
        val lyrics = """[{"line_no":1,"section":null,"text":"And never brought to mind?","chords":[{"char_offset":4,${chord(null, "Fmaj7", false, null, "f", "F", true).removeSurrounding("{", "}")}}]}]"""

        val resolved = parse(detail(lyrics)).toSheet().lines!!.single().chords.single().chord

        assertEquals("Fmaj7", resolved.name)
        assertEquals("f", resolved.originalSlug)
        assertEquals("F", resolved.originalName)
        assertNull(resolved.slug)
        assertNull(resolved.data)
        assertFalse(resolved.isTrackable)
        assertTrue(resolved.isOverridden)
    }

    @Test
    fun `song list item parses has_lyrics with false as default`() {
        val with = ChordInApi.json.decodeFromString(SongDto.serializer(), """{"id":1,"title":"A","artist":"B","popularity_rank":31,"is_premium":false,"is_locked":false,"has_lyrics":true}""")
        val without = ChordInApi.json.decodeFromString(SongDto.serializer(), """{"id":2,"title":"A","artist":"B","popularity_rank":1,"is_premium":false,"is_locked":false}""")

        assertTrue(with.hasLyrics)
        assertFalse(without.hasLyrics)
    }
}
