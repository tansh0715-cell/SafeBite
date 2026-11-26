package com.example.safebite.ui.screen.vaccination

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.SubcomposeAsyncImage
import com.example.safebite.model.CertStatus
import com.example.safebite.model.Vaccination
import com.example.safebite.data.vaccination.VaccinationRepository
import com.example.safebite.model.displayStatus
import com.example.safebite.ui.components.*
import com.example.safebite.ui.theme.*
import kotlinx.coroutines.launch

class VaccinationDetailViewModel : ViewModel() {
    private val repo = VaccinationRepository()

    var record by mutableStateOf<Vaccination?>(null)
    /** All records of the same staff, newest first. */
    var history by mutableStateOf<List<Vaccination>>(emptyList())
    /** Only the newest record can be renewed. Older ones are history. */
    val isLatest: Boolean get() = history.isEmpty() || history.first().id == record?.id
    val otherRecords: List<Vaccination> get() = history.filter { it.id != record?.id }
    var isLoading by mutableStateOf(true)
    var isWorking by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    fun load(id: String) {
        viewModelScope.launch {
            isLoading = true
            error = null
            try {
                val r = repo.getRecord(id)
                record = r
                history = repo.myRecords(r.staffId)
            } catch (e: Exception) {
                error = "Could not load this record"
            }
            isLoading = false
        }
    }

    fun approve(managerId: String, onMessage: (String) -> Unit) = act(onMessage, "Record approved") {
        repo.approve(it, managerId)
    }

    fun reject(managerId: String, reason: String, onMessage: (String) -> Unit) = act(onMessage, "Record rejected") {
        repo.reject(it, managerId, reason)
    }

    fun delete(onMessage: (String) -> Unit, onDeleted: () -> Unit) {
        val id = record?.id ?: return
        viewModelScope.launch {
            isWorking = true
            try {
                repo.delete(id)
                onMessage("Record deleted")
                onDeleted()
            } catch (e: Exception) {
                onMessage("Could not delete the record")
            }
            isWorking = false
        }
    }

    private fun act(onMessage: (String) -> Unit, success: String, block: suspend (String) -> Unit) {
        val id = record?.id ?: return
        viewModelScope.launch {
            isWorking = true
            try {
                block(id)
                record = repo.getRecord(id)
                record?.let { history = repo.myRecords(it.staffId) }
                onMessage(success)
            } catch (e: Exception) {
                onMessage("Something went wrong. Please try again.")
            }
            isWorking = false
        }
    }
}

@Composable
fun VaccinationDetailScreen(
    recordId: String,
    isManager: Boolean,
    currentUserId: String,
    onBack: () -> Unit,
    onRenew: (String) -> Unit,
    onOpenRecord: (String) -> Unit = {},
    vm: VaccinationDetailViewModel = viewModel()
) {
    val messenger = LocalMessenger.current
    LaunchedEffect(recordId) { vm.load(recordId) }

    var showReject by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(BackgroundLight)) {
        SubScreenTopBar(
            "Vaccination record",
            if (isManager) "Manager workspace" else "Staff workspace",
            onBack = onBack
        )

        when {
            vm.isLoading -> LoadingBox()
            vm.error != null -> ErrorBox(vm.error!!) { vm.load(recordId) }
            vm.record != null -> {
                val r = vm.record!!
                val status = r.displayStatus(vm.isLatest)
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Certificate photo
                    CertificateImage(r.documentUrl)

                    SafeCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(r.staffName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            StatusLabel(status.label, statusColor(status))
                        }
                        Spacer(Modifier.height(8.dp))
                        InfoRow("Vaccine", "Typhoid")
                        InfoRow("Certificate number", r.certificateNumber)
                        InfoRow("Vaccination date", Formats.date(r.vaccinationDate))
                        InfoRow("Expiry date", Formats.date(r.expiryDate))
                        InfoRow("Submitted on", Formats.dateTime(r.uploadedAt))
                        if (r.reviewedAt != null) InfoRow("Checked on", Formats.dateTime(r.reviewedAt))
                    }

                    if (status == CertStatus.REJECTED && r.rejectionReason != null) {
                        NoteBox("Rejection reason: ${r.rejectionReason}", ErrorRed)
                    }
                    if (!vm.isLatest) {
                        NoteBox("This is an old record. A newer record has been submitted.", TextSecondary)
                    }

                    // Manager actions
                    if (isManager) {
                        if (status == CertStatus.PENDING) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { vm.approve(currentUserId, messenger::show) },
                                    enabled = !vm.isWorking,
                                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { Text("Approve") }
                                Button(
                                    onClick = { showReject = true },
                                    enabled = !vm.isWorking,
                                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { Text("Reject") }
                            }
                        }
                        OutlinedButton(
                            onClick = { showDelete = true },
                            enabled = !vm.isWorking,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Delete record") }
                        Text("Only delete records that are wrong or duplicated.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    } else if (vm.isLatest && status != CertStatus.PENDING) {
                        // Staff action
                        PrimaryButton(
                            if (status == CertStatus.REJECTED) "Submit again" else "Renew record",
                            onClick = { onRenew(r.id) }
                        )
                        Text("A new record will be added and checked by the manager. This record is kept as history.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    }

                    // Other records of the same staff (old and new)
                    if (vm.otherRecords.isNotEmpty()) {
                        Text("Other records", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        val latestId = vm.history.first().id
                        vm.otherRecords.forEach { other ->
                            VaccinationCard(other, showName = false, isLatest = other.id == latestId) {
                                onOpenRecord(other.id)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReject) {
        RejectDialog(
            onConfirm = { reason ->
                showReject = false
                vm.reject(currentUserId, reason, messenger::show)
            },
            onDismiss = { showReject = false }
        )
    }
    if (showDelete) {
        ConfirmDialog(
            title = "Delete this record?",
            text = "This record will be removed and cannot be brought back.",
            confirmText = "Delete",
            danger = true,
            onConfirm = { showDelete = false; vm.delete(messenger::show, onBack) },
            onDismiss = { showDelete = false }
        )
    }
}

@Composable
fun CertificateImage(url: String) {
    val shape = RoundedCornerShape(12.dp)
    SubcomposeAsyncImage(
        model = url,
        contentDescription = "Vaccination certificate",
        contentScale = ContentScale.Fit,
        loading = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PrimaryBlue)
            }
        },
        error = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Could not load the certificate photo", color = TextSecondary)
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(shape)
            .background(BackgroundWhite)
            .border(1.dp, BorderLight, shape)
    )
}

@Composable
private fun RejectDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var reason by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reject this record?") },
        text = {
            Column {
                Text("Tell the staff why, so they can fix it.")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = reason,
                    onValueChange = { if (it.length <= 200) reason = it; error = null },
                    label = { Text("Reason *") },
                    isError = error != null,
                    supportingText = { Text(error ?: "${reason.length}/200") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (reason.isBlank()) {
                    error = "Please enter a reason"
                } else {
                    onConfirm(reason.trim())
                }
            }) { Text("Reject", color = ErrorRed) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
