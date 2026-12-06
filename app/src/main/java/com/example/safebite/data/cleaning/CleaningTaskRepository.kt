
package com.example.safebite.data.cleaning

import com.example.safebite.data.supabase.supabase
import com.example.safebite.model.CleaningTask
import com.example.safebite.model.CleaningTaskStatus
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant.now
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

private val DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/uuuu")
private val TIME_FORMATTER = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)

@Serializable
private data class CleaningTaskInsert(
    @SerialName("cleaning_area") val cleaningArea: String,
    @SerialName("task_name") val taskName: String, val description: String,
    @SerialName("assigned_to") val assignedTo: String,
    @SerialName("due_date") val dueDate: String,
    @SerialName("due_time") val dueTime: String,
    val status: String,
    @SerialName("created_by") val createdBy: String?
)

@Serializable
private data class CleaningTaskUpdate(
    @SerialName("cleaning_area") val cleaningArea: String,
    @SerialName("task_name") val taskName: String,
    val description: String,
    @SerialName("assigned_to") val assignedTo: String,
    @SerialName("due_date") val dueDate: String,
    @SerialName("due_time") val dueTime: String,
    val status: String,
    @SerialName("updated_at") val updatedAt: String
)

@Serializable
private data class CleaningTaskStatusUpdate(
    val status: String,
    @SerialName("updated_at") val updatedAt: String
)

@Serializable
private data class CleaningTaskCompleteUpdate(
    @SerialName("completion_photo_url")
    val completionPhotoUrl: String,

    val status: String,

    @SerialName("completed_at")
    val completedAt: String,

    @SerialName("updated_at")
    val updatedAt: String
)

class CleaningTaskRepository {

    // Get all cleaning tasks
    suspend fun allTasks(): List<CleaningTask> =
        supabase.from("cleaning_tasks").select {
            order("due_date", Order.ASCENDING)
        }.decodeList()

    // Get one cleaning task by ID
    suspend fun getTask(id: String): CleaningTask =
        supabase.from("cleaning_tasks").select {
            filter {
                eq("id", id)
            }
        }.decodeSingle()

    // Get tasks assigned to a specific staff member
    suspend fun getMyTasks(staffId: String): List<CleaningTask> =
        supabase.from("cleaning_tasks").select {
            filter {
                eq("assigned_to", staffId)
            }
            order("due_date", Order.ASCENDING)
        }.decodeList()

    // Create a new cleaning task
    suspend fun createTask(
        cleaningArea: String,
        taskName: String,
        description: String,
        assignedTo: String,
        dueDate: String,
        dueTime: String,
        createdBy: String
    ): String {
        require(createdBy.isNotBlank()) {
            "Creator ID is required"
        }

        require(cleaningArea.isNotBlank()) {
            "Cleaning area is required"
        }

        require(taskName.isNotBlank()) {
            "Task name is required"
        }

        require(description.isNotBlank()) {
            "Task description is required"
        }

        require(assignedTo.isNotBlank()) {
            "Assigned staff is required"
        }

        // Convert DD/MM/YYYY to YYYY-MM-DD
        val formattedDate = LocalDate.parse(
            dueDate.trim(),
            DATE_FORMATTER
        ).toString()

        // Convert 12-hour time to 24-hour time
        val formattedTime = LocalTime.parse(
            dueTime.trim().uppercase(Locale.ENGLISH),
            TIME_FORMATTER
        ).format(DateTimeFormatter.ofPattern("HH:mm:ss"))

        val createdTask = supabase.from("cleaning_tasks").insert(
            CleaningTaskInsert(
                cleaningArea = cleaningArea.trim(),
                taskName = taskName.trim(),
                description = description.trim(),
                assignedTo = assignedTo,
                dueDate = formattedDate,
                dueTime = formattedTime,
                status = "PENDING",
                createdBy = createdBy
            )
        ) {
            select()
        }.decodeSingle<CleaningTask>()

        return createdTask.id
    }

    // Update an existing cleaning task
    suspend fun updateTask(
        id: String,
        cleaningArea: String,
        taskName: String,
        description: String,
        assignedTo: String,
        dueDate: String,
        dueTime: String
    ) {
        require(cleaningArea.isNotBlank()) {
            "Cleaning area is required"
        }

        require(taskName.isNotBlank()) {
            "Task name is required"
        }

        require(description.isNotBlank()) {
            "Task description is required"
        }

        require(assignedTo.isNotBlank()) {
            "Assigned staff is required"
        }

        val formattedDate = LocalDate.parse(
            dueDate.trim(),
            DATE_FORMATTER
        ).toString()

        val formattedTime = LocalTime.parse(
            dueTime.trim().uppercase(Locale.ENGLISH),
            TIME_FORMATTER
        ).format(DateTimeFormatter.ofPattern("HH:mm:ss"))

        val newDueDateTime = LocalDate.parse(formattedDate)
            .atTime(LocalTime.parse(formattedTime))

        val newStatus = if (newDueDateTime.isAfter(LocalDateTime.now())) {
            "PENDING"
        } else {
            "OVERDUE"
        }

        supabase.from("cleaning_tasks").update(
            CleaningTaskUpdate(
                cleaningArea = cleaningArea.trim(),
                taskName = taskName.trim(),
                description = description.trim(),
                assignedTo = assignedTo,
                dueDate = formattedDate,
                dueTime = formattedTime,
                updatedAt = now().toString(),
                status = newStatus
            )
        ) {
            filter {
                eq("id", id)
            }
        }
    }

    // Update cleaning task status
    suspend fun updateTaskStatus(
        id: String,
        status: String
    ) {
        supabase.from("cleaning_tasks").update(
            CleaningTaskStatusUpdate(
                status = status,
                updatedAt = now().toString()
            )
        ) {
            filter {
                eq("id", id)
            }
        }
    }

    // Delete an existing cleaning task
    suspend fun deleteTask(id: String) {
        require(id.isNotBlank()) {
            "Cleaning task ID is required"
        }

        supabase.from("cleaning_tasks").delete {
            filter {
                eq("id", id)
            }
        }
    }

    // Upload completion photo and mark task as completed
    suspend fun completeTaskWithPhoto(
        taskId: String,
        photoBytes: ByteArray,
        fileExtension: String = "jpg"
    ): String {

        require(taskId.isNotBlank()) {
            "Cleaning task ID is required"
        }

        require(photoBytes.isNotEmpty()) {
            "Photo file is empty"
        }

        val extension = fileExtension
            .trim()
            .lowercase()
            .removePrefix(".")

        require(extension in listOf("jpg", "jpeg", "png", "webp")) {
            "Unsupported photo format"
        }

        // Generate unique storage path
        val photoPath = "$taskId/${UUID.randomUUID()}.$extension"

        // Upload photo to Supabase Storage
        supabase.storage
            .from("cleaning-evidence")
            .upload(photoPath, photoBytes) {
                upsert = false
            }

        // Update cleaning task in Supabase
        val now = java.time.Instant.now().toString()

        val updatedTask = supabase.from("cleaning_tasks").update(
            CleaningTaskCompleteUpdate(
                completionPhotoUrl = photoPath,
                status = "COMPLETED",
                completedAt = now,
                updatedAt = now
            )
        ) {
            select()
            filter {
                eq("id", taskId)
            }
        }.decodeSingle<CleaningTask>()

        // Verify the database update
        check(updatedTask.status == CleaningTaskStatus.COMPLETED) {
            "Cleaning task was not updated to COMPLETED."
        }

        check(updatedTask.completionPhotoUrl == photoPath) {
            "Completion photo path was not saved."
        }

        return photoPath
    }

}
