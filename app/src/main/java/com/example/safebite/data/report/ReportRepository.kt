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
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val CLEANING_TASK_TABLE = "cleaning_tasks"
private const val HYGIENE_REPORT_TABLE = "hygiene_reports"
private const val PROFILES = "profiles"

@Serializable
private data class PerformanceTaskRow(
    @SerialName("assigned_to") val assignedTo: String,
    @SerialName("due_date") val dueDate: String,
    @SerialName("due_time") val dueTime: String? = null,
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
     * A task is overdue when its due date/time has passed and it is not completed.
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
            }
        }.decodeList<PerformanceTaskRow>()

        val tasksByStaff = tasks.groupBy { it.assignedTo }
        val now = LocalDateTime.now()

        return staff.map { member ->
            val memberTasks = tasksByStaff[member.id].orEmpty()
            val completed = memberTasks.count { isCompleted(it.status) }
            val overdue = memberTasks.count { task ->
                !isCompleted(task.status) && isPastDue(task, now)
            }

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
        status?.contains("complete", ignoreCase = true) == true

    private fun isPastDue(task: PerformanceTaskRow, now: LocalDateTime): Boolean {
        val date = runCatching { LocalDate.parse(task.dueDate.take(10)) }.getOrNull()
            ?: return false
        val time = parseDueTime(task.dueTime)
        return LocalDateTime.of(date, time).isBefore(now)
    }

    private fun parseDueTime(value: String?): LocalTime {
        if (value.isNullOrBlank()) return LocalTime.MAX

        val shortValue = value.take(8)
        runCatching { LocalTime.parse(shortValue) }.getOrNull()?.let { return it }

        val twelveHour = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
        runCatching { LocalTime.parse(value.trim(), twelveHour) }.getOrNull()?.let { return it }

        return LocalTime.MAX
    }
}
