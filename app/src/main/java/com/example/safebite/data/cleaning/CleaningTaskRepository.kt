
package com.example.safebite.data.cleaning

import com.example.safebite.data.supabase.supabase
import com.example.safebite.model.CleaningTask
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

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
    @SerialName("due_time")
    val dueTime: String,
    @SerialName("updated_at") val updatedAt: String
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
        createdBy: String? = null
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

        supabase.from("cleaning_tasks").insert(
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
        )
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

        supabase.from("cleaning_tasks").update(
            CleaningTaskUpdate(
                cleaningArea = cleaningArea.trim(),
                taskName = taskName.trim(),
                description = description.trim(),
                assignedTo = assignedTo,
                dueDate = formattedDate,
                dueTime = formattedTime,
                updatedAt = java.time.Instant.now().toString()
            )
        ) {
            filter {
                eq("id", id)
            }
        }
    }
}
