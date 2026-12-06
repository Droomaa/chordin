package com.chordin.app.ui.auth

import com.chordin.app.data.remote.AppError
import com.chordin.app.ui.common.ErrorMessages

/** Copy pesan umum layar Masuk/Daftar; teksnya dari [ErrorMessages] agar sama dengan layar lain. */
fun authMessageText(message: AuthMessage, debug: Boolean = false, baseUrl: String = ""): String {
    val error = when (message) {
        AuthMessage.INVALID_CREDENTIALS -> AppError.InvalidCredentials
        AuthMessage.NETWORK -> AppError.Network
        AuthMessage.TOO_MANY_REQUESTS -> AppError.TooManyRequests
        AuthMessage.SERVER -> AppError.Server
        AuthMessage.STORAGE -> AppError.Storage
        AuthMessage.VALIDATION -> AppError.Validation(emptyMap())
    }
    return ErrorMessages.forError(error, debug, baseUrl)
}
