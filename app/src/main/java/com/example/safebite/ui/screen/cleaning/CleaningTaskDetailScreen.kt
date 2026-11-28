package com.example.safebite.ui.screen.cleaning

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
import androidx.compose.runtime.rememberCoroutineScope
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
    onDeleted: () -> Unit,
    viewModel: CleaningTaskDetailViewModel = viewModel()
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }

    // Open phone Gallery
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedPhotoUri = uri
            coroutineScope.launch {
                try {
                    // Read selected photo in background
                    val result = withContext(Dispatchers.IO) {
                        val mimeType = context.contentResolver.getType(uri)

                        val extension = when (mimeType) {
                            "image/png" -> "png"
                            "image/webp" -> "webp"
                            else -> "jpg"
                        }

                        val bytes = context.contentResolver
                            .openInputStream(uri)
                            ?.use { it.readBytes() }
                            ?: throw Exception("Unable to read selected photo")

                        Pair(bytes, extension)
                    }

                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    LaunchedEffect(taskId) {
        viewModel.load(taskId)
    }

    LaunchedEffect(viewModel.deleteSuccess) {
        if (viewModel.deleteSuccess) {
            onDeleted()
        }
    }
    LaunchedEffect(viewModel.uploadPhotoSuccess) {
        if (viewModel.uploadPhotoSuccess) {
            onBack()
        }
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
            photoUrl = selectedPhotoUri?.toString() ?: viewModel.photoSignedUrl,
            isManager = isManager,
            isDeleting = viewModel.isDeleting,
            deleteError = viewModel.deleteError,
            onBack = onBack,
            onEdit = {
                onReschedule(viewModel.task!!)
            },
            onDelete = {
                viewModel.deleteTask(taskId)
            },
            onUploadPhoto = {
                photoPickerLauncher.launch("image/*")
            },
            isUploadingPhoto = viewModel.isUploadingPhoto,
            uploadPhotoError = viewModel.uploadPhotoError,
            onComplete = {
                val uri = selectedPhotoUri

                if (uri != null) {
                    coroutineScope.launch {
                        try {
                            val result = withContext(Dispatchers.IO) {
                                val mimeType = context.contentResolver.getType(uri)

                                val extension = when (mimeType) {
                                    "image/png" -> "png"
                                    "image/webp" -> "webp"
                                    "image/jpeg" -> "jpg"
                                    else -> "jpg"
                                }

                                val bytes = context.contentResolver
                                    .openInputStream(uri)
                                    ?.use { it.readBytes() }
                                    ?: throw Exception("Unable to read selected photo")

                                Pair(bytes, extension)
                            }

                            viewModel.completeTaskWithPhoto(
                                taskId = taskId,
                                photoBytes = result.first,
                                fileExtension = result.second
                            )

                        } catch (e: Exception) {
                            viewModel.uploadPhotoError =
                                "Could not read selected photo: ${e.message}"
                        }
                    }
                }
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
    isDeleting: Boolean = false,
    deleteError: String? = null,
    onBack: () -> Unit,
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {},
    onUploadPhoto: () -> Unit = {},
    onComplete: () -> Unit = {},
    isUploadingPhoto: Boolean = false,
    uploadPhotoError: String? = null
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
                    photoUrl = photoUrl,
                    onUploadPhoto = {
                        showPhotoError = false
                        onUploadPhoto()
                    },
                    isCompleted = task.status == CleaningTaskStatus.COMPLETED
                )
                if (task.status != CleaningTaskStatus.COMPLETED) {

                    Button(
                        onClick = {
                            if (photoUrl.isNullOrBlank()) {
                                showPhotoError = true
                            } else {
                                showPhotoError = false
                                onComplete()
                            }
                        },
                        enabled = !isUploadingPhoto,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            if (isUploadingPhoto) {
                                "Uploading..."
                            } else {
                                "Mark as Completed"
                            }
                        )
                    }

                    if (showPhotoError && photoUrl.isNullOrBlank()) {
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

                    if (uploadPhotoError != null) {
                        Text(
                            text = uploadPhotoError,
                            color = ErrorRed,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(
                                horizontal = 16.dp,
                                vertical = 8.dp
                            )
                        )
                    }
                }
            }
            if (showCancelConfirmation) {
                AlertDialog(
                    onDismissRequest = {
                        if (!isDeleting) {
                            showCancelConfirmation = false
                        }
                    },
                    title = {
                        Text("Cancel Cleaning Task?")
                    },
                    text = {
                        Column {
                            Text(
                                "Are you sure you want to delete this cleaning task? " +
                                        "This action cannot be undone."
                            )

                            if (deleteError != null) {
                                Spacer(modifier = Modifier.padding(top = 8.dp))

                                Text(
                                    text = deleteError,
                                    color = ErrorRed,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(
                            enabled = !isDeleting,
                            onClick = {
                                onDelete()
                            }
                        ) {
                            Text(
                                text = if (isDeleting) "Deleting..." else "Confirm",
                                color = ErrorRed
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(
                            enabled = !isDeleting,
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
