package com.chordin.app.ui.nav

import java.net.URLEncoder

/** Aturan navigasi Subscribe (PRD F5) dan navbar Free/Premium (DESIGN.md #4). */
object NavGate {
    fun showSubscribeEntry(isPremium: Boolean): Boolean = !isPremium

    /** [origin] adalah rute asal; dipakai untuk kembali setelah berlangganan bila back stack kosong. */
    fun subscribeRoute(isPremium: Boolean, origin: String): String =
        if (isPremium) Routes.HOME else "${Routes.SUBSCRIBE}?${Routes.ARG_ORIGIN}=${URLEncoder.encode(origin, Charsets.UTF_8.name())}"

    /** Free: 5 tab. Premium: tab Plus hilang. */
    fun tabs(isPremium: Boolean): List<Tab> = Tab.entries.filter { it != Tab.PLUS || showSubscribeEntry(isPremium) }

    /** Lebar tab dalam slot; Profile premium mengisi dua slot agar pick Belajar tetap di tengah. */
    fun slots(tab: Tab, isPremium: Boolean): Int = if (isPremium && tab == Tab.PROFILE) 2 else 1

    /** Tab aktif untuk pola rute tujuan saat ini; null untuk layar tanpa navbar (kamera, detail). */
    fun tabFor(routePattern: String?): Tab? = Tab.entries.firstOrNull { it.route == routePattern }
}
