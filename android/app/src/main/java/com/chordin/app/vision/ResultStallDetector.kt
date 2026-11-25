package com.chordin.app.vision

import java.util.concurrent.atomic.AtomicInteger

/**
 * Mendeteksi pipeline yang berhenti menghasilkan hasil tanpa melapor error (mis. delegate GPU yang
 * gagal saat inferensi). [onSubmitted] dan [onResult] boleh dipanggil dari thread berbeda.
 */
class ResultStallDetector(private val maxPending: Int) {

    init {
        require(maxPending >= 1) { "maxPending must be >= 1, was $maxPending" }
    }

    private val pending = AtomicInteger(0)

    /** True bila sudah lebih dari [maxPending] pengiriman berturut-turut tanpa hasil. */
    fun onSubmitted(): Boolean = pending.incrementAndGet() > maxPending

    fun onResult() = pending.set(0)

    fun reset() = pending.set(0)
}
