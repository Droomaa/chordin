package com.chordin.app.ui.subscribe

import com.chordin.app.data.remote.AppError
import com.chordin.app.ui.common.ErrorMessages

/** Copy pesan gagal di layar Subscribe; pesan koneksi dan server dari [ErrorMessages]. */
fun subscribeMessageText(message: SubscribeMessage, debug: Boolean = false, baseUrl: String = ""): String = when (message) {
    SubscribeMessage.NETWORK -> ErrorMessages.forError(AppError.Network, debug, baseUrl)
    SubscribeMessage.UNAVAILABLE -> "Langganan belum tersedia saat ini."
    SubscribeMessage.SERVER -> ErrorMessages.SERVER
}

enum class BenefitKind { ORIGINAL_CHORDS, NGULIK, TABLATURE, SONG_REQUEST }

data class SubscribeBenefit(val kind: BenefitKind, val title: String, val text: String, val comingSoon: Boolean)

/** Benefit ChordIn Plus (PRD F5). Chord original (P0) dan ngulik chord (P1 F8) sudah ada; sisanya ditandai "Segera". */
val SubscribeBenefits = listOf(
    SubscribeBenefit(BenefitKind.ORIGINAL_CHORDS, "Chord original", "Lagu premium dengan chord persis seperti rekamannya, langsung latihan pakai kamera.", comingSoon = false),
    SubscribeBenefit(BenefitKind.NGULIK, "Ngulik chord", "Ganti chord di lagu sesuai versimu, lalu simpan di akunmu.", comingSoon = false),
    SubscribeBenefit(BenefitKind.TABLATURE, "Tablatur", "Lihat petikan melodi lagu selain chord-nya.", comingSoon = true),
    SubscribeBenefit(BenefitKind.SONG_REQUEST, "Request Lagu", "Minta lagu yang belum ada di ChordIn.", comingSoon = true),
)
