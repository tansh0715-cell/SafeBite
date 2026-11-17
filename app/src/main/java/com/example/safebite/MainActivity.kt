package com.example.safebite

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.compose.rememberNavController
import com.example.safebite.data.auth.AuthRepository
import com.example.safebite.data.auth.UserProfile
import com.example.safebite.nav.AppNavigation
import com.example.safebite.ui.components.LocalMessenger
import com.example.safebite.ui.components.Messenger
import com.example.safebite.ui.screen.CleaningTaskScreen
import com.example.safebite.ui.screen.login.LoginScreen
import com.example.safebite.ui.screen.profile.ChangePasswordScreen
import com.example.safebite.ui.screen.splash.SplashScreen
import com.example.safebite.ui.theme.SafeBiteTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SafeBiteTheme {
                val repo = remember { AuthRepository() }
                val scope = rememberCoroutineScope()
                var showSplash by remember { mutableStateOf(true) }
                var profile by remember { mutableStateOf<UserProfile?>(null) }

                val logout: () -> Unit = {
                    scope.launch {
                        repo.logout()
                        profile = null
                    }
                }

                LaunchedEffect(Unit) {
                    profile = repo.loadCurrentProfile()
                    delay(1500)
                    showSplash = false
                }

                val current = profile
                when {
                    showSplash -> SplashScreen()
                    current == null -> LoginScreen(onLoginSuccess = { profile = it })
                    current.mustChangePassword -> FirstLoginPassword(
                        user = current,
                        onDone = { profile = current.copy(mustChangePassword = false) },
                        onLogout = logout
                    )
                    else -> {
                        // key() gives a fresh navigation stack for each logged-in user
                        key(current.id) {
                            AppNavigation(
                                navController = rememberNavController(),
                                user = current,
                                onLogout = logout
                            )
                        }
                    }
                }
            }
        }
    }
}

/** First login: the user must replace the default password (IC number). */
@Composable
private fun FirstLoginPassword(user: UserProfile, onDone: () -> Unit, onLogout: () -> Unit) {
    val host = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val messenger = remember { Messenger(scope, host) }
    CompositionLocalProvider(LocalMessenger provides messenger) {
        Box(Modifier.fillMaxSize().systemBarsPadding()) {
            ChangePasswordScreen(user = user, forced = true, onDone = onDone, onLogout = onLogout)
            SnackbarHost(host, Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Preview(showBackground = true)
@Composable
fun Preview() {
    SafeBiteTheme {
        CleaningTaskScreen()
    }
}