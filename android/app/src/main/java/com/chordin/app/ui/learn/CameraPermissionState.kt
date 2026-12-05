package com.chordin.app.ui.learn

/** Status izin kamera. Android tidak membedakan "belum ditanya" dan "ditolak permanen" tanpa riwayat permintaan. */
enum class CameraPermissionState {
    Granted,
    NotRequested,
    Denied,
    PermanentlyDenied,
    ;

    companion object {
        fun from(granted: Boolean, requestedBefore: Boolean, shouldShowRationale: Boolean): CameraPermissionState = when {
            granted -> Granted
            !requestedBefore -> NotRequested
            shouldShowRationale -> Denied
            else -> PermanentlyDenied
        }
    }
}
