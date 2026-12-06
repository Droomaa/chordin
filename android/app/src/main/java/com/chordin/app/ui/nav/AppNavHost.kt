package com.chordin.app.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.chordin.app.BuildConfig
import com.chordin.app.data.repo.StartDestination
import com.chordin.app.ui.auth.AuthRoute
import com.chordin.app.ui.home.HomeRoute
import com.chordin.app.ui.learn.LearnHubRoute
import com.chordin.app.ui.learn.LearnRoute
import com.chordin.app.ui.library.ChordDetailRoute
import com.chordin.app.ui.library.LibraryRoute
import com.chordin.app.ui.profile.ProfileRoute
import com.chordin.app.ui.song.SongSheetRoute
import com.chordin.app.ui.splash.SplashScreen
import com.chordin.app.ui.splash.SplashUiState
import com.chordin.app.ui.splash.SplashViewModel
import com.chordin.app.ui.subscribe.SubscribeRoute

/**
 * Shell navigasi: Splash menentukan tujuan awal (Home, Login, atau Retry), tab dengan navbar, dan
 * kembali ke Login dengan back stack bersih saat sesi berakhir (401 di mana pun atau Log Out).
 */
@Composable
fun AppNavHost(app: AppViewModel, navController: NavHostController = rememberNavController()) {
    val isPremium by app.isPremium.collectAsStateWithLifecycle()
    val premium by rememberUpdatedState(isPremium)
    val openTab: (Tab) -> Unit = { navController.openTab(it, premium) }
    val toLogin: () -> Unit = { navController.resetTo(Routes.LOGIN) }

    LaunchedEffect(app) { app.loggedOut.collect { toLogin() } }

    NavHost(navController, startDestination = Routes.SPLASH) {
        composable(Routes.SPLASH) {
            val splash: SplashViewModel = hiltViewModel()
            val state by splash.state.collectAsStateWithLifecycle()
            val current = state
            LaunchedEffect(current) {
                if (current is SplashUiState.Ready) {
                    when (current.destination) {
                        StartDestination.Home -> navController.resetTo(Routes.HOME)
                        StartDestination.Login -> navController.resetTo(Routes.LOGIN)
                        StartDestination.Retry -> Unit
                    }
                }
            }
            val retry = current is SplashUiState.Ready && current.destination == StartDestination.Retry
            SplashScreen(
                showRetry = retry,
                onRetry = splash::retry,
                debugBaseUrl = if (BuildConfig.DEBUG) BuildConfig.API_BASE_URL else null,
            )
        }
        composable(Routes.LOGIN) {
            AuthRoute(onLoggedIn = { navController.resetTo(Routes.HOME) })
        }
        composable(Routes.HOME) {
            HomeRoute(onTab = openTab, onOpen = { route -> navController.navigate(route) { launchSingleTop = true } })
        }
        composable(Routes.LIBRARY) {
            LibraryRoute(isPremium, onTab = openTab, onChord = { navController.navigate(Routes.chordDetail(it)) { launchSingleTop = true } })
        }
        composable(Routes.CHORD_DETAIL, arguments = listOf(navArgument(Routes.ARG_SLUG) { type = NavType.StringType })) {
            ChordDetailRoute(
                onBack = { navController.popBackStack() },
                onPractice = { navController.navigate(Routes.learnChord(it)) { launchSingleTop = true } },
            )
        }
        composable(Routes.LEARN) {
            LearnHubRoute(
                isPremium = isPremium,
                onTab = openTab,
                onChord = { navController.navigate(Routes.learnChord(it)) { launchSingleTop = true } },
                onSong = { navController.navigate(Routes.learnSong(it)) { launchSingleTop = true } },
                onLocked = { navController.openSubscribe(premium, origin = Routes.LEARN) },
            )
        }
        // Layar kamera tanpa navbar (DESIGN.md #6); 403 PREMIUM_REQUIRED membuka Subscribe (PRD).
        composable(Routes.LEARN_SONG, arguments = listOf(navArgument(Routes.ARG_ID) { type = NavType.LongType })) {
            LearnRoute(onBack = { navController.popBackStack() }, onSubscribe = { navController.openSubscribeAfterRejection() })
        }
        composable(Routes.LEARN_CHORD, arguments = listOf(navArgument(Routes.ARG_SLUG) { type = NavType.StringType })) {
            LearnRoute(onBack = { navController.popBackStack() }, onSubscribe = { navController.openSubscribeAfterRejection() })
        }
        // Lembar lirik tanpa navbar seperti layar detail; event Subscribe hanya muncul untuk user non-premium.
        composable(Routes.SONG_SHEET, arguments = listOf(navArgument(Routes.ARG_ID) { type = NavType.LongType })) {
            SongSheetRoute(
                onBack = { navController.popBackStack() },
                onSubscribe = { navController.openSubscribeAfterRejection() },
                onPractice = { navController.navigate(Routes.learnSong(it)) { launchSingleTop = true } },
            )
        }
        composable(Routes.PROFILE) {
            ProfileRoute(
                onTab = openTab,
                onUpgrade = { navController.openSubscribe(premium, origin = Routes.PROFILE) },
                onLoggedOut = toLogin,
            )
        }
        composable(
            Routes.SUBSCRIBE_PATTERN,
            arguments = listOf(navArgument(Routes.ARG_ORIGIN) { type = NavType.StringType; defaultValue = Routes.HOME }),
        ) { entry ->
            val origin = entry.arguments?.getString(Routes.ARG_ORIGIN) ?: Routes.HOME
            val leave: () -> Unit = { navController.replaceSubscribeWith(origin) }
            SubscribeRoute(
                onTab = openTab,
                onBack = { if (!navController.popBackStack()) leave() },
                onDone = leave,
                onRedirectHome = { navController.replaceSubscribeWith(Routes.HOME) },
            )
        }
    }
}

/** Pindah tab: satu salinan per tab, state tab disimpan, back dari tab mana pun kembali ke Home. */
private fun NavHostController.openTab(tab: Tab, isPremium: Boolean) {
    if (tab == Tab.PLUS) {
        val origin = NavGate.tabFor(currentDestination?.route)?.takeIf { it != Tab.PLUS }?.route ?: Routes.HOME
        openSubscribe(isPremium, origin)
        return
    }
    navigate(tab.route) {
        popUpTo(Routes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private fun NavHostController.openSubscribe(isPremium: Boolean, origin: String) {
    navigate(NavGate.subscribeRoute(isPremium, origin)) {
        popUpTo(Routes.HOME)
        launchSingleTop = true
    }
}

/**
 * Layar Belajar dan lembar lirik hanya meminta Subscribe setelah server menolak dengan 403 PREMIUM_REQUIRED
 * atau saat user Free mengetuk chord, jadi user pasti bukan premium walaupun state navbar belum diperbarui.
 */
private fun NavHostController.openSubscribeAfterRejection() = openSubscribe(isPremium = false, origin = Routes.HOME)

/** Keluar dari Subscribe ke [route] tanpa menyisakan Subscribe di back stack. */
private fun NavHostController.replaceSubscribeWith(route: String) {
    navigate(route) {
        popUpTo(Routes.SUBSCRIBE_PATTERN) { inclusive = true }
        launchSingleTop = true
    }
}

/** Buka [route] sebagai satu-satunya layar di back stack (setelah Splash, login, atau logout). */
private fun NavHostController.resetTo(route: String) {
    navigate(route) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}
