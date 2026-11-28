package com.chordin.app.di

import android.content.Context
import com.chordin.app.ui.learn.SpikeTrackerViewModel
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Named

/** Dependensi layar spike tracker; hanya ada di build debug. */
@Module
@InstallIn(SingletonComponent::class)
object SpikeModule {

    /** Direktori rekaman di penyimpanan eksternal milik aplikasi; jatuh ke penyimpanan internal bila tidak tersedia. */
    @Provides
    @Named(SpikeTrackerViewModel.RECORDINGS_DIR)
    fun recordingsDir(@ApplicationContext context: Context): File =
        context.getExternalFilesDir("recordings") ?: File(context.filesDir, "recordings")
}
