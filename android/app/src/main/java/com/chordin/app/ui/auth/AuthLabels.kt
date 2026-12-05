package com.chordin.app.ui.auth

/** Copy pesan umum layar Masuk/Daftar. */
fun authMessageText(message: AuthMessage): String = when (message) {
    AuthMessage.INVALID_CREDENTIALS -> "Email atau password salah. Cek lagi, lalu coba masuk."
    AuthMessage.NETWORK -> "Tidak bisa terhubung ke server. Cek koneksimu, lalu coba lagi."
    AuthMessage.TOO_MANY_REQUESTS -> "Terlalu banyak percobaan, coba lagi sebentar."
    AuthMessage.SERVER -> "Server sedang bermasalah. Coba lagi sebentar."
    AuthMessage.STORAGE -> "Sesi tidak bisa disimpan di perangkat ini. Coba lagi."
    AuthMessage.VALIDATION -> "Periksa lagi isianmu."
}
