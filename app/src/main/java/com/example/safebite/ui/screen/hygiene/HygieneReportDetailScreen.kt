package com.example.safebite.ui.screen.hygiene

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.example.safebite.model.HYGIENE_CORRECTIVE_ACTION_MAX_LENGTH
import com.example.safebite.model.HYGIENE_CORRECTIVE_ACTION_MIN_LENGTH
import com.example.safebite.model.HygieneReport
import com.example.safebite.model.HygieneReportStatus
import com.example.safebite.ui.components.*
import com.example.safebite.ui.theme.*
import com.example.safebite.viewmodel.HygieneReportDetailViewModel
import kotlinx.coroutines.delay

@Composable
fun HygieneReportDetailRoute(
    reportId: String,
    isManager: Boolean,
    onBack: () -> Unit,
    onReportChanged: () -> Unit,
    vm: HygieneReportDetailViewModel = viewModel()
) {
    LaunchedEffect(reportId) {
        vm.load(reportId = reportId, isManager = isManager)
    }

    LaunchedEffect(vm.reportVersion) {
        if (vm.reportVersion > 0) onReportChanged()
    }

    when {
        vm.isLoading && vm.report == null -> LoadingBox()
        vm.error != null && vm.report == null -> ErrorBox(vm.error!!) {
            vm.load(reportId = reportId, isManager = isManager)
        }
        vm.report != null -> HygieneReportDetailContent(
            report = vm.report!!,
            isManager = isManager,
            vm = vm,
            onBack = onBack
        )
        else -> LoadingBox()
    }
}

