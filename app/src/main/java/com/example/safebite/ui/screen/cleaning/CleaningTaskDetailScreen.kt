package com.example.safebite.ui.screen.cleaning

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import com.example.safebite.model.CleaningTask
import com.example.safebite.model.CleaningTaskStatus
import com.example.safebite.ui.components.cleaning.CleaningTaskInfoCard
import com.example.safebite.ui.components.ErrorBox
import com.example.safebite.ui.components.LoadingBox
import com.example.safebite.ui.components.SubScreenTopBar
import com.example.safebite.ui.components.cleaning.StaffCompletionEvidenceCard
import com.example.safebite.ui.components.cleaning.ManagerCompletionEvidenceCard
import com.example.safebite.ui.theme.ErrorRed
import com.example.safebite.viewmodel.CleaningTaskDetailViewModel

@Composable
fun CleaningTaskDetailRoute(
    taskId: String,
    isManager: Boolean,
    onBack: () -> Unit,
    onReschedule: (CleaningTask) -> Unit,
    viewModel: CleaningTaskDetailViewModel = viewModel()
) {
    LaunchedEffect(taskId) {
        viewModel.load(taskId)
    }

    if (viewModel.isLoading) {
        LoadingBox()
    } else if (viewModel.error != null) {
        ErrorBox(viewModel.error!!) {
            viewModel.load(taskId)
        }
    } else if (viewModel.task != null) {
        CleaningTaskDetailScreen(
            task = viewModel.task!!,
            staffName = viewModel.staffName,
            photoUrl = viewModel.photoSignedUrl,
            isManager = isManager,
            onBack = onBack,
            onEdit = {
                onReschedule(viewModel.task!!)
            }
        )
    }
}

@Composable
fun CleaningTaskDetailScreen(
    task: CleaningTask,
    staffName: String,
    photoUrl: String?,
    isManager: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {},
    onUploadPhoto: () -> Unit = {},
    onComplete: () -> Unit = {},
    onReschedule: (String, String) -> Unit = { _, _ -> }
) {
    var showPhotoError by remember(task.id) { mutableStateOf(false) }
    var showCancelConfirmation by remember(task.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        SubScreenTopBar(
            title = "Cleaning task details",
            subtitle = if (isManager) {
                "Manager workspace"
            } else {
                "Staff workspace"
            },
            onBack = onBack
        )

        // Scrollable task details and actions
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            CleaningTaskInfoCard(
                task = task,
                staffName = staffName,
                displayStatus = when {
                    task.status == CleaningTaskStatus.COMPLETED -> "Completed"
                    isTaskOverdue(task) -> "Overdue"
                    else -> "Pending"
                }
            )

            if (isManager) {
                ManagerCompletionEvidenceCard(
                    task = task,
                    hasPhotoPreview = !task.completionPhotoUrl.isNullOrBlank(),
                    photoUrl = photoUrl,
                    completedByName = staffName,
                    completedAtText = formatCompletedAt(task.completedAt)
                )

                // Only show buttons for overdue tasks that are not completed
                if (task.status != CleaningTaskStatus.COMPLETED && isTaskOverdue(task)) {

                    // Reschedule Task Button
                    OutlinedButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text("Reschedule Task")
                    }

                    // Cancel Task Button
                    OutlinedButton(
                        onClick = {
                            showCancelConfirmation = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = 16.dp,
                                vertical = 8.dp
                            ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = ErrorRed
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text("Cancel Task")
                    }
                }

            } else {
                StaffCompletionEvidenceCard(
                    task = task,
                    onUploadPhoto = {
                        showPhotoError = false
                        onUploadPhoto()
                    }
                )

                Button(
                    onClick = {
                        if (task.completionPhotoUrl.isNullOrBlank()) {
                            showPhotoError = true
                        } else {
                            showPhotoError = false
                            onComplete()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Text("Mark as Completed")
                }

                if (showPhotoError && task.completionPhotoUrl.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = 16.dp,
                                vertical = 8.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = ErrorRed,
                            modifier = Modifier.size(18.dp)
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        Text(
                            text = "Please upload a completion photo before marking this task as completed.",
                            color = ErrorRed,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            if (showCancelConfirmation) {
                AlertDialog(
                    onDismissRequest = {
                        showCancelConfirmation = false
                    },
                    title = {
                        Text("Cancel Cleaning Task?")
                    },
                    text = {
                        Text(
                            "Are you sure you want to cancel this cleaning task? " +
                                    "This action cannot be undone."
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                showCancelConfirmation = false
                                onDelete()
                            }
                        ) {
                            Text(
                                "Confirm",
                                color = ErrorRed
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                showCancelConfirmation = false
                            }
                        ) {
                            Text("Keep Task")
                        }
                    }
                )
            }
        }
    }
}

private fun formatCompletedAt(value: String?): String {
    if (value.isNullOrBlank()) return "Not available"

    return try {
        val dateTime = java.time.OffsetDateTime.parse(value)
            .atZoneSameInstant(java.time.ZoneId.systemDefault())

        dateTime.format(
            java.time.format.DateTimeFormatter.ofPattern(
                "dd MMM yyyy · HH:mm",
                java.util.Locale.ENGLISH
            )
        )
    } catch (e: Exception) {
        value
    }
}

private fun isTaskOverdue(task: CleaningTask): Boolean {
    if (task.status == CleaningTaskStatus.COMPLETED) return false

    return try {
        val dueDateTime =
            LocalDate.parse(task.dueDate.take(10)).atTime(LocalTime.parse(task.dueTime.take(8)))

        dueDateTime.isBefore(LocalDateTime.now())
    } catch (e: Exception) {
        false
    }
}
