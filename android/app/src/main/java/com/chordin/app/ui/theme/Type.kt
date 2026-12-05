package com.chordin.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.chordin.app.R

/** Inter 4.001 (SIL OFL 1.1), dibundel di res/font (DESIGN.md keputusan #1). */
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold),
)

/** Gaya teks ringkas: ukuran dan tinggi baris dalam sp. */
@Composable
fun textStyle(
    size: Int,
    weight: FontWeight = FontWeight.Normal,
    color: Color = AppColors.Ink,
    lineHeight: Int = size + 5,
) = TextStyle(
    fontFamily = Inter,
    fontSize = size.sp,
    fontWeight = weight,
    color = color,
    lineHeight = lineHeight.sp,
    // cv08: "I" kapital berkait, supaya "ChordIn" tidak terbaca "Chordln".
    fontFeatureSettings = "cv08",
)

private val Base = Typography()

/** Typography Material dengan Inter, untuk komponen Material yang dipakai langsung. */
val Typography = Typography(
    displayLarge = Base.displayLarge.copy(fontFamily = Inter),
    displayMedium = Base.displayMedium.copy(fontFamily = Inter),
    displaySmall = Base.displaySmall.copy(fontFamily = Inter),
    headlineLarge = Base.headlineLarge.copy(fontFamily = Inter),
    headlineMedium = Base.headlineMedium.copy(fontFamily = Inter),
    headlineSmall = Base.headlineSmall.copy(fontFamily = Inter),
    titleLarge = Base.titleLarge.copy(fontFamily = Inter),
    titleMedium = Base.titleMedium.copy(fontFamily = Inter),
    titleSmall = Base.titleSmall.copy(fontFamily = Inter),
    bodyLarge = Base.bodyLarge.copy(fontFamily = Inter),
    bodyMedium = Base.bodyMedium.copy(fontFamily = Inter),
    bodySmall = Base.bodySmall.copy(fontFamily = Inter),
    labelLarge = Base.labelLarge.copy(fontFamily = Inter),
    labelMedium = Base.labelMedium.copy(fontFamily = Inter),
    labelSmall = Base.labelSmall.copy(fontFamily = Inter),
)
