package com.chordin.app.ui.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.chordin.app.ui.components.AppIcons
import com.chordin.app.ui.components.BodyText
import com.chordin.app.ui.components.EmptyCard
import com.chordin.app.ui.components.SquareButton
import com.chordin.app.ui.components.ScreenTitle
import com.chordin.app.ui.components.SquareTile
import com.chordin.app.ui.theme.AppColors
import com.chordin.app.ui.theme.sticker

/**
 * Isi sementara tab yang layarnya dibuat di task berikutnya (Home: Task 17, Library: Task 18,
 * Belajar: Task 19-20), supaya shell navigasi bisa diuji utuh.
 */
@Composable
fun ComingSoonTab(tab: Tab, title: String, message: String, isPremium: Boolean, onTab: (Tab) -> Unit) {
    TabScaffold(tab, isPremium, onTab) {
        val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        Column(
            Modifier.fillMaxSize().statusBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = BottomBarSpace + navBar),
        ) {
            ScreenTitle(title)
            Spacer(Modifier.height(28.dp))
            Column(
                Modifier.fillMaxWidth()
                    .sticker(RoundedCornerShape(24.dp), AppColors.Surface, borderColor = AppColors.Line, borderWidth = 2.dp)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SquareTile(size = 64.dp, color = AppColors.PurpleSoft) {
                    Icon(AppIcons.Note, null, Modifier.size(30.dp), tint = AppColors.Purple)
                }
                Spacer(Modifier.height(14.dp))
                BodyText(message, Modifier.fillMaxWidth())
            }
        }
    }
}

/** Isi sementara rute latihan sampai layar kamera Task 20. */
@Composable
fun LearnPlaceholder(onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(AppColors.Background).statusBarsPadding().padding(24.dp),
    ) {
        SquareButton(AppIcons.Back, "Kembali", onBack)
        Spacer(Modifier.height(24.dp))
        ScreenTitle("Belajar")
        Spacer(Modifier.height(20.dp))
        EmptyCard("Latihan dengan kamera segera hadir di sini.")
    }
}
