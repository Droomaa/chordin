package com.chordin.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Warna yang berubah antara tema terang dan gelap (diport dari design system tim frontend). */
@Immutable
data class AppPalette(
    val background: Color,
    val surface: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val purpleSoft: Color,
    val redSoft: Color,
    val mint: Color,
)

/** Mode terang memakai token DESIGN.md. */
val LightPalette = AppPalette(
    background = ChordInColors.Bg,
    surface = ChordInColors.Surface,
    ink = ChordInColors.Ink,
    muted = ChordInColors.Muted,
    line = ChordInColors.Line,
    purpleSoft = ChordInColors.Lilac,
    redSoft = ChordInColors.RedContainer,
    mint = ChordInColors.MintContainer,
)

/** Mode gelap tidak didesain di Figma (DESIGN.md #5); nilai dari kode tim frontend. */
val DarkPalette = AppPalette(
    background = Color(0xFF131022),
    surface = Color(0xFF211C38),
    ink = Color(0xFFF4F1FF),
    muted = Color(0xFFA9A4C2),
    line = Color(0xFF3B3557),
    purpleSoft = Color(0xFF2C2450),
    redSoft = Color(0xFF3A2028),
    mint = Color(0xFF1C3A2C),
)

val LocalAppPalette = staticCompositionLocalOf { LightPalette }

/**
 * Warna untuk composable. Warna aksen tetap di kedua tema; permukaan, teks, dan garis mengikuti
 * [LocalAppPalette]. Nama mengikuti kode tim frontend agar layar mereka mudah diport.
 */
object AppColors {
    val Background: Color @Composable get() = LocalAppPalette.current.background
    val Surface: Color @Composable get() = LocalAppPalette.current.surface
    val Ink: Color @Composable get() = LocalAppPalette.current.ink
    val Muted: Color @Composable get() = LocalAppPalette.current.muted
    val Line: Color @Composable get() = LocalAppPalette.current.line
    val PurpleSoft: Color @Composable get() = LocalAppPalette.current.purpleSoft
    val RedSoft: Color @Composable get() = LocalAppPalette.current.redSoft
    val Mint: Color @Composable get() = LocalAppPalette.current.mint

    val Purple = ChordInColors.Violet
    val Yellow = ChordInColors.Lemon
    val Orange = ChordInColors.Gold
    val Pink = ChordInColors.Pink
    val Blue = ChordInColors.Sky
    val Green = ChordInColors.Mint
    val Red = ChordInColors.Red
    val Night = ChordInColors.CameraBg

    /** Teks/ikon di atas aksen terang (lemon, pink, mint). */
    val OnAccent = ChordInColors.Ink

    /** Hard shadow stiker; tetap gelap di kedua tema. */
    val Shadow = ChordInColors.Ink

    /** Teks/ikon di atas violet, merah, atau kamera. */
    val White = ChordInColors.Surface
}
