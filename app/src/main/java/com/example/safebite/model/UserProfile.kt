package com.example.safebite.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The logged-in user (one row of the profiles table). */
@Serializable
data class UserProfile(
    val id: String,
    val name: String,
    val email: String? = null,
    val role: String,
    val status: String,
    @SerialName("ic_number") val icNumber: String? = null,
    val phone: String? = null,
    @SerialName("work_area") val workArea: String? = null,
    @SerialName("must_change_password") val mustChangePassword: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null
) {
    fun toUserRole(): UserRole =
        if (role == "manager") UserRole.MANAGER else UserRole.STAFF
}