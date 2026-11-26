package com.example.safebite.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
data class StaffName(val name: String)

@Serializable
data class Vaccination(
    val id: String,
    @SerialName("profile_id") val staffId: String,
    @SerialName("certificate_number") val certificateNumber: String,
    @SerialName("vaccination_date") val vaccinationDate: String,
    @SerialName("expiry_date") val expiryDate: String,
    @SerialName("document_url") val documentUrl: String,
    @SerialName("approval_status") val approvalStatus: String,
    @SerialName("rejection_reason") val rejectionReason: String? = null,
    @SerialName("uploaded_at") val uploadedAt: String? = null,
    @SerialName("reviewed_by") val reviewedBy: String? = null,
    @SerialName("reviewed_at") val reviewedAt: String? = null,
    @SerialName("profiles") val staff: StaffName? = null
) {
    val staffName: String get() = staff?.name ?: "Unknown staff"
}

/** What the user sees on screen. */
enum class CertStatus(val label: String) {
    PENDING("Pending"),
    VALID("Valid"),
    EXPIRING("Expiring Soon"),
    EXPIRED("Expired"),
    REJECTED("Rejected"),
    REPLACED("Old record")
}

/**
 * isLatest = false means the staff already submitted a newer record,
 * so this one is only kept as history.
 */
fun Vaccination.displayStatus(isLatest: Boolean = true, today: LocalDate = LocalDate.now()): CertStatus =
    if (!isLatest && approvalStatus == "approved") CertStatus.REPLACED
    else when (approvalStatus) {
        "pending" -> CertStatus.PENDING
        "rejected" -> CertStatus.REJECTED
        else -> {
            val expiry = LocalDate.parse(expiryDate.take(10))
            when {
                expiry.isBefore(today) -> CertStatus.EXPIRED
                !expiry.isAfter(today.plusDays(30)) -> CertStatus.EXPIRING
                else -> CertStatus.VALID
            }
        }
    }