package com.example.safebite.data.report

import com.example.safebite.data.supabase.supabase
import com.example.safebite.model.HygieneIssueRow
import com.example.safebite.model.StaffPerformanceRow
import com.example.safebite.model.StaffProfile
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.ZoneId

private const val CLEANING_TASK_TABLE = "cleaning_tasks"
private const val HYGIENE_REPORT_TABLE = "hygiene_reports"
private const val PROFILES = "profiles"

@Serializable
private data class PerformanceTaskRow(
    @SerialName("assigned_to") val assignedTo: String,
    @SerialName("due_date") val dueDate: String,
    val status: String? = null
)

@Serializable
private data class HygieneSummaryRow(
    @SerialName("report_id") val reportId: String,
    @SerialName("problem_type") val problemType: String,
    @SerialName("submit_date") val submitDate: String,
    @SerialName("problem_status") val problemStatus: String
)

class ReportRepository {

    /**
     * Builds the staff performance summary from tasks whose due date is inside the period.
     * Completed and overdue counts use the status stored in the database.
     */
    suspend fun getStaffPerformance(
        startDate: LocalDate,
        endDate: LocalDate
    ): List<StaffPerformanceRow> {
        val staff = supabase.from(PROFILES).select {
            filter { eq("role", "staff") }
            order("name", Order.ASCENDING)
        }.decodeList<StaffProfile>()

        val tasks = supabase.from(CLEANING_TASK_TABLE).select {
            filter {
                gte("due_date", startDate.toString())
                lte("due_date", endDate.toString())
                neq("status","PENDING")
            }
        }.decodeList<PerformanceTaskRow>()

        val tasksByStaff = tasks.groupBy { it.assignedTo }

        return staff.map { member ->
            val memberTasks = tasksByStaff[member.id].orEmpty()
            val completed = memberTasks.count { isCompleted(it.status) }
            val overdue = memberTasks.count { isOverdue(it.status) }

            StaffPerformanceRow(
                staffId = member.id,
                name = member.name,
                workArea = member.workArea,
                totalTasks = memberTasks.size,
                completedTasks = completed,
                overdueTasks = overdue
            )
        }
    }

    suspend fun getHygieneIssues(
        startDate: LocalDate,
        endDate: LocalDate
    ): List<HygieneIssueRow> {
        val zone = ZoneId.systemDefault()
        val start = startDate.atStartOfDay(zone).toOffsetDateTime().toString()
        val endExclusive = endDate.plusDays(1).atStartOfDay(zone).toOffsetDateTime().toString()

        val rows = supabase.from(HYGIENE_REPORT_TABLE).select {
            filter {
                gte("submit_date", start)
                lt("submit_date", endExclusive)
            }
            order("submit_date", Order.DESCENDING)
        }.decodeList<HygieneSummaryRow>()

        return rows.map { row ->
            HygieneIssueRow(
                reportId = row.reportId,
                problemType = row.problemType,
                submitDate = row.submitDate,
                status = row.problemStatus
            )
        }
    }

    private fun isCompleted(status: String?): Boolean =
        status?.trim()?.equals("COMPLETED", ignoreCase = true) == true

    private fun isOverdue(status: String?): Boolean =
        status?.trim()?.equals("OVERDUE", ignoreCase = true) == true
}
