package com.example.safebite

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.compose.rememberNavController
import com.example.safebite.data.auth.AuthRepository
import com.example.safebite.data.auth.UserProfile
import com.example.safebite.nav.AppNavigation
import com.example.safebite.ui.screen.CleaningTaskScreen
import com.example.safebite.ui.screen.login.LoginScreen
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

                LaunchedEffect(Unit) {
                    profile = repo.loadCurrentProfile()
                    delay(1500)
                    showSplash = false
                }

                if (showSplash) {
                    SplashScreen()
                } else {
                    val current = profile
                    if (current == null) {
                        LoginScreen(onLoginSuccess = { profile = it })
                    } else {
                        Box(Modifier.fillMaxSize()) {
                            val navController = rememberNavController()
                            AppNavigation(
                                navController = navController,
                                userRole = current.toUserRole()
                            )
                            // TEMPORARY logout button for testing, delete later
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        repo.logout()
                                        profile = null
                                    }
                                },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .statusBarsPadding()
                            ) { Text("Logout") }
                        }
                    }
                }
            }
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