package com.example.safebite.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.safebite.data.cleaning.CleaningTaskRepository
import com.example.safebite.data.staff.StaffRepository
import com.example.safebite.data.supabase.supabase
import com.example.safebite.model.CleaningTask
import com.example.safebite.model.CleaningTaskStatus
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

class CleaningTaskDetailViewModel : ViewModel() {

    private val taskRepo = CleaningTaskRepository()
    private val staffRepo = StaffRepository()

    var task by mutableStateOf<CleaningTask?>(null)
    var staffName by mutableStateOf("")

    var photoSignedUrl by mutableStateOf<String?>(null)
    // Upload Photo states
    var isUploadingPhoto by mutableStateOf(false)
    var uploadPhotoError by mutableStateOf<String?>(null)
    var uploadPhotoSuccess by mutableStateOf(false)

    // Delete Task states
    var isDeleting by mutableStateOf(false)
    var deleteError by mutableStateOf<String?>(null)
    var deleteSuccess by mutableStateOf(false)

    var isLoading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)

    fun load(taskId: String) {
        viewModelScope.launch {
            isLoading = true
            error = null
            photoSignedUrl = null

            try {
                val loadedTask = taskRepo.getTask(taskId)
                task = loadedTask

                try {
                    val staff = staffRepo.getStaffList()
                        .find { it.id == loadedTask.assignedTo }

                    staffName = staff?.name ?: "Unknown staff"
                } catch (e: Exception) {
                    staffName = "Unknown staff"
                }

                // Generate Signed URL for completion photo
                val photoPath = loadedTask.completionPhotoUrl

                if (!photoPath.isNullOrBlank()) {
                    photoSignedUrl = supabase.storage
                        .from("cleaning-evidence")
                        .createSignedUrl(
                            path = photoPath,
                            expiresIn = 3600.seconds
                        )
                }

            } catch (e: Exception) {
                error = "Could not load cleaning task: ${e.message}"
            } finally {
                isLoading = false
            }
        }
    }


    // Complete task with photo evidence
    fun completeTaskWithPhoto(
        taskId: String,
        photoBytes: ByteArray,
        fileExtension: String = "jpg"
    ) {
        if (isUploadingPhoto) return

        viewModelScope.launch {
            isUploadingPhoto = true
            uploadPhotoError = null
            uploadPhotoSuccess = false

            try {
                // Step 1: Upload photo and update task in Supabase
                val uploadedPhotoPath = taskRepo.completeTaskWithPhoto(
                    taskId = taskId,
                    photoBytes = photoBytes,
                    fileExtension = fileExtension
                )

                // Step 2: Reload the latest task from Supabase
                val updatedTask = taskRepo.getTask(taskId)

                // Verify completed status
                check(updatedTask.status == CleaningTaskStatus.COMPLETED) {
                    "Supabase did not save the task status as COMPLETED."
                }

                // Verify completion photo path
                check(updatedTask.completionPhotoUrl == uploadedPhotoPath) {
                    "Supabase did not save the completion photo path."
                }

                // Update UI state
                task = updatedTask

                // Step 3: Generate signed URL for completion photo
                val photoPath = updatedTask.completionPhotoUrl

                photoSignedUrl = if (!photoPath.isNullOrBlank()) {
                    try {
                        supabase.storage
                            .from("cleaning-evidence")
                            .createSignedUrl(
                                path = photoPath,
                                expiresIn = 3600.seconds
                            )
                    } catch (photoError: Exception) {
                        uploadPhotoError =
                            "Task completed, but photo preview could not be loaded: ${photoError.message}"

                        null
                    }
                } else {
                    null
                }

                // Only mark success after database verification
                uploadPhotoSuccess = true

            } catch (e: Exception) {
                uploadPhotoError =
                    "Could not complete cleaning task: ${e.message}"
            } finally {
                isUploadingPhoto = false
            }
        }
    }

    // Delete an existing cleaning task
    fun deleteTask(taskId: String) {
        if (isDeleting) return

        viewModelScope.launch {
            isDeleting = true
            deleteError = null
            deleteSuccess = false

            try {
                taskRepo.deleteTask(taskId)

                deleteSuccess = true

            } catch (e: Exception) {
                deleteError = "Could not delete cleaning task: ${e.message}"
            } finally {
                isDeleting = false
            }
        }
    }
}
