package com.chordin.app.ui.subscribe

/** Copy pesan gagal di layar Subscribe. */
fun subscribeMessageText(message: SubscribeMessage): String = when (message) {
    SubscribeMessage.NETWORK -> "Tidak bisa terhubung ke server. Cek koneksimu, lalu coba lagi."
    SubscribeMessage.UNAVAILABLE -> "Langganan belum tersedia saat ini."
    SubscribeMessage.SERVER -> "Server sedang bermasalah. Coba lagi sebentar."
}

enum class BenefitKind { ORIGINAL_CHORDS, NGULIK, TABLATURE, SONG_REQUEST }

data class SubscribeBenefit(val kind: BenefitKind, val title: String, val text: String, val comingSoon: Boolean)

/** Benefit ChordIn Plus (PRD F5). Hanya chord original yang sudah ada di P0; sisanya ditandai "Segera". */
val SubscribeBenefits = listOf(
    SubscribeBenefit(BenefitKind.ORIGINAL_CHORDS, "Chord original", "Lagu premium dengan chord persis seperti rekamannya, langsung latihan pakai kamera.", comingSoon = false),
    SubscribeBenefit(BenefitKind.NGULIK, "Ngulik chord", "Ganti chord di lagu sesuai versimu, lalu simpan di akunmu.", comingSoon = true),
    SubscribeBenefit(BenefitKind.TABLATURE, "Tablatur", "Lihat petikan melodi lagu selain chord-nya.", comingSoon = true),
    SubscribeBenefit(BenefitKind.SONG_REQUEST, "Request Lagu", "Minta lagu yang belum ada di ChordIn.", comingSoon = true),
)
