package com.chordin.app.di

import android.content.Context
import android.util.Log
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.chordin.app.BuildConfig
import com.chordin.app.data.local.EncryptedTokenStore
import com.chordin.app.data.local.KeystoreTokenCipher
import com.chordin.app.data.local.TokenStore
import com.chordin.app.data.remote.AuthInterceptor
import com.chordin.app.data.remote.ChordInApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Singleton
import okhttp3.OkHttpClient

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val TAG = "NetworkModule"
    private const val CONNECT_TIMEOUT_SECONDS = 10L
    private const val READ_TIMEOUT_SECONDS = 15L

    /** DataStore khusus sesi; sengaja tidak diekspos sebagai binding `DataStore<Preferences>` umum. */
    @Provides
    @Singleton
    fun provideTokenStore(@ApplicationContext context: Context): TokenStore {
        val dataStore = PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            produceFile = { context.preferencesDataStoreFile("session") },
        )
        return EncryptedTokenStore(dataStore, KeystoreTokenCipher()) { e ->
            // Token tidak dicatat; hanya jenis kegagalannya.
            Log.w(TAG, "Stored token could not be decrypted; session cleared (${e.javaClass.simpleName})")
        }
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(tokenStore: TokenStore): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .addInterceptor(AuthInterceptor(tokenStore))
            .build()

    @Provides
    @Singleton
    fun provideChordInApi(client: OkHttpClient): ChordInApi =
        ChordInApi.create(BuildConfig.API_BASE_URL, client, ChordInApi.json)
}
