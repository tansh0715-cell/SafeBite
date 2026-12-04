package com.example.safebite.ui.screen.cleaning.manager

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.safebite.ui.components.ConfirmDialog
import com.example.safebite.ui.components.DateField
import com.example.safebite.ui.components.DropdownField
import com.example.safebite.ui.components.FormField
import com.example.safebite.ui.components.PrimaryButton
import com.example.safebite.ui.components.SubScreenTopBar
import com.example.safebite.ui.theme.*
import com.example.safebite.viewmodel.CleaningTaskViewModel
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale.ENGLISH

data class CleaningTaskDraft(
    val cleaningArea: String,
    val taskName: String,
    val description: String,
    val assignedStaff: String,
    val dueDate: String,
    val dueTime: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCleaningTaskScreen(
    viewModel: CleaningTaskViewModel,
    initialDraft: CleaningTaskDraft? = null,
    showTaskSuccess: Boolean = false,
    remainingSeconds: Int = 0,
    startInEditMode: Boolean = false,
    isRescheduling: Boolean = false,
    onBack: () -> Unit,
    onSave: (CleaningTaskDraft) -> Unit,
    onDeleteCreatedTask: () -> Unit = {},
    onDeleteDialogVisibilityChanged: (Boolean) -> Unit = {},
    onEditCreatedTask: () -> Unit
) {
    var cleaningArea by remember(initialDraft) { mutableStateOf(initialDraft?.cleaningArea ?: "") }
    var taskName by remember(initialDraft) { mutableStateOf(initialDraft?.taskName ?: "") }
    var description by remember(initialDraft) { mutableStateOf(initialDraft?.description ?: "") }
    var assignedStaff by remember(initialDraft) { mutableStateOf(initialDraft?.assignedStaff ?: "") }
    var dueDate by remember(initialDraft) { mutableStateOf(initialDraft?.dueDate ?: LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/uuuu"))) }
    var dueTime by remember(initialDraft) { mutableStateOf(initialDraft?.dueTime ?: LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm a", ENGLISH))) }

    //Error state
    var cleaningAreaError by remember { mutableStateOf(false) }
    var taskNameError by remember { mutableStateOf(false) }
    var descriptionError by remember { mutableStateOf(false) }
    var assignedStaffError by remember { mutableStateOf(false) }
    var dueDateError by remember { mutableStateOf(false) }
    var dueTimeError by remember { mutableStateOf(false) }

    var dueDateErrorMessage by remember { mutableStateOf("") }
    var dueTimeErrorMessage by remember { mutableStateOf("") }

    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var isFormEditable by remember { mutableStateOf(true) }
    var showLeaveConfirmation by remember { mutableStateOf(false) }

    LaunchedEffect(initialDraft, startInEditMode, showTaskSuccess) {
        isFormEditable = when {
            showTaskSuccess && initialDraft != null -> false
            startInEditMode -> true
            else -> true
        }
    }

    // Original form values
    val originalCleaningArea = initialDraft?.cleaningArea ?: ""
    val originalTaskName = initialDraft?.taskName ?: ""
    val originalDescription = initialDraft?.description ?: ""
    val originalAssignedStaff = initialDraft?.assignedStaff ?: ""
    val originalDueDate = initialDraft?.dueDate ?: LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/uuuu"))
    val originalDueTime = initialDraft?.dueTime ?: LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm a", ENGLISH))

    // Check whether any form field has been modified
    val hasUnsavedChanges =
        cleaningArea != originalCleaningArea ||
                taskName != originalTaskName ||
                description != originalDescription ||
                assignedStaff != originalAssignedStaff ||
                dueDate != originalDueDate ||
                dueTime != originalDueTime

    val shouldConfirmLeave = hasUnsavedChanges || (startInEditMode && !showTaskSuccess)

    fun handleBack() {
        if (shouldConfirmLeave) {
            showLeaveConfirmation = true
        } else {
            onBack()
        }
    }

    BackHandler(
        enabled = shouldConfirmLeave && !showLeaveConfirmation
    ) {
        showLeaveConfirmation = true
    }

    val areas = listOf(
        "Kitchen", "Dining Area", "Storage Room",
        "Restroom", "Food Preparation Area"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .background(
                if (isFormEditable) {
                    BackgroundLight
                } else {
                    Color(0xFFF1F5F9)
                }
            )
    ) {
        SubScreenTopBar(
            title = "Add cleaning task",
            subtitle = "Manager workspace",
            onBack = { handleBack() }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Success notification
            if (showTaskSuccess && remainingSeconds > 0) {
                TaskSuccessNotification(
                    remainingSeconds = remainingSeconds,
                    onEdit = { 
                        isFormEditable = true 
                        onEditCreatedTask() 
                    },
                    onDelete = {
                        showDeleteConfirmation = true
                        onDeleteDialogVisibilityChanged(true)
                    },
                    showEditAction = true,
                    isRescheduling = isRescheduling
                )
            }

            Text(
                "Cleaning Area is the place to clean. Any active staff member can be assigned regardless of Work Area.",
                color = TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )

            DropdownField(
                label = "Cleaning Area",
                selected = cleaningArea,
                options = areas,
                placeholder = "Select cleaning area",
                required = true,
                error = if (cleaningAreaError) "Please select a cleaning area" else null,
                enabled = isFormEditable,
                onSelect = {
                    cleaningArea = it
                    cleaningAreaError = false
                }
            )

            FormField(
                label = "Task Name",
                value = taskName,
                onValueChange = {
                    taskName = it
                    taskNameError = false
                },
                placeholder = "Enter task name",
                error = if (taskNameError) "Task name is required" else null,
                enabled = isFormEditable
            )

            FormField(
                label = "Task Description",
                value = description,
                onValueChange = {
                    description = it
                    descriptionError = false
                },
                placeholder = "Enter task description",
                singleLine = false,
                minLines = 3,
                error = if (descriptionError) "Task description is required" else null,
                enabled = isFormEditable
            )

            DropdownField(
                label = "Assigned Staff",
                selected = viewModel.staffList
                    .firstOrNull { it.id == assignedStaff }
                    ?.name ?: "",
                options = viewModel.staffList.map { it.name },
                placeholder = "Select assigned staff",
                required = true,
                error = if (assignedStaffError) {
                    "Please assign a staff member"
                } else {
                    null
                },
                enabled = isFormEditable && viewModel.staffList.isNotEmpty(),
                onSelect = { selectedName ->
                    assignedStaff = viewModel.staffList
                        .firstOrNull { it.name == selectedName }
                        ?.id ?: ""

                    assignedStaffError = false
                }
            )

            if (viewModel.staffList.isEmpty()) {
                Text(
                    text = "No active staff members available.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            DateField(
                label = "Due Date",
                value = runCatching {
                    LocalDate.parse(
                        dueDate,
                        DateTimeFormatter.ofPattern("dd/MM/uuuu")
                    )
                }.getOrNull(),
                onValueChange = { selectedDate ->
                    dueDate = selectedDate.format(
                        DateTimeFormatter.ofPattern("dd/MM/uuuu")
                    )

                    dueDateError = false
                    dueDateErrorMessage = ""
                },
                required = true,
                error = if (dueDateError) dueDateErrorMessage else null,
                enabled = isFormEditable
            )

            FormField(
                label = "Due Time",
                value = dueTime,
                onValueChange = {
                    dueTime = it
                    dueTimeError = false
                    dueTimeErrorMessage = ""
                },
                placeholder = "HH:MM AM/PM",
                error = if (dueTimeError) dueTimeErrorMessage else null,
                enabled = isFormEditable
            )

            PrimaryButton(
                text = "Save task",
                onClick = {
                    // Required field validation
                    cleaningAreaError = cleaningArea.isBlank()
                    taskNameError = taskName.isBlank()
                    descriptionError = description.isBlank()
                    assignedStaffError = assignedStaff.isBlank()

                    // Due Date validation
                    val parsedDate = try {
                        LocalDate.parse(
                            dueDate.trim(),
                            DateTimeFormatter.ofPattern("dd/MM/uuuu")
                        )
                    } catch (e: DateTimeParseException) {
                        null
                    }

                    dueDateError = false
                    dueDateErrorMessage = ""

                    if (dueDate.isBlank()) {
                        dueDateError = true
                        dueDateErrorMessage = "Due date is required"
                    } else if (parsedDate == null) {
                        dueDateError = true
                        dueDateErrorMessage = "Please enter a valid date (DD/MM/YYYY)"
                    } else if (parsedDate.isBefore(LocalDate.now())) {
                        dueDateError = true
                        dueDateErrorMessage = "Due date cannot be in the past"
                    }

                    // Due Time validation
                    val parsedTime = try {
                        val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", ENGLISH)
                        LocalTime.parse(
                            dueTime.trim().uppercase(ENGLISH),
                            timeFormatter
                        )
                    } catch (e: DateTimeParseException) {
                        null
                    }

                    dueTimeError = false
                    dueTimeErrorMessage = ""

                    if (dueTime.isBlank()) {
                        dueTimeError = true
                        dueTimeErrorMessage = "Due time is required"
                    } else if (parsedTime == null) {
                        dueTimeError = true
                        dueTimeErrorMessage = "Please enter a valid time (e.g. 09:30 AM)"
                    } else if (parsedDate != null) {
                        val dueDateTime = parsedDate.atTime(parsedTime)
                        val minimumAllowedTime = LocalDateTime.now().plusMinutes(30)

                        if (dueDateTime.isBefore(minimumAllowedTime)) {
                            dueTimeError = true
                            dueTimeErrorMessage =
                                "Due date and time must be at least 30 minutes from now"
                        }
                    }

                    val isValid =
                        !cleaningAreaError &&
                                !taskNameError &&
                                !descriptionError &&
                                !assignedStaffError &&
                                !dueDateError &&
                                !dueTimeError
                    if (isValid) {
                        onSave(
                            CleaningTaskDraft(
                                cleaningArea = cleaningArea.trim(),
                                taskName = taskName.trim(),
                                description = description.trim(),
                                assignedStaff = assignedStaff,
                                dueDate = dueDate.trim(),
                                dueTime = dueTime.trim()
                            )
                        )
                    }
                },
                enabled = isFormEditable,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            )
        }
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = {
                showDeleteConfirmation = false
                onDeleteDialogVisibilityChanged(false)
            },
            title = {
                Text("Delete Cleaning Task?")
            },
            text = {
                Text("Are you sure you want to delete this newly created task?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmation = false
                        onDeleteDialogVisibilityChanged(false)
                        onDeleteCreatedTask()
                    }
                ) {
                    Text("Delete", color = ErrorRed)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmation = false
                        onDeleteDialogVisibilityChanged(false)
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showLeaveConfirmation) {
        ConfirmDialog(
            title = "Leave Editing Mode?",
            text = "Are you sure you want to leave editing mode? Your changes will not be saved.",
            confirmText = "Leave",
            danger = true,
            onConfirm = {
                showLeaveConfirmation = false
                onBack()
            },
            onDismiss = {
                showLeaveConfirmation = false
            }
        )
    }
}