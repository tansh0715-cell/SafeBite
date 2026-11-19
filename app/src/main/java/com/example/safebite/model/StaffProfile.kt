package com.example.safebite.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A staff member (one row of the profiles table). */
@Serializable
data class StaffProfile(
    val id: String,
    val name: String,
    val email: String? = null,
    val role: String,
    val status: String,
    @SerialName("ic_number") val icNumber: String? = null,
    val phone: String? = null,
    @SerialName("work_area") val workArea: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

/** Number of completed and pending cleaning tasks for one staff member. */
data class TaskCount(
    val completed: Int = 0,
    val pending: Int = 0
)

val WORK_AREAS = listOf("Kitchen", "Food Prep", "Storage", "Front Counter", "Dining Area")