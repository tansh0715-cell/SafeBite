package com.example.safebite.ui.screen.cleaning.manager

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.safebite.ui.components.SubScreenTopBar
import com.example.safebite.ui.theme.*
import kotlinx.coroutines.delay


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCleaningTaskScreen(
    onBack: () -> Unit,
    onSave: () -> Unit = {}
) {
    var cleaningArea by remember { mutableStateOf("") }
    var taskName by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var assignedStaff by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf("13/11/2026") }
    var dueTime by remember { mutableStateOf("09:00 AM") }
    var frequency by remember { mutableStateOf("") }

    // Popup state
    var showSuccessDialog by remember { mutableStateOf(false) }
    var remainingSeconds by remember { mutableIntStateOf(60) }

    // Demo countdown
    LaunchedEffect(showSuccessDialog) {
        if (showSuccessDialog) {
            while (remainingSeconds > 0) {
                delay(1000L)
                remainingSeconds--
            }

            // Automatically return to Manager Task List
            showSuccessDialog = false
            onBack()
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
            .background(BackgroundLight)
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
                onSelect = { cleaningArea = it }
            )

            FormInput(
                label = "Task Name *",
                value = taskName,
                placeholder = "Enter task name",
                onValueChange = { taskName = it }
            )

            FormInput(
                label = "Task Description *",
                value = description,
                placeholder = "Enter task description",
                onValueChange = { description = it },
                singleLine = false
            )

            FormDropdown(
                label = "Assigned Staff *",
                value = assignedStaff,
                options = staff,
                placeholder = "Select assigned staff",
                onSelect = { assignedStaff = it }
            )

            FormInput(
                label = "Due Date *",
                value = dueDate,
                placeholder = "DD/MM/YYYY",
                onValueChange = { dueDate = it }
            )

            FormInput(
                label = "Due Time *",
                value = dueTime,
                placeholder = "HH:MM AM",
                onValueChange = { dueTime = it }
            )

            FormDropdown(
                label = "Frequency *",
                value = frequency,
                options = frequencies,
                placeholder = "Select frequency",
                onSelect = { frequency = it }
            )

            Button(
                onClick = {
                    remainingSeconds = 60
                    showSuccessDialog = true
                },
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

    // Success Popup
    if (showSuccessDialog) {
        val progress = remainingSeconds / 60f
        val minutes = remainingSeconds / 60
        val seconds = remainingSeconds % 60
        val timeText = "%02d:%02d".format(minutes, seconds)

        Dialog(
            onDismissRequest = {
                // Prevent accidental dismissal
            }
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {

                    // Success icon and message
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(44.dp)
                        )

                        Text(
                            text = "Task Created Successfully!",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "You can edit or delete this task within 60 seconds.",
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    HorizontalDivider()

                    // Countdown
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Time remaining",
                            color = TextSecondary
                        )

                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (remainingSeconds <= 10)
                                ErrorRed
                            else
                                PrimaryBlue
                        )
                    }

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        color = if (remainingSeconds <= 10)
                            ErrorRed
                        else
                            PrimaryBlue,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )

                    // Edit and Delete buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                // Close popup and return to existing form
                                showSuccessDialog = false
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Edit")
                        }

                        Button(
                            onClick = {
                                // Prototype: simulate deletion
                                showSuccessDialog = false
                                onBack()
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ErrorRed
                            )
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Delete")
                        }
                    }

                    Text(
                        text = "After the time expires, you will return to the cleaning task list.",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun FormInput(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    singleLine: Boolean = true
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
            minLines = if (singleLine) 1 else 3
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
    onSelect: (String) -> Unit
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
            onExpandedChange = { expanded = !expanded }
        ) {
            OutlinedTextField(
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
                singleLine = true
            )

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