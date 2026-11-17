package com.example.safebite.ui.screen.staff

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.safebite.data.staff.StaffRepository
import com.example.safebite.data.staff.WORK_AREAS
import com.example.safebite.ui.components.*
import com.example.safebite.ui.theme.BackgroundLight
import io.github.jan.supabase.exceptions.HttpRequestException
import kotlinx.coroutines.launch

class AddStaffViewModel : ViewModel() {
    private val repo = StaffRepository()

    var name by mutableStateOf("")
    var ic by mutableStateOf("")
    var email by mutableStateOf("")
    var phone by mutableStateOf("")
    var workArea by mutableStateOf("")

    var nameError by mutableStateOf<String?>(null)
    var icError by mutableStateOf<String?>(null)
    var emailError by mutableStateOf<String?>(null)
    var phoneError by mutableStateOf<String?>(null)
    var workAreaError by mutableStateOf<String?>(null)

    var isSaving by mutableStateOf(false)

    val hasInput: Boolean
        get() = listOf(name, ic, email, phone, workArea).any { it.isNotBlank() }

    /** Checks the fields that can be checked on the phone. */
    fun validate(): Boolean {
        nameError = if (name.isBlank()) "Full name is required" else null
        icError = when {
            ic.isBlank() -> "IC number is required"
            !ic.matches(Regex("^\\d{12}$")) -> "IC number must be 12 digits"
            else -> null
        }
        emailError = when {
            email.isBlank() -> "Email is required"
            !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> "Enter a valid email, e.g. name@safebite.com"
            else -> null
        }
        phoneError = when {
            phone.isBlank() -> "Phone number is required"
            !phone.matches(Regex("^0\\d{8,10}$")) -> "Enter a valid phone number, e.g. 0123456789"
            else -> null
        }
        workAreaError = if (workArea.isBlank()) "Please select a work area" else null
        return listOf(nameError, icError, emailError, phoneError, workAreaError).all { it == null }
    }

    fun create(onSuccess: () -> Unit, onMessage: (String) -> Unit) {
        viewModelScope.launch {
            isSaving = true
            try {
                // Check duplicates in the database first
                val (emailUsed, icUsed) = repo.findDuplicates(email.trim(), ic)
                if (emailUsed) emailError = "This email already exists"
                if (icUsed) icError = "This IC number already exists"
                if (!emailUsed && !icUsed) {
                    repo.createStaff(name.trim(), ic, email.trim().lowercase(), phone, workArea)
                    onMessage("Staff account created for ${name.trim()}")
                    onSuccess()
                }
            } catch (e: HttpRequestException) {
                onMessage("No internet connection. Your input is kept, please try again.")
            } catch (e: Exception) {
                onMessage("Could not create the account: ${e.message ?: "unknown error"}")
            }
            isSaving = false
        }
    }
}

@Composable
fun AddStaffScreen(
    onBack: () -> Unit,
    vm: AddStaffViewModel = viewModel()
) {
    val messenger = LocalMessenger.current
    var confirmCreate by remember { mutableStateOf(false) }
    var confirmLeave by remember { mutableStateOf(false) }

    val goBack: () -> Unit = {
        if (vm.hasInput) {
            confirmLeave = true
        } else {
            onBack()
        }
    }
    BackHandler(onBack = goBack)

    Column(Modifier.fillMaxSize().background(BackgroundLight)) {
        SubScreenTopBar("Add staff", "Manager workspace", onBack = goBack)

        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Fields marked * are required.", style = MaterialTheme.typography.bodyMedium)

            FormField("Full name", vm.name, { vm.name = it; vm.nameError = null }, required = true,
                hint = "As shown on IC", error = vm.nameError)
            FormField("IC number", vm.ic, { vm.ic = it.filter(Char::isDigit).take(12); vm.icError = null }, required = true,
                hint = "12 digits, no dashes, e.g. 900101071234", error = vm.icError, keyboardType = KeyboardType.Number)
            FormField("Email", vm.email, { vm.email = it; vm.emailError = null }, required = true,
                hint = "Used as the login email", error = vm.emailError, keyboardType = KeyboardType.Email)
            FormField("Phone number", vm.phone, { vm.phone = it.filter(Char::isDigit); vm.phoneError = null }, required = true,
                hint = "Numbers only, e.g. 0123456789", error = vm.phoneError, keyboardType = KeyboardType.Phone)
            DropdownField("Work area", WORK_AREAS, vm.workArea, { vm.workArea = it; vm.workAreaError = null },
                required = true, error = vm.workAreaError)

            NoteBox("A login account is created with this email. The default password is the IC number, and the staff must change it at first login.")

            Spacer(Modifier.height(4.dp))
            PrimaryButton("Create staff account", onClick = { if (vm.validate()) confirmCreate = true }, loading = vm.isSaving)
            OutlinedButton(onClick = goBack, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
        }
    }

    if (confirmCreate) {
        ConfirmDialog(
            title = "Create staff account?",
            text = "${vm.name.trim()} will be added as staff and can log in with ${vm.email.trim()}.",
            confirmText = "Create",
            onConfirm = {
                confirmCreate = false
                vm.create(onSuccess = onBack, onMessage = messenger::show)
            },
            onDismiss = { confirmCreate = false }
        )
    }
    if (confirmLeave) {
        ConfirmDialog(
            title = "Leave this page?",
            text = "The details you entered will be lost.",
            confirmText = "Leave",
            danger = true,
            onConfirm = { confirmLeave = false; onBack() },
            onDismiss = { confirmLeave = false }
        )
    }
}
