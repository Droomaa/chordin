package com.chordin.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chordin.app.data.repo.StartDestination
import com.chordin.app.ui.auth.AuthRoute
import com.chordin.app.ui.splash.SplashScreen
import com.chordin.app.ui.splash.SplashUiState
import com.chordin.app.ui.splash.SplashViewModel
import com.chordin.app.ui.theme.AppColors
import com.chordin.app.ui.theme.ChordInTheme
import com.chordin.app.ui.theme.textStyle
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ChordInTheme {
                StartHost()
            }
        }
    }
}

/**
 * Host sementara Task 15: Splash → Masuk/Daftar → penanda "sudah masuk".
 * TODO(Task 16): ganti dengan AppNavHost (rute home/library/profile dan kolektor SessionManager.events).
 */
@Composable
private fun StartHost() {
    val splash: SplashViewModel = hiltViewModel()
    val state by splash.state.collectAsStateWithLifecycle()
    var signedInName by rememberSaveable { mutableStateOf<String?>(null) }

    val current = state
    when {
        signedInName != null -> SignedInPlaceholder(signedInName)
        current is SplashUiState.Loading -> SplashScreen(showRetry = false, onRetry = {})
        current is SplashUiState.Ready && current.destination == StartDestination.Retry ->
            SplashScreen(showRetry = true, onRetry = splash::retry)
        current is SplashUiState.Ready && current.destination == StartDestination.Home -> SignedInPlaceholder(null)
        else -> AuthRoute(onLoggedIn = { signedInName = it.name })
    }
}

@Composable
private fun SignedInPlaceholder(name: String?) {
    Box(Modifier.fillMaxSize().background(AppColors.Background).padding(24.dp), contentAlignment = Alignment.Center) {
        Text(
            if (name != null) "Halo, $name. Home menyusul di Task 16-17." else "Sudah masuk. Home menyusul di Task 16-17.",
            style = textStyle(18, FontWeight.Bold),
        )
    }
}
