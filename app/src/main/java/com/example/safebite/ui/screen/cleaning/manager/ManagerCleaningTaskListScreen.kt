package com.example.safebite.ui.screen.cleaning.manager

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.safebite.ui.components.*
import com.example.safebite.ui.theme.*
import com.example.safebite.viewmodel.CleaningTaskViewModel

@Composable
fun ManagerCleaningTaskListScreen(
    userId: String,
    onAddTask: () -> Unit,
    onOpenTask: (String) -> Unit,
    viewModel: CleaningTaskViewModel = viewModel()
) {
    LaunchedEffect(Unit) {
        viewModel.loadTasks(
            isManager = true,
            userId = userId
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
    ) {
        // Page Content
        LazyColumn(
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
                    ScrollableFilterChipRow(
                        options = viewModel.statusFilters,
                        selected = viewModel.statusFilter,
                        onSelect = { viewModel.statusFilter = it }
                    )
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
                                onClick = {
                                    onOpenTask(task.id)
                                }
                            )
                        }
                    }
                }
            }

        // Keep the original Add Task button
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
}