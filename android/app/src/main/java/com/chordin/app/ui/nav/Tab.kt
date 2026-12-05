package com.chordin.app.ui.nav

/** Tab navbar (DESIGN.md #4). [route] adalah pola rute di NavHost. */
enum class Tab(val label: String, val route: String) {
    HOME("Home", Routes.HOME),
    LIBRARY("Library", Routes.LIBRARY),
    LEARN("Belajar", Routes.LEARN),
    PLUS("Plus", Routes.SUBSCRIBE_PATTERN),
    PROFILE("Profile", Routes.PROFILE),
}
