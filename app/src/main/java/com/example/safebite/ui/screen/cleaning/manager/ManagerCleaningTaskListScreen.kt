package com.example.safebite.ui.screen.cleaning.manager

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.safebite.ui.components.*
import com.example.safebite.ui.theme.*
import com.example.safebite.viewmodel.CleaningTaskViewModel
import kotlinx.coroutines.delay

@Composable
fun ManagerCleaningTaskListScreen(
    userId: String,
    onAddTask: () -> Unit,
    onOpenTask: (String) -> Unit,
    showTaskSuccess: Boolean,
    remainingSeconds: Int,
    onEditCreatedTask: () -> Unit,
    onDeleteCreatedTask: () -> Unit,
    onDeleteDialogVisibilityChanged: (Boolean) -> Unit = {},
    viewModel: CleaningTaskViewModel = viewModel()
) {
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(viewModel.newlyCreatedTaskId) {
        if (viewModel.newlyCreatedTaskId != null) {
            delay(2500)

            viewModel.newlyCreatedTaskId = null
        }
    }

    LaunchedEffect(Unit) {
        viewModel.loadTasks(
            isManager = true,
            userId = userId
        )
    }

    LaunchedEffect(viewModel.newlyCreatedTaskId) {
        val newTaskId = viewModel.newlyCreatedTaskId
            ?: return@LaunchedEffect

        // Wait for the task list to refresh
        delay(300)

        val taskIndex = viewModel.filteredTasks.indexOfFirst {
            it.id == newTaskId
        }

        if (taskIndex >= 0) {
            // 3 header items:
            // Description, Search Bar, Status Filter
            val headerCount = if (showTaskSuccess && remainingSeconds > 0) {
                4
            } else {
                3
            }

            listState.animateScrollToItem(
                index = taskIndex + headerCount
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
    ) {
        // Page Content
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 100.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                // Description
                item {
                    Text(
                        text = "Manage cleaning schedules and assignments.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                // Search Bar
                item {
                    OutlinedTextField(
                        value = viewModel.search,
                        onValueChange = { viewModel.search = it },
                        placeholder = {
                            Text("Search task or cleaning area")
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Filled.Search,
                                contentDescription = null
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Status Filter
                item {
                    FilterChipRow(
                        options = viewModel.statusFilters,
                        selected = viewModel.statusFilter,
                        onSelect = { viewModel.statusFilter = it }
                    )
                }

                // Success notification
                if (showTaskSuccess && remainingSeconds > 0) {
                    item {
                        TaskSuccessNotification(
                            remainingSeconds = remainingSeconds,
                            onEdit = onEditCreatedTask,
                            onDelete = {
                                showDeleteConfirmation = true
                                onDeleteDialogVisibilityChanged(true)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Task List
                when {
                    viewModel.isLoading -> {
                        item {
                            ListLoading()
                        }
                    }

                    viewModel.error != null -> {
                        item {
                            ErrorBox(viewModel.error!!) {
                                viewModel.loadTasks(
                                    isManager = true,
                                    userId = userId
                                )
                            }
                        }
                    }

                    viewModel.filteredTasks.isEmpty() -> {
                        item {
                            EmptyBox("No cleaning tasks found")
                        }
                    }

                    else -> {
                        items(
                            viewModel.filteredTasks,
                            key = { it.id }
                        ) { task ->
                            CleaningTaskManagerCard(
                                task = task,
                                staffName = viewModel.staffName(task.assignedTo),
                                displayStatus = viewModel.displayStatus(task),
                                isHighlighted = task.id == viewModel.newlyCreatedTaskId,
                                onClick = {
                                    onOpenTask(task.id)
                                }
                            )
                        }
                    }
                }
            }

        //Add Task button
        ExtendedFloatingActionButton(
            onClick = onAddTask,
            containerColor = PrimaryBlue,
            contentColor = BackgroundWhite,
            icon = {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = null
                )
            },
            text = {
                Text("Add task")
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = {
                showDeleteConfirmation = false
                onDeleteDialogVisibilityChanged(false)
            },
            title = {
                Text("Delete Temporary Draft?")
            },
            text = {
                Text(
                    "Are you sure you want to delete this newly created task?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmation = false
                        onDeleteDialogVisibilityChanged(false)
                        onDeleteCreatedTask()
                    }
                ) {
                    Text(
                        "Delete",
                        color = ErrorRed
                    )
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
}