
package com.example.safebite.ui.screen.cleaning.staff

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.safebite.ui.components.*
import com.example.safebite.ui.screen.cleaning.manager.CleaningTaskManagerCard
import com.example.safebite.ui.theme.*
import com.example.safebite.viewmodel.CleaningTaskViewModel

@Composable
fun StaffCleaningTaskListScreen(
    userId: String,
    staffId: String,
    onOpenTask: (String) -> Unit,
    viewModel: CleaningTaskViewModel = viewModel()
) {
    LaunchedEffect(staffId) {
        viewModel.loadTasks(
            isManager = false,
            userId = staffId
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    text = "View your assigned cleaning tasks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            item {
                OutlinedTextField(
                    value = viewModel.search,
                    onValueChange = { viewModel.search = it },
                    placeholder = {
                        Text("Search task or cleaning area")
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                ScrollableFilterChipRow(
                    options = viewModel.statusFilters,
                    selected = viewModel.statusFilter,
                    onSelect = { viewModel.statusFilter = it }
                )
            }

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
                        EmptyBox("No assigned cleaning tasks found")
                    }
                }

                else -> {
                    items(
                        items = viewModel.filteredTasks,
                        key = { it.id }
                    ) { task ->
                        CleaningTaskManagerCard(
                            task = task,
                            staffName = "Assigned to you",
                            displayStatus = viewModel.displayStatus(task),
                            onClick = {
                                onOpenTask(task.id)
                            }
                        )
                    }
                }
            }
        }
    }
}