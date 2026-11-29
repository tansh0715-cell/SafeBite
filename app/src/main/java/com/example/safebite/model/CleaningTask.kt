package com.example.safebite.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CleaningTask(
    val id: String,
    @SerialName("cleaning_area") val cleaningArea: String,
    @SerialName("task_name") val taskName: String,
    @SerialName("assigned_to") val assignedTo: String,
    @SerialName("completed_at") val completedAt: String? = null,
    val description: String?= null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("due_date") val dueDate: String,
    @SerialName("due_time") val dueTime: String,
    val status: CleaningTaskStatus,
    @SerialName("completion_photo_url") val completionPhotoUrl: String? = null
)

@Serializable
enum class CleaningTaskStatus {
    PENDING,
    OVERDUE,
    COMPLETED
}