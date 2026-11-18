package com.example.safebite.ui.screen.cleaning

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.safebite.model.CleaningTask
import com.example.safebite.ui.components.cleaning.CleaningTaskInfoCard
import com.example.safebite.ui.components.ErrorBox
import com.example.safebite.ui.components.LoadingBox
import com.example.safebite.ui.components.SubScreenTopBar
import com.example.safebite.ui.components.cleaning.StaffCompletionEvidenceCard
import com.example.safebite.ui.components.cleaning.ManagerCompletionEvidenceCard
import com.example.safebite.ui.components.cleaning.TaskModificationWindow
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
                onUploadPhoto = onUploadPhoto
            )

            Button(
                onClick = onComplete,
                enabled = task.completionPhotoUrl != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text("Mark as Completed")
            }
        }
    }
}
