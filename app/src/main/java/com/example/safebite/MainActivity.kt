package com.example.safebite

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.compose.rememberNavController
import com.example.safebite.data.auth.AuthRepository
import com.example.safebite.model.UserProfile
import com.example.safebite.nav.AppNavigation
import com.example.safebite.notification.cleaning.CleaningTaskNotificationScheduler
import com.example.safebite.notification.NotificationHelper
import com.example.safebite.notification.foodstorage.FoodStorageNotificationScheduler
import com.example.safebite.ui.components.LocalMessenger
import com.example.safebite.ui.components.Messenger
import com.example.safebite.ui.screen.login.LoginScreen
import com.example.safebite.ui.screen.profile.ChangePasswordScreen
import com.example.safebite.ui.screen.splash.SplashScreen
import com.example.safebite.ui.theme.SafeBiteTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var notificationTaskId by mutableStateOf<String?>(null)
    private var notificationFoodId by mutableStateOf<String?>(null)
    private val notificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            if (isGranted) {
                // Notification permission granted
            } else {
                // Notification permission denied
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        notificationTaskId = intent?.getStringExtra("notification_task_id")
        notificationFoodId = intent?.getStringExtra("notification_food_id")
        NotificationHelper.createNotificationChannel(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            val permissionGranted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            val prefs = getSharedPreferences(
                "SafeBiteNotificationPrefs",
                MODE_PRIVATE
            )

            val alreadyRequested = prefs.getBoolean(
                "notification_permission_requested",
                false
            )

            if (!permissionGranted && !alreadyRequested) {

                prefs.edit()
                    .putBoolean("notification_permission_requested", true)
                    .apply()

                notificationPermissionLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS
                )
            }
        }
        enableEdgeToEdge()
        setContent {
            SafeBiteTheme {
                val repo = remember { AuthRepository() }
                val scope = rememberCoroutineScope()
                var showSplash by remember { mutableStateOf(true) }
                var profile by remember { mutableStateOf<UserProfile?>(null) }

                val logout: () -> Unit = {
                    scope.launch {

                        val user = profile

                        try {
                            // Stop background notification sync
                            user?.let {

                                CleaningTaskNotificationScheduler.stop(
                                    context = this@MainActivity,
                                    userId = it.id
                                )

                                FoodStorageNotificationScheduler.stop(
                                    context = this@MainActivity,
                                    userId = it.id
                                )
                            }

                            // Sign out from Supabase
                            repo.logout()

                        } catch (e: Exception) {
                            android.util.Log.e(
                                "MainActivity",
                                "Logout failed",
                                e
                            )

                        } finally {
                            // Clear local login state
                            profile = null

                            // Do not show Splash Screen again
                            showSplash = false

                            // Clear notification navigation states
                            notificationTaskId = null
                            notificationFoodId = null
                        }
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
                        LaunchedEffect(current.id, current.role, current.status) {

                            if (current.status == "active") {

                                CleaningTaskNotificationScheduler.start(
                                    context = this@MainActivity,
                                    userId = current.id,
                                    userRole = current.role
                                )

                            } else {

                                CleaningTaskNotificationScheduler.stop(
                                    context = this@MainActivity,
                                    userId = current.id
                                )
                            }
                        }
                        LaunchedEffect(current.id, current.role, current.status) {

                            if (current.status == "active") {

                                lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {

                                    while (true) {

                                        // Check cleaning tasks immediately
                                        CleaningTaskNotificationScheduler.syncNow(
                                            context = this@MainActivity,
                                            userId = current.id,
                                            userRole = current.role
                                        )

                                        // Check again after 1 minute
                                        delay(60_000)
                                    }
                                }
                            }
                        }

                        LaunchedEffect(current.id, current.role, current.status) {
                            if (current.status == "active" && current.role == "staff") {
                                FoodStorageNotificationScheduler.start(
                                    context = this@MainActivity,
                                    userId = current.id,
                                    userRole = current.role
                                )
                            } else {
                                FoodStorageNotificationScheduler.stop(
                                    context = this@MainActivity,
                                    userId = current.id
                                )
                            }
                        }

                        // key() gives a fresh navigation stack for each logged-in user
                        key(current.id) {
                            AppNavigation(
                                navController = rememberNavController(),
                                user = current,
                                onLogout = logout,

                                notificationTaskId = notificationTaskId,
                                onNotificationTaskNavigated = {
                                    notificationTaskId = null
                                },

                                notificationFoodId = notificationFoodId,
                                onNotificationFoodNavigated = {
                                    notificationFoodId = null
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)

        notificationTaskId =
            intent.getStringExtra("notification_task_id")

        notificationFoodId =
            intent.getStringExtra("notification_food_id")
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