package com.example.safebite.ui.screen.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.safebite.data.auth.AuthRepository
import com.example.safebite.data.auth.UserProfile
import com.example.safebite.ui.components.*
import com.example.safebite.ui.theme.*
import kotlinx.coroutines.launch

class ProfileViewModel : ViewModel() {
    private val repo = AuthRepository()

    var profile by mutableStateOf<UserProfile?>(null)
    var isLoading by mutableStateOf(true)
    var isSaving by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    var editing by mutableStateOf(false)
    var name by mutableStateOf("")
    var phone by mutableStateOf("")
    var nameError by mutableStateOf<String?>(null)
    var phoneError by mutableStateOf<String?>(null)

    fun load() {
        viewModelScope.launch {
            isLoading = profile == null
            error = null
            try {
                profile = repo.loadProfile()
            } catch (e: Exception) {
                error = "Could not load your profile"
            }
            isLoading = false
        }
    }

    fun startEdit() {
        name = profile?.name ?: ""
        phone = profile?.phone ?: ""
        nameError = null
        phoneError = null
        editing = true
    }

    fun validate(): Boolean {
        nameError = if (name.isBlank()) "Full name is required" else null
        phoneError = when {
            phone.isBlank() -> "Phone number is required"
            !phone.matches(Regex("^0\\d{8,10}$")) -> "Enter a valid phone number, e.g. 0123456789"
            else -> null
        }
        return nameError == null && phoneError == null
    }

    fun save(onMessage: (String) -> Unit) {
        val id = profile?.id ?: return
        viewModelScope.launch {
            isSaving = true
            try {
                repo.updateOwnProfile(id, name.trim(), phone)
                profile = repo.loadProfile()
                editing = false
                onMessage("Profile updated")
            } catch (e: Exception) {
                onMessage("Could not save your profile")
            }
            isSaving = false
        }
    }
}

@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onChangePassword: () -> Unit,
    onLogout: () -> Unit,
    vm: ProfileViewModel = viewModel()
) {
    val messenger = LocalMessenger.current
    LaunchedEffect(Unit) { vm.load() }

    var confirmSave by remember { mutableStateOf(false) }
    var confirmLogout by remember { mutableStateOf(false) }

    val goBack: () -> Unit = {
        if (vm.editing) {
            vm.editing = false
        } else {
            onBack()
        }
    }
    BackHandler(onBack = goBack)

    Column(Modifier.fillMaxSize().background(BackgroundLight)) {
        SubScreenTopBar(if (vm.editing) "Edit my profile" else "My profile", onBack = goBack)

        when {
            vm.isLoading -> LoadingBox()
            vm.error != null -> ErrorBox(vm.error!!) { vm.load() }
            vm.profile != null -> {
                val p = vm.profile!!
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Avatar with initials
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(color = SecondaryBlue, shape = CircleShape, modifier = Modifier.size(72.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(initials(p.name), color = PrimaryBlue, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(p.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(p.role.replaceFirstChar { it.uppercase() }, color = TextSecondary)
                    }

                    if (vm.editing) {
                        FormField("Full name", vm.name, { vm.name = it; vm.nameError = null }, required = true, error = vm.nameError)
                        FormField("Phone number", vm.phone, { vm.phone = it.filter(Char::isDigit); vm.phoneError = null },
                            required = true, hint = "Numbers only, e.g. 0123456789", error = vm.phoneError,
                            keyboardType = KeyboardType.Phone)
                        Text("Role and account status can only be changed by the manager.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        PrimaryButton("Save changes", onClick = { if (vm.validate()) confirmSave = true }, loading = vm.isSaving)
                        OutlinedButton(onClick = { vm.editing = false }, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
                    } else {
                        SafeCard {
                            InfoRow("Email", p.email ?: "-")
                            InfoRow("IC number", p.icNumber ?: "-")
                            InfoRow("Phone number", p.phone ?: "-")
                            InfoRow("Work area", p.workArea ?: "-")
                            InfoRow("Account status", if (p.status == "active") "Active" else "Inactive")
                        }
                        PrimaryButton("Edit profile", onClick = { vm.startEdit() })
                        OutlinedButton(onClick = onChangePassword, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("Change password") }
                        OutlinedButton(
                            onClick = { confirmLogout = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Log out") }
                    }
                }
            }
        }
    }

    if (confirmSave) {
        ConfirmDialog(
            title = "Save changes?",
            text = "Your profile will be updated.",
            confirmText = "Save",
            onConfirm = { confirmSave = false; vm.save(messenger::show) },
            onDismiss = { confirmSave = false }
        )
    }
    if (confirmLogout) {
        ConfirmDialog(
            title = "Log out?",
            text = "You will need to log in again to use SafeBite.",
            confirmText = "Log out",
            danger = true,
            onConfirm = { confirmLogout = false; onLogout() },
            onDismiss = { confirmLogout = false }
        )
    }
}

private fun initials(name: String): String =
    name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
