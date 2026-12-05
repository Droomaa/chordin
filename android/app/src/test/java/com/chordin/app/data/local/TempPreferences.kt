package com.chordin.app.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.rules.ExternalResource

/** DataStore Preferences di folder sementara, dibuang setelah tiap tes. */
class TempPreferences : ExternalResource() {
    private lateinit var dir: File
    private lateinit var scope: CoroutineScope
    lateinit var dataStore: DataStore<Preferences>
        private set

    override fun before() {
        dir = Files.createTempDirectory("prefs").toFile()
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        dataStore = PreferenceDataStoreFactory.create(scope = scope) { File(dir, "settings.preferences_pb") }
    }

    override fun after() {
        scope.cancel()
        dir.deleteRecursively()
    }
}
