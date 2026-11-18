package com.example.safebite.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CleaningTask(
    val id: String,
    @SerialName("cleaning_area") val cleaningArea: String,
    @SerialName("task_name") val taskName: String,
    @SerialName("assigned_to") val assignedTo: String,
    val description: String?= null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("due_date") val dueDate: String,
    @SerialName("due_time") val dueTime: String,
    val frequency: CleaningFrequency,
    val status: CleaningTaskStatus,
    @SerialName("completion_photo_url") val completionPhotoUrl: String? = null
)

@Serializable
enum class CleaningFrequency {
    @SerialName("One-time") ONE_TIME,
    @SerialName("Daily") DAILY,
    @SerialName("Weekly") WEEKLY,
    @SerialName("Monthly") MONTHLY
}

@Serializable
enum class CleaningTaskStatus {
    PENDING,
    IN_PROGRESS,
    COMPLETED
}