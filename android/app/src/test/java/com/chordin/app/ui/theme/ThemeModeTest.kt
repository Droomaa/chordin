package com.chordin.app.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeModeTest {

    @Test
    fun `system follows device while light and dark override it`() {
        assertEquals(true, ThemeMode.SYSTEM.isDark(systemDark = true))
        assertEquals(false, ThemeMode.SYSTEM.isDark(systemDark = false))
        assertEquals(false, ThemeMode.LIGHT.isDark(systemDark = true))
        assertEquals(true, ThemeMode.DARK.isDark(systemDark = false))
    }

    @Test
    fun `unknown stored value falls back to system`() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage("PURPLE"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromStorage("DARK"))
    }
}
