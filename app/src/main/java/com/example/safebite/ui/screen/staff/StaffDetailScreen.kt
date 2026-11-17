package com.example.safebite.ui.screen.staff

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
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
import com.example.safebite.data.staff.StaffProfile
import com.example.safebite.data.staff.StaffRepository
import com.example.safebite.data.staff.TaskCount
import com.example.safebite.data.staff.WORK_AREAS
import com.example.safebite.ui.components.*
import com.example.safebite.ui.theme.*
import kotlinx.coroutines.launch

class StaffDetailViewModel : ViewModel() {
    private val repo = StaffRepository()

    var staff by mutableStateOf<StaffProfile?>(null)
    var counts by mutableStateOf<TaskCount?>(null)
    var isLoading by mutableStateOf(true)
    var isSaving by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    // edit form
    var editing by mutableStateOf(false)
    var name by mutableStateOf("")
    var phone by mutableStateOf("")
    var workArea by mutableStateOf("")
    var nameError by mutableStateOf<String?>(null)
    var phoneError by mutableStateOf<String?>(null)

    val hasChanges: Boolean
        get() = staff?.let { name != it.name || phone != (it.phone ?: "") || workArea != (it.workArea ?: "") } ?: false

    fun load(id: String) {
        viewModelScope.launch {
            isLoading = true
            error = null
            try {
                staff = repo.getStaff(id)
                counts = runCatching { repo.getTaskCounts()[id] ?: TaskCount() }.getOrNull()
            } catch (e: Exception) {
                error = "Could not load this staff member"
            }
            isLoading = false
        }
    }

    fun startEdit() {
        staff?.let {
            name = it.name
            phone = it.phone ?: ""
            workArea = it.workArea ?: ""
        }
        nameError = null
        phoneError = null
        editing = true
    }

    /** Returns true if the form is valid. */
    fun validate(): Boolean {
        nameError = if (name.isBlank()) "Full name is required" else null
        phoneError = when {
            phone.isBlank() -> "Phone number is required"
            !phone.matches(Regex("^0\\d{8,10}$")) -> "Enter a valid phone number, e.g. 0123456789"
            else -> null
        }
        return nameError == null && phoneError == null
    }

    fun save(onDone: (String) -> Unit) {
        val id = staff?.id ?: return
        viewModelScope.launch {
            isSaving = true
            try {
                repo.updateStaff(id, name.trim(), phone.trim(), workArea)
                staff = repo.getStaff(id)
                editing = false
                onDone("Staff details updated")
            } catch (e: Exception) {
                onDone("Could not save. Please try again.")
            }
            isSaving = false
        }
    }

    fun changeStatus(newStatus: String, onDone: (String) -> Unit) {
        val id = staff?.id ?: return
        viewModelScope.launch {
            isSaving = true
            try {
                repo.setStatus(id, newStatus)
                staff = repo.getStaff(id)
                onDone(if (newStatus == "active") "Account reactivated" else "Account deactivated")
            } catch (e: Exception) {
                onDone("Could not change the account status")
            }
            isSaving = false
        }
    }
}

