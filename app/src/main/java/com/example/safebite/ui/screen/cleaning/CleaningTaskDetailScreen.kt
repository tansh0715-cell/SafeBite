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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.example.safebite.model.CleaningTask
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
            isManager = isManager,
            onBack = onBack
        )
    }
}

@Composable
fun CleaningTaskDetailScreen(
    task: CleaningTask,
    staffName: String,
    isManager: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {},
    onUploadPhoto: () -> Unit = {},
    onComplete: () -> Unit = {}
) {
    var showPhotoError by remember(task.id) { mutableStateOf(false) }


    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Fixed header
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
                displayStatus = task.status.name
            )

            if (isManager) {
                ManagerCompletionEvidenceCard(
                    task = task,
                    hasPhotoPreview = task.completionPhotoUrl != null,
                    completedByName = "Ahmad Faiz bin Rahman",
                    completedAtText = "19 Nov 2026 · 10:30"
                )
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
        }
    }

}
