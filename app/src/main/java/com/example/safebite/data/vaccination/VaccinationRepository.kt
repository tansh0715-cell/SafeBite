package com.example.safebite.data.vaccination

import com.example.safebite.data.supabase.supabase
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate

@Serializable
data class StaffName(val name: String)

@Serializable
data class Vaccination(
    val id: String,
    @SerialName("staff_id") val staffId: String,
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
    REJECTED("Rejected")
}

fun Vaccination.displayStatus(today: LocalDate = LocalDate.now()): CertStatus =
    when (approvalStatus) {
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

@Serializable
private data class VaccinationInsert(
    @SerialName("staff_id") val staffId: String,
    @SerialName("certificate_number") val certificateNumber: String,
    @SerialName("vaccination_date") val vaccinationDate: String,
    @SerialName("expiry_date") val expiryDate: String,
    @SerialName("document_url") val documentUrl: String,
    @SerialName("approval_status") val approvalStatus: String
)

@Serializable
private data class VaccinationRenew(
    @SerialName("certificate_number") val certificateNumber: String,
    @SerialName("vaccination_date") val vaccinationDate: String,
    @SerialName("expiry_date") val expiryDate: String,
    @SerialName("document_url") val documentUrl: String,
    @SerialName("approval_status") val approvalStatus: String,
    @SerialName("rejection_reason") val rejectionReason: String?,
    @SerialName("reviewed_by") val reviewedBy: String?,
    @SerialName("reviewed_at") val reviewedAt: String?,
    @SerialName("uploaded_at") val uploadedAt: String
)

@Serializable
private data class VaccinationReview(
    @SerialName("approval_status") val approvalStatus: String,
    @SerialName("rejection_reason") val rejectionReason: String?,
    @SerialName("reviewed_by") val reviewedBy: String,
    @SerialName("reviewed_at") val reviewedAt: String
)

private const val TABLE = "vaccinations"
private const val BUCKET = "vaccination-docs"

// Two foreign keys point to profiles (staff_id and reviewed_by), so name the one we want.
private val WITH_STAFF_NAME = Columns.raw("*, profiles!vaccinations_staff_id_fkey(name)")

class VaccinationRepository {

    suspend fun myRecords(staffId: String): List<Vaccination> =
        supabase.from(TABLE).select(WITH_STAFF_NAME) {
            filter { eq("staff_id", staffId) }
            order("uploaded_at", Order.DESCENDING)
        }.decodeList()

    suspend fun allRecords(): List<Vaccination> =
        supabase.from(TABLE).select(WITH_STAFF_NAME) {
            order("uploaded_at", Order.DESCENDING)
        }.decodeList()

    suspend fun getRecord(id: String): Vaccination =
        supabase.from(TABLE).select(WITH_STAFF_NAME) {
            filter { eq("id", id) }
        }.decodeSingle()

    /** Uploads the photo and returns its public link. */
    suspend fun uploadDocument(staffId: String, bytes: ByteArray, extension: String): String {
        val path = "$staffId/${System.currentTimeMillis()}.$extension"
        val bucket = supabase.storage.from(BUCKET)
        bucket.upload(path, bytes) { upsert = false }
        return bucket.publicUrl(path)
    }

    suspend fun submit(
        staffId: String,
        certificateNumber: String,
        vaccinationDate: LocalDate,
        expiryDate: LocalDate,
        documentUrl: String
    ) {
        supabase.from(TABLE).insert(
            VaccinationInsert(
                staffId = staffId,
                certificateNumber = certificateNumber,
                vaccinationDate = vaccinationDate.toString(),
                expiryDate = expiryDate.toString(),
                documentUrl = documentUrl,
                approvalStatus = "pending"
            )
        )
    }

    /** Renewing sends the record back to Pending until the manager checks it again. */
    suspend fun renew(
        id: String,
        certificateNumber: String,
        vaccinationDate: LocalDate,
        expiryDate: LocalDate,
        documentUrl: String
    ) {
        supabase.from(TABLE).update(
            VaccinationRenew(
                certificateNumber = certificateNumber,
                vaccinationDate = vaccinationDate.toString(),
                expiryDate = expiryDate.toString(),
                documentUrl = documentUrl,
                approvalStatus = "pending",
                rejectionReason = null,
                reviewedBy = null,
                reviewedAt = null,
                uploadedAt = Instant.now().toString()
            )
        ) { filter { eq("id", id) } }
    }

    suspend fun approve(id: String, managerId: String) {
        supabase.from(TABLE).update(
            VaccinationReview("approved", null, managerId, Instant.now().toString())
        ) { filter { eq("id", id) } }
    }

    suspend fun reject(id: String, managerId: String, reason: String) {
        supabase.from(TABLE).update(
            VaccinationReview("rejected", reason, managerId, Instant.now().toString())
        ) { filter { eq("id", id) } }
    }

    suspend fun delete(id: String) {
        supabase.from(TABLE).delete { filter { eq("id", id) } }
    }
}
