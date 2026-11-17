package com.example.safebite.ui.screen.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.safebite.R
import com.example.safebite.data.auth.AuthRepository
import com.example.safebite.data.auth.UserProfile
import com.example.safebite.ui.components.*
import com.example.safebite.ui.theme.*
import io.github.jan.supabase.exceptions.HttpRequestException
import kotlinx.coroutines.launch

class ChangePasswordViewModel : ViewModel() {
    private val repo = AuthRepository()

    var current by mutableStateOf("")
    var newPassword by mutableStateOf("")
    var confirm by mutableStateOf("")

    var currentError by mutableStateOf<String?>(null)
    var newError by mutableStateOf<String?>(null)
    var confirmError by mutableStateOf<String?>(null)
    var isSaving by mutableStateOf(false)

    fun validate(forced: Boolean, ic: String?): Boolean {
        currentError = if (!forced && current.isBlank()) "Current password is required" else null
        newError = when {
            newPassword.length < 8 -> "At least 8 characters"
            !newPassword.any { it.isLetter() } || !newPassword.any { it.isDigit() } -> "Use both letters and numbers"
            newPassword == ic -> "Cannot be the same as your IC number"
            !forced && newPassword == current -> "Must be different from your current password"
            else -> null
        }
        confirmError = if (confirm != newPassword) "Passwords do not match" else null
        return listOf(currentError, newError, confirmError).all { it == null }
    }

    fun save(user: UserProfile, forced: Boolean, onDone: () -> Unit, onMessage: (String) -> Unit) {
        viewModelScope.launch {
            isSaving = true
            try {
                if (forced) repo.setFirstPassword(user.id, newPassword)
                else repo.changePassword(user.email ?: "", current, newPassword)
                onMessage("Password changed")
                onDone()
            } catch (e: IllegalArgumentException) {
                currentError = e.message
            } catch (e: HttpRequestException) {
                onMessage("No internet connection")
            } catch (e: Exception) {
                onMessage("Could not change the password: ${e.message ?: "unknown error"}")
            }
            isSaving = false
        }
    }
}

/**
 * forced = true is the first-login page (no back button, no current password).
 * forced = false is opened from My Profile.
 */
@Composable
fun ChangePasswordScreen(
    user: UserProfile,
    forced: Boolean,
    onDone: () -> Unit,
    onBack: () -> Unit = {},
    onLogout: () -> Unit = {},
    vm: ChangePasswordViewModel = viewModel()
) {
    val messenger = LocalMessenger.current

    Column(Modifier.fillMaxSize().background(BackgroundLight)) {
        if (!forced) SubScreenTopBar("Change password", onBack = onBack)

        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (forced) {
                Spacer(Modifier.height(24.dp))
                Image(painterResource(R.drawable.logo_only_safebite), contentDescription = "SafeBite logo", modifier = Modifier.height(72.dp))
                Text("Set a new password", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                NoteBox("This is your first login. Please replace the default password before using the app.")
            }

            if (!forced) {
                FormField("Current password", vm.current, { vm.current = it; vm.currentError = null },
                    required = true, error = vm.currentError, isPassword = true)
            }
            FormField("New password", vm.newPassword, { vm.newPassword = it; vm.newError = null },
                required = true, hint = "At least 8 characters, with letters and numbers",
                error = vm.newError, isPassword = true)
            FormField("Confirm new password", vm.confirm, { vm.confirm = it; vm.confirmError = null },
                required = true, error = vm.confirmError, isPassword = true)

            Spacer(Modifier.height(4.dp))
            PrimaryButton(
                "Save password",
                onClick = { if (vm.validate(forced, user.icNumber)) vm.save(user, forced, onDone, messenger::show) },
                loading = vm.isSaving
            )
            if (forced) TextButton(onClick = onLogout) { Text("Log out") }
        }
    }
}
