package com.chordin.app.data.repo

import com.chordin.app.data.remote.dto.LyricChordDto
import com.chordin.app.data.remote.dto.LyricLineDto
import com.chordin.app.data.remote.dto.SongChordOriginalDto
import com.chordin.app.data.remote.dto.SongChordRefDto
import com.chordin.app.data.remote.dto.SongDetailDto
import com.chordin.app.domain.ResolvedChord
import com.chordin.app.domain.SheetChord
import com.chordin.app.domain.SheetLine
import com.chordin.app.domain.SongSheet

internal fun SongDetailDto.toSheet(): SongSheet = SongSheet(
    id = id,
    title = title,
    artist = artist,
    capo = capo,
    isPremium = isPremium,
    lines = lyrics?.sortedBy { it.lineNo }?.map(LyricLineDto::toDomain),
)

private fun LyricLineDto.toDomain() = SheetLine(
    lineNo = lineNo,
    section = section,
    text = text,
    chords = chords.sortedBy { it.charOffset }.map(LyricChordDto::toDomain),
)

private fun LyricChordDto.toDomain() = SheetChord(charOffset, resolvedChord(chord, original, isOverridden))

internal fun resolvedChord(chord: SongChordRefDto, original: SongChordOriginalDto, isOverridden: Boolean) = ResolvedChord(
    originalSlug = original.slug,
    originalName = original.name,
    name = chord.name,
    slug = chord.slug,
    isTrackable = chord.isTrackable && chord.chordData != null,
    isOverridden = isOverridden,
    data = chord.chordData,
)
