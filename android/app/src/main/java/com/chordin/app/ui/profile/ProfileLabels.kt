package com.chordin.app.ui.profile

import com.chordin.app.ui.theme.ThemeMode

fun themeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> "Sistem"
    ThemeMode.LIGHT -> "Terang"
    ThemeMode.DARK -> "Gelap"
}

/** Inisial avatar: huruf pertama dua kata pertama; "?" bila nama kosong. */
fun initials(name: String): String =
    name.trim().split(Regex("""\s+""")).filter { it.isNotEmpty() }.take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "?" }
