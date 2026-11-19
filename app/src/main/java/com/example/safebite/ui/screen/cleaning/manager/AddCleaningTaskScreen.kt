package com.example.safebite.ui.screen.cleaning.manager

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

import androidx.compose.ui.unit.dp
import com.example.safebite.ui.components.SubScreenTopBar
import com.example.safebite.ui.theme.*
import java.time.LocalDate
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
    val dueTime: String,
    val frequency: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCleaningTaskScreen(
    initialDraft: CleaningTaskDraft? = null,
    showTaskSuccess: Boolean = false,
    remainingSeconds: Int = 0,
    startInEditMode: Boolean = false,
    onBack: () -> Unit,
    onSave: (CleaningTaskDraft) -> Unit,
    onDeleteCreatedTask: () -> Unit = {},
    onEditCreatedTask: () -> Unit
) {
    var cleaningArea by remember(initialDraft) { mutableStateOf(initialDraft?.cleaningArea ?: "") }
    var taskName by remember(initialDraft) { mutableStateOf(initialDraft?.taskName ?: "") }
    var description by remember(initialDraft) { mutableStateOf(initialDraft?.description ?: "") }
    var assignedStaff by remember(initialDraft) { mutableStateOf(initialDraft?.assignedStaff ?: "") }
    var dueDate by remember(initialDraft) { mutableStateOf(initialDraft?.dueDate ?: "13/11/2026") }
    var dueTime by remember(initialDraft) { mutableStateOf(initialDraft?.dueTime ?: "09:00 AM") }
    var frequency by remember(initialDraft) { mutableStateOf(initialDraft?.frequency ?: "") }

    //Error state
    var cleaningAreaError by remember { mutableStateOf(false) }
    var taskNameError by remember { mutableStateOf(false) }
    var descriptionError by remember { mutableStateOf(false) }
    var assignedStaffError by remember { mutableStateOf(false) }
    var dueDateError by remember { mutableStateOf(false) }
    var dueTimeError by remember { mutableStateOf(false) }
    var frequencyError by remember { mutableStateOf(false) }

    var dueDateErrorMessage by remember { mutableStateOf("") }
    var dueTimeErrorMessage by remember { mutableStateOf("") }

    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var isFormEditable by remember { mutableStateOf(true) }

    LaunchedEffect(initialDraft, startInEditMode, showTaskSuccess) {
        isFormEditable = when {
            startInEditMode -> true
            showTaskSuccess && initialDraft != null -> false
            else -> true
        }
    }

    val areas = listOf(
        "Kitchen", "Dining Area", "Storage Room",
        "Restroom", "Food Preparation Area"
    )

    val staff = listOf(
        "Ahmad Faiz bin Rahman",
        "Aina Rahman",
        "Lim Wei Ling",
        "Sofia Tan"
    )

    val frequencies = listOf(
        "One-time", "Daily", "Weekly", "Monthly"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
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
            onBack = onBack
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
                    onDelete = { showDeleteConfirmation = true },
                    showEditAction = true
                )
            }

            Text(
                "Cleaning Area is the place to clean. Any active staff member can be assigned regardless of Work Area.",
                color = TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )

            FormDropdown(
                label = "Cleaning Area *",
                value = cleaningArea,
                options = areas,
                placeholder = "Select cleaning area",
                error = cleaningAreaError,
                errorMessage = "Please select a cleaning area",
                enabled = isFormEditable,
                onSelect = {
                    cleaningArea = it
                    cleaningAreaError = false
                }
            )

            FormInput(
                label = "Task Name *",
                value = taskName,
                placeholder = "Enter task name",
                error = taskNameError,
                errorMessage = "Task name is required",
                enabled = isFormEditable,
                onValueChange = {
                    taskName = it
                    taskNameError = false
                }
            )

            FormInput(
                label = "Task Description *",
                value = description,
                placeholder = "Enter task description",
                singleLine = false,
                error = descriptionError,
                errorMessage = "Task description is required",
                enabled = isFormEditable,
                onValueChange = {
                    description = it
                    descriptionError = false
                }
            )

            FormDropdown(
                label = "Assigned Staff *",
                value = assignedStaff,
                options = staff,
                placeholder = "Select assigned staff",
                error = assignedStaffError,
                errorMessage = "Please assign a staff member",
                enabled = isFormEditable,
                onSelect = {
                    assignedStaff = it
                    assignedStaffError = false
                }
            )

            FormInput(
                label = "Due Date *",
                value = dueDate,
                placeholder = "DD/MM/YYYY",
                error = dueDateError,
                errorMessage = dueDateErrorMessage,
                enabled = isFormEditable,
                onValueChange = {
                    dueDate = it
                    dueDateError = false
                    dueDateErrorMessage = ""
                }
            )

            FormInput(
                label = "Due Time *",
                value = dueTime,
                placeholder = "HH:MM AM/PM",
                error = dueTimeError,
                errorMessage = dueTimeErrorMessage,
                enabled = isFormEditable,
                onValueChange = {
                    dueTime = it
                    dueTimeError = false
                    dueTimeErrorMessage = ""
                }
            )

            FormDropdown(
                label = "Frequency *",
                value = frequency,
                options = frequencies,
                placeholder = "Select frequency",
                error = frequencyError,
                errorMessage = "Please select a frequency",
                enabled = isFormEditable,
                onSelect = {
                    frequency = it
                    frequencyError = false
                }
            )

            Button(
                onClick = {
                    // Required field validation
                    cleaningAreaError = cleaningArea.isBlank()
                    taskNameError = taskName.isBlank()
                    descriptionError = description.isBlank()
                    assignedStaffError = assignedStaff.isBlank()
                    frequencyError = frequency.isBlank()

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
                    } else if (
                        parsedDate != null &&
                        parsedDate == LocalDate.now() &&
                        !parsedTime.isAfter(LocalTime.now())
                    ) {
                        dueTimeError = true
                        dueTimeErrorMessage = "Due time must be in the future"
                    }

                    val isValid =
                        !cleaningAreaError &&
                                !taskNameError &&
                                !descriptionError &&
                                !assignedStaffError &&
                                !dueDateError &&
                                !dueTimeError &&
                                !frequencyError

                    if (isValid) {
                        onSave(
                            CleaningTaskDraft(
                                cleaningArea = cleaningArea.trim(),
                                taskName = taskName.trim(),
                                description = description.trim(),
                                assignedStaff = assignedStaff,
                                dueDate = dueDate.trim(),
                                dueTime = dueTime.trim(),
                                frequency = frequency
                            )
                        )
                    }
                },
                enabled = isFormEditable,

                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),

                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryBlue
                ),
                shape = MaterialTheme.shapes.medium
            ) {
                Text("Save task")
            }
        }
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = {
                showDeleteConfirmation = false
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
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun FormInput(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    singleLine: Boolean = true,
    error: Boolean = false,
    errorMessage: String = "",
    enabled: Boolean = true
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = singleLine,
            minLines = if (singleLine) 1 else 3,
            isError = error,
            enabled = enabled,
            supportingText = {
                if (error) {
                    Text(errorMessage)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormDropdown(
    label: String,
    value: String,
    options: List<String>,
    placeholder: String,
    onSelect: (String) -> Unit,
    error: Boolean = false,
    errorMessage: String = "",
    enabled: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { if(enabled){ expanded = !expanded }}
        ) {
            OutlinedTextField(
                enabled = enabled,
                value = value,
                onValueChange = {},
                readOnly = true,
                placeholder = { Text(placeholder) },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded)
                },
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth(),
                singleLine = true,
                isError = error,
                supportingText = {
                    if (error) {
                        Text(errorMessage)
                    }
                }
            )

            if (enabled) {
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    options.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                onSelect(option)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}