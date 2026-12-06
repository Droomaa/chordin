package com.chordin.app.ui.nav

/** Rute navigasi aplikasi. */
object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val HOME = "home"
    const val LIBRARY = "library"
    const val LEARN = "learn"
    const val PROFILE = "profile"
    const val SUBSCRIBE = "subscribe"
    const val ARG_ORIGIN = "origin"
    const val SUBSCRIBE_PATTERN = "$SUBSCRIBE?$ARG_ORIGIN={$ARG_ORIGIN}"
    const val LEARN_SONG = "learn/song/{id}"
    const val LEARN_CHORD = "learn/chord/{slug}"
    const val ARG_ID = "id"
    const val ARG_SLUG = "slug"

    fun learnSong(id: Long): String = "learn/song/$id"

    fun learnChord(slug: String): String = "learn/chord/$slug"

    const val SONG_SHEET = "song/{id}/sheet"

    fun songSheet(id: Long): String = "song/$id/sheet"

    const val CHORD_DETAIL = "library/{slug}"

    fun chordDetail(slug: String): String = "library/$slug"
}