@Composable
fun StaffDetailScreen(
    staffId: String,
    onBack: () -> Unit,
    vm: StaffDetailViewModel = viewModel()
) {
    val messenger = LocalMessenger.current
    LaunchedEffect(staffId) { vm.load(staffId) }

    var confirmSave by remember { mutableStateOf(false) }
    var confirmStatus by remember { mutableStateOf(false) }
    var confirmLeave by remember { mutableStateOf(false) }

    val goBack: () -> Unit = {
        if (vm.editing && vm.hasChanges) {
            confirmLeave = true
        } else if (vm.editing) {
            vm.editing = false
        } else {
            onBack()
        }
    }
    BackHandler(onBack = goBack)

    Column(Modifier.fillMaxSize().background(BackgroundLight)) {
        SubScreenTopBar(if (vm.editing) "Edit staff" else "Staff profile", "Manager workspace", onBack = goBack)

        when {
            vm.isLoading -> LoadingBox()
            vm.error != null -> ErrorBox(vm.error!!) { vm.load(staffId) }
            vm.staff != null -> {
                val s = vm.staff!!
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (vm.editing) {
                        FormField("Full name", vm.name, { vm.name = it; vm.nameError = null }, required = true, error = vm.nameError)
                        FormField(
                            "Phone number", vm.phone, { vm.phone = it.filter(Char::isDigit); vm.phoneError = null },
                            required = true, hint = "Numbers only, e.g. 0123456789", error = vm.phoneError,
                            keyboardType = KeyboardType.Phone
                        )
                        DropdownField("Work area", WORK_AREAS, vm.workArea, { vm.workArea = it }, required = true)
                        FormField("Email", s.email ?: "", {}, enabled = false, hint = "Email is the login and cannot be changed here")
                        FormField("IC number", s.icNumber ?: "", {}, enabled = false)
                        PrimaryButton("Save changes", onClick = { if (vm.validate()) confirmSave = true }, loading = vm.isSaving)
                        OutlinedButton(onClick = goBack, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
                    } else {
                        SafeCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(s.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                AccountStatusLabel(s.status)
                            }
                            Spacer(Modifier.height(8.dp))
                            InfoRow("Email", s.email ?: "-")
                            InfoRow("IC number", s.icNumber ?: "-")
                            InfoRow("Phone number", s.phone ?: "-")
                            InfoRow("Work area", s.workArea ?: "-")
                            InfoRow("Role", s.role.replaceFirstChar { it.uppercase() })
                            InfoRow("Account created", Formats.date(s.createdAt))
                            InfoRow("Completed cleaning tasks", vm.counts?.completed?.toString() ?: "Not available yet")
                            InfoRow("Pending cleaning tasks", vm.counts?.pending?.toString() ?: "Not available yet")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { vm.startEdit() },
                                colors = ButtonDefaults.buttonColors(containerColor = SecondaryBlue, contentColor = PrimaryBlue),
                                modifier = Modifier.weight(1f)
                            ) { Text("Edit profile") }
                            Button(
                                onClick = { confirmStatus = true },
                                enabled = !vm.isSaving,
                                colors = if (s.status == "active")
                                    ButtonDefaults.buttonColors(containerColor = ErrorRed.copy(alpha = 0.1f), contentColor = ErrorRed)
                                else ButtonDefaults.buttonColors(containerColor = SuccessGreen.copy(alpha = 0.1f), contentColor = SuccessGreen),
                                modifier = Modifier.weight(1f)
                            ) { Text(if (s.status == "active") "Deactivate account" else "Reactivate account") }
                        }
                        NoteBox("A deactivated staff member cannot log in or be given new cleaning tasks. Their old records are kept.")
                    }
                }
            }
        }
    }

    if (confirmSave) {
        ConfirmDialog(
            title = "Save changes?",
            text = "The staff details will be updated.",
            confirmText = "Save",
            onConfirm = { confirmSave = false; vm.save(messenger::show) },
            onDismiss = { confirmSave = false }
        )
    }
    if (confirmStatus) {
        val active = vm.staff?.status == "active"
        ConfirmDialog(
            title = if (active) "Deactivate this account?" else "Reactivate this account?",
            text = if (active) "${vm.staff?.name} will not be able to log in or receive new cleaning tasks."
            else "${vm.staff?.name} will be able to log in again.",
            confirmText = if (active) "Deactivate" else "Reactivate",
            danger = active,
            onConfirm = {
                confirmStatus = false
                vm.changeStatus(if (active) "inactive" else "active", messenger::show)
            },
            onDismiss = { confirmStatus = false }
        )
    }
    if (confirmLeave) {
        ConfirmDialog(
            title = "Discard changes?",
            text = "Your changes have not been saved.",
            confirmText = "Discard",
            danger = true,
            onConfirm = { confirmLeave = false; vm.editing = false },
            onDismiss = { confirmLeave = false }
        )
    }
}
