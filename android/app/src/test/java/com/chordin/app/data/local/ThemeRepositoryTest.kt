package com.chordin.app.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.chordin.app.ui.theme.ThemeMode
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class ThemeRepositoryTest {

    private lateinit var dir: File
    private lateinit var scope: CoroutineScope
    private lateinit var dataStore: DataStore<Preferences>

    @Before
    fun setUp() {
        dir = Files.createTempDirectory("theme-store").toFile()
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        dataStore = PreferenceDataStoreFactory.create(scope = scope) { File(dir, "settings.preferences_pb") }
    }

    @After
    fun tearDown() {
        scope.cancel()
        dir.deleteRecursively()
    }

    @Test
    fun `defaults to SYSTEM`() = runTest {
        assertEquals(ThemeMode.SYSTEM, ThemeRepository(dataStore).mode.first())
    }

    @Test
    fun `persists LIGHT then DARK`() = runTest {
        val repo = ThemeRepository(dataStore)

        repo.set(ThemeMode.LIGHT)
        assertEquals(ThemeMode.LIGHT, repo.mode.first())

        repo.set(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, ThemeRepository(dataStore).mode.first())
    }

    @Test
    fun `unknown stored value falls back to SYSTEM`() = runTest {
        dataStore.edit { it[stringPreferencesKey("theme_mode")] = "SEPIA" }

        assertEquals(ThemeMode.SYSTEM, ThemeRepository(dataStore).mode.first())
    }
}
