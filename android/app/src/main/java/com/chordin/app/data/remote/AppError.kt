package com.chordin.app.data.remote

/** Kegagalan API yang dipahami UI. Dipetakan dari kode error di amplop `{message, code, errors}`. */
sealed interface AppError {
    data object Unauthenticated : AppError
    data object InvalidCredentials : AppError
    data object PremiumRequired : AppError
    data object NotFound : AppError
    data object TooManyRequests : AppError
    data object Network : AppError
    data object Server : AppError

    /** Token dari server tidak bisa disimpan terenkripsi di perangkat (Keystore gagal). */
    data object Storage : AppError
    data class Validation(val fields: Map<String, List<String>>) : AppError
}
