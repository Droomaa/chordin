package com.chordin.app.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.chordin.app.BuildConfig
import com.chordin.app.data.remote.AppError
import com.chordin.app.ui.components.ErrorCard

/** Copy error untuk build yang sedang berjalan; base URL hanya muncul di build debug. */
fun appErrorText(error: AppError): String = ErrorMessages.forError(error, BuildConfig.DEBUG, BuildConfig.API_BASE_URL)

/** Kartu gagal memuat dengan pesan dari [ErrorMessages] dan tombol Coba lagi. */
@Composable
fun ErrorView(
    error: AppError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Gagal memuat",
    message: String = appErrorText(error),
) {
    ErrorCard(title, message, onRetry, modifier)
}
