package com.example.safebite.data.hygiene

import com.example.safebite.data.supabase.supabase
import com.example.safebite.model.HygieneReport
import com.example.safebite.model.HygieneReportStatus
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val TABLE = "hygiene_reports"
private const val BUCKET = "hygiene-photos"

// The table has one foreign key to profiles, so this embed returns the reporter's name.
private val WITH_STAFF_NAME = Columns.raw("*, profiles!hygiene_reports_profile_id_fkey(name)")

@Serializable
private data class HygieneReportInsert(
    @SerialName("profile_id") val staffId: String,
    @SerialName("problem_type") val problemType: String,
    val description: String,
    @SerialName("photo_url") val photoUrl: String?
)

@Serializable
private data class HygieneStatusUpdate(
    @SerialName("problem_status") val problemStatus: String
)

@Serializable
private data class HygieneActionUpdate(
    @SerialName("problem_status") val problemStatus: String,
    @SerialName("corrective_action") val correctiveAction: String
)

class HygieneReportRepository {

    /** Manager view: every report. Staff view: only reports submitted by that staff member. */
    suspend fun getReports(staffId: String? = null): List<HygieneReport> {
        return if (staffId == null) {
            supabase.from(TABLE).select(WITH_STAFF_NAME) {
                order("submit_date", Order.DESCENDING)
            }.decodeList()
        } else {
            supabase.from(TABLE).select(WITH_STAFF_NAME) {
                filter { eq("profile_id", staffId) }
                order("submit_date", Order.DESCENDING)
            }.decodeList()
        }
    }

    suspend fun getReport(reportId: String): HygieneReport =
        supabase.from(TABLE).select(WITH_STAFF_NAME) {
            filter { eq("report_id", reportId) }
        }.decodeSingle()

    suspend fun submitReport(
        staffId: String,
        problemType: String,
        description: String,
        photoUrl: String?
    ) {
        supabase.from(TABLE).insert(
            HygieneReportInsert(
                staffId = staffId,
                problemType = problemType,
                description = description,
                photoUrl = photoUrl
            )
        )
    }

    /** Uploads an optional photo and returns its public URL. */
    suspend fun uploadPhoto(staffId: String, bytes: ByteArray, extension: String): String {
        val path = "$staffId/${System.currentTimeMillis()}.$extension"
        val bucket = supabase.storage.from(BUCKET)
        bucket.upload(path, bytes) { upsert = false }
        return bucket.publicUrl(path)
    }

    /** Moves a New report to Under Review. Reports that are already further along are untouched. */
    suspend fun markUnderReview(reportId: String) {
        supabase.from(TABLE).update(
            HygieneStatusUpdate(HygieneReportStatus.UNDER_REVIEW)
        ) {
            filter {
                eq("report_id", reportId)
                eq("problem_status", HygieneReportStatus.NEW)
            }
        }
    }

    /** Stores the corrective action and closes the report. */
    suspend fun markActionTaken(reportId: String, correctiveAction: String) {
        supabase.from(TABLE).update(
            HygieneActionUpdate(
                problemStatus = HygieneReportStatus.ACTION_TAKEN,
                correctiveAction = correctiveAction
            )
        ) {
            filter { eq("report_id", reportId) }
        }
    }
}
