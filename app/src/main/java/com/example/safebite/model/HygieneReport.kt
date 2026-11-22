package com.example.safebite.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

const val HYGIENE_DESCRIPTION_MIN_LENGTH = 10
const val HYGIENE_DESCRIPTION_MAX_LENGTH = 500
const val HYGIENE_CORRECTIVE_ACTION_MIN_LENGTH = 10
const val HYGIENE_CORRECTIVE_ACTION_MAX_LENGTH = 500
const val HYGIENE_PHOTO_MAX_BYTES = 5 * 1024 * 1024

/** The fixed list of hygiene problem types used by the form and the database. */
val HYGIENE_PROBLEM_TYPES = listOf(
    "Pest Infestation",
    "Improper Food Handling",
    "Poor Personal Hygiene",
    "Improper Food Storage",
    "Dirty Equipment/ Utensils",
    "Poor Environmental Cleanliness",
    "Other"
)

object HygieneReportStatus {
    const val NEW = "New"
    const val UNDER_REVIEW = "Under Review"
    const val ACTION_TAKEN = "Action Taken"

    val options = listOf(NEW, UNDER_REVIEW, ACTION_TAKEN)
}

@Serializable
data class HygieneReport(
    @SerialName("report_id") val reportId: String,
    @SerialName("profile_id") val staffId: String,
    @SerialName("problem_type") val problemType: String,
    val description: String,
    @SerialName("photo_url") val photoUrl: String? = null,
    @SerialName("submit_date") val submitDate: String,
    @SerialName("problem_status") val problemStatus: String,
    @SerialName("corrective_action") val correctiveAction: String? = null,
    @SerialName("profiles") val staff: StaffName? = null
) {
    val staffName: String get() = staff?.name ?: "Unknown staff"
}