@Composable
private fun HygieneReportDetailContent(
    report: HygieneReport,
    isManager: Boolean,
    vm: HygieneReportDetailViewModel,
    onBack: () -> Unit
) {
    val messenger = LocalMessenger.current
    var showActionConfirmation by remember { mutableStateOf(false) }
    var showLeaveConfirmation by remember { mutableStateOf(false) }

    val hasUnsavedAction = isManager &&
            report.problemStatus == HygieneReportStatus.UNDER_REVIEW &&
            vm.correctiveAction.isNotBlank() &&
            vm.correctiveAction.trim() != report.correctiveAction.orEmpty().trim()

    val goBack: () -> Unit = {
        when {
            vm.isSaving -> Unit
            hasUnsavedAction -> showLeaveConfirmation = true
            else -> onBack()
        }
    }
    BackHandler(onBack = goBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .imePadding()
    ) {
        SubScreenTopBar(
            title = if (isManager) "Review report" else "Report details",
            subtitle = if (isManager) "Manager workspace" else "Staff workspace",
            onBack = goBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (vm.autoMarkedUnderReview) {
                NoteBox("Opening this report changed its status from New to Under Review.")
            }

            if (vm.statusWarning != null) {
                NoteBox(vm.statusWarning!!, WarningOrange)
            }

            SafeCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = report.problemType,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    HygieneStatusLabel(report.problemStatus)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "By ${report.staffName}",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = Formats.dateTime(report.submitDate),
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                HorizontalDivider(
                    color = BorderLight,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
                Text(
                    text = report.description,
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            report.photoUrl?.takeIf { it.isNotBlank() }?.let { photoUrl ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Photo", fontWeight = FontWeight.Medium, color = TextPrimary)
                    AsyncImage(
                        model = photoUrl,
                        contentDescription = "Hygiene issue photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
            }

            SafeCard {
                Text("Report details", fontWeight = FontWeight.SemiBold, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                InfoRow("Report ID", report.reportId)
                InfoRow("Problem type", report.problemType)
                InfoRow("Reported by", report.staffName)
                InfoRow("Submitted", Formats.dateTime(report.submitDate))
                InfoRow("Status", report.problemStatus)
            }

            when {
                isManager && report.problemStatus == HygieneReportStatus.UNDER_REVIEW -> {
                    ManagerActionSection(
                        vm = vm,
                        isSaving = vm.isSaving,
                        onMarkActionTaken = {
                            if (vm.validateCorrectiveAction()) showActionConfirmation = true
                        }
                    )
                }

                isManager && report.problemStatus == HygieneReportStatus.NEW -> {
                    NoteBox(
                        "This report is still New because the status could not be changed. " +
                                "Go back and open the report again.",
                        WarningOrange
                    )
                }

                report.problemStatus == HygieneReportStatus.ACTION_TAKEN -> {
                    Text(
                        text = "Corrective action",
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    SafeCard {
                        Text(
                            text = report.correctiveAction ?: "No corrective action recorded.",
                            color = TextPrimary
                        )
                    }
                    NoteBox(
                        "This report is closed.",
                        SuccessGreen
                    )
                }

                !isManager -> {
                    if (report.correctiveAction.isNullOrBlank()) {
                        NoteBox(
                            "The manager has not added a corrective action yet. " +
                                    "Check this report again later.",
                            PrimaryBlue
                        )
                    } else {
                        Text(
                            text = "Corrective action",
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                        SafeCard {
                            Text(report.correctiveAction.orEmpty(), color = TextPrimary)
                        }
                    }
                }
            }
        }
    }

    if (showActionConfirmation) {
        ConfirmDialog(
            title = "Mark this report as Action Taken?",
            text = "The corrective action will be saved and the status cannot be changed back. " +
                    "This action cannot be undone.",
            confirmText = "Mark Action Taken",
            onConfirm = {
                showActionConfirmation = false
                vm.markActionTaken(report.reportId, messenger::show)
            },
            onDismiss = { showActionConfirmation = false }
        )
    }

    if (showLeaveConfirmation) {
        ConfirmDialog(
            title = "Leave without saving?",
            text = "The corrective action you typed will be lost.",
            confirmText = "Leave",
            danger = true,
            onConfirm = {
                showLeaveConfirmation = false
                onBack()
            },
            onDismiss = { showLeaveConfirmation = false }
        )
    }
}

@Composable
private fun ManagerActionSection(
    vm: HygieneReportDetailViewModel,
    isSaving: Boolean,
    onMarkActionTaken: () -> Unit
) {
    val error = vm.correctiveActionError
    val actionRequester = remember { BringIntoViewRequester() }
    var actionFocused by remember { mutableStateOf(false) }

    LaunchedEffect(actionFocused) {
        if (actionFocused) {
            delay(350L)
            actionRequester.bringIntoView()
        }
    }

    Text(
        text = "Corrective action *",
        fontWeight = FontWeight.SemiBold,
        color = TextPrimary
    )
    Text(
        text = "Describe the action taken. $HYGIENE_CORRECTIVE_ACTION_MIN_LENGTH–" +
                "$HYGIENE_CORRECTIVE_ACTION_MAX_LENGTH characters.",
        color = TextSecondary,
        style = MaterialTheme.typography.bodySmall
    )

    OutlinedTextField(
        value = vm.correctiveAction,
        onValueChange = vm::onCorrectiveActionChange,
        placeholder = { Text("Enter the corrective action") },
        isError = error != null,
        supportingText = {
            Row(Modifier.fillMaxWidth()) {
                Text(
                    text = error ?: "Required before marking the report as Action Taken",
                    color = if (error != null) ErrorRed else TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${vm.correctiveAction.length}/$HYGIENE_CORRECTIVE_ACTION_MAX_LENGTH",
                    color = if (vm.correctiveAction.length > HYGIENE_CORRECTIVE_ACTION_MAX_LENGTH) {
                        ErrorRed
                    } else {
                        TextSecondary
                    },
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        minLines = 4,
        maxLines = 8,
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(actionRequester)
            .onFocusChanged { actionFocused = it.isFocused },
        shape = RoundedCornerShape(10.dp)
    )

    NoteBox(
        "Status change is irreversible\n" +
                "You can only mark Action Taken after entering a corrective action.",
        WarningOrange
    )

    PrimaryButton(
        text = "Mark Action Taken",
        onClick = onMarkActionTaken,
        loading = isSaving
    )
}
