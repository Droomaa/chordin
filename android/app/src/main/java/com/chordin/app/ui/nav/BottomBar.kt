package com.chordin.app.ui.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chordin.app.ui.components.AppIcons
import com.chordin.app.ui.components.PickShape
import com.chordin.app.ui.theme.AppColors
import com.chordin.app.ui.theme.sticker
import com.chordin.app.ui.theme.textStyle

/** Ruang kosong di bawah konten tab supaya tidak tertutup navbar. */
val BottomBarSpace = 128.dp

private val BarHeight = 68.dp
private val BarTop = 44.dp

private val Tab.icon: ImageVector
    get() = when (this) {
        Tab.HOME -> AppIcons.Home
        Tab.LIBRARY -> AppIcons.Library
        Tab.LEARN -> AppIcons.Note
        Tab.PLUS -> AppIcons.Crown
        Tab.PROFILE -> AppIcons.Person
    }

/** Layar tab: konten penuh dengan navbar mengambang di bawah. */
@Composable
fun TabScaffold(
    active: Tab,
    isPremium: Boolean,
    onSelect: (Tab) -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize().background(AppColors.Background)) {
        content()
        BottomBar(active, isPremium, onSelect, Modifier.align(Alignment.BottomCenter))
    }
}

/**
 * Navbar DESIGN.md `BottomNav`: bar 68dp, inset 16, radius 24, stroke 2, shadow md. Tab aktif jadi stiker
 * violet 50×50 yang naik 22dp; pick Belajar 68×72 naik 36dp (aktif: lemon, naik 44dp).
 */
@Composable
fun BottomBar(active: Tab, isPremium: Boolean, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
            .fillMaxWidth()
            .height(BarTop + BarHeight),
    ) {
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(BarHeight)
                .sticker(RoundedCornerShape(24.dp), AppColors.Surface, shadow = 4.dp, borderWidth = 2.dp),
        )
        Row(Modifier.fillMaxSize().selectableGroup()) {
            NavGate.tabs(isPremium).forEach { tab ->
                BottomItem(
                    tab = tab,
                    selected = tab == active,
                    onClick = { onSelect(tab) },
                    modifier = Modifier.weight(NavGate.slots(tab, isPremium).toFloat()).fillMaxHeight(),
                )
            }
        }
    }
}

@Composable
private fun BottomItem(tab: Tab, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Box(modifier.selectable(selected = selected, onClick = onClick, role = Role.Tab)) {
        when {
            tab == Tab.LEARN -> Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (selected) 0.dp else 8.dp)
                    .size(width = 68.dp, height = 72.dp)
                    .sticker(PickShape, if (selected) AppColors.Yellow else AppColors.Purple, shadow = 4.dp, borderWidth = 2.dp),
            ) {
                Icon(
                    tab.icon,
                    contentDescription = null,
                    tint = if (selected) AppColors.OnAccent else AppColors.White,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 16.dp).size(28.dp),
                )
            }
            selected -> Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = BarTop - 22.dp)
                    .size(50.dp)
                    .sticker(RoundedCornerShape(17.dp), AppColors.Purple, shadow = 3.dp, borderWidth = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(tab.icon, null, Modifier.size(26.dp), tint = AppColors.White)
            }
            else -> Icon(
                tab.icon,
                contentDescription = null,
                tint = AppColors.Muted,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = BarTop + 12.dp).size(24.dp),
            )
        }
        Text(
            tab.label,
            style = textStyle(
                size = 11,
                weight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) AppColors.Ink else AppColors.Muted,
                lineHeight = 14,
            ),
            maxLines = 1,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp),
        )
    }
}
