package com.chordin.app.ui.common

import com.chordin.app.data.remote.AppError

/**
 * Satu sumber copy pesan error API (PRD bagian penanganan error). [AppError.Validation] biasanya
 * ditampilkan per field; teks di sini hanya cadangan bila tidak ada field yang cocok.
 */
object ErrorMessages {
    const val NETWORK = "Tidak bisa terhubung ke server. Cek koneksimu, lalu coba lagi."
    const val SERVER = "Server sedang bermasalah. Coba lagi sebentar."
    const val TOO_MANY_REQUESTS = "Terlalu banyak percobaan, coba lagi sebentar."
    const val PREMIUM_REQUIRED = "Konten ini khusus pengguna ChordIn Plus."
    const val UNAUTHENTICATED = "Sesimu sudah berakhir. Silakan masuk lagi."
    const val INVALID_CREDENTIALS = "Email atau password salah. Cek lagi, lalu coba masuk."
    const val NOT_FOUND = "Konten yang kamu cari tidak ditemukan."
    const val STORAGE = "Sesi tidak bisa disimpan di perangkat ini. Coba lagi."
    const val VALIDATION = "Periksa lagi isianmu."

    /** Pada build debug, pesan koneksi ditutup dengan base URL agar salah alamat server mudah terlihat. */
    fun forError(error: AppError, debug: Boolean, baseUrl: String): String = when (error) {
        AppError.Network -> if (debug) "$NETWORK\nServer: $baseUrl" else NETWORK
        AppError.Server -> SERVER
        AppError.TooManyRequests -> TOO_MANY_REQUESTS
        AppError.PremiumRequired -> PREMIUM_REQUIRED
        AppError.Unauthenticated -> UNAUTHENTICATED
        AppError.InvalidCredentials -> INVALID_CREDENTIALS
        AppError.NotFound -> NOT_FOUND
        AppError.Storage -> STORAGE
        is AppError.Validation -> VALIDATION
    }
}
