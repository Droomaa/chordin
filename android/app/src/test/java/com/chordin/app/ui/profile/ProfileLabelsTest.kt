package com.chordin.app.ui.profile

import com.chordin.app.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileLabelsTest {

    @Test
    fun `theme labels in indonesian`() {
        assertEquals(listOf("Sistem", "Terang", "Gelap"), ThemeMode.entries.map(::themeLabel))
    }

    @Test
    fun `initials take first letters of first two words`() {
        assertEquals("SM", initials("sandro mahesa putra"))
        assertEquals("S", initials("  Sandi "))
        assertEquals("?", initials(" "))
    }
}
