package com.example.safebite.model

import java.time.LocalDate
import java.time.LocalDateTime

enum class ReportType(val label: String) {
    STAFF_PERFORMANCE("Staff performance summary"),
    HYGIENE_ISSUES("Total hygiene issue report")
}

data class StaffPerformanceRow(
    val staffId: String,
    val name: String,
    val workArea: String?,
    val totalTasks: Int,
    val completedTasks: Int,
    val overdueTasks: Int
) {
    val activenessPercent: Int
        get() = if (totalTasks == 0) 0 else (completedTasks * 100) / totalTasks
}

data class HygieneTypeCount(
    val problemType: String,
    val count: Int,
    val percentOfTotal: Int
)

data class HygieneIssueRow(
    val reportId: String,
    val problemType: String,
    val submitDate: String,
    val status: String
)

/** A report result held in memory for preview and PDF export. */
data class GeneratedReport(
    val type: ReportType,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val generatedAt: LocalDateTime,
    val staffRows: List<StaffPerformanceRow> = emptyList(),
    val totalIssues: Int = 0,
    val issueTypeCounts: List<HygieneTypeCount> = emptyList(),
    val issueRows: List<HygieneIssueRow> = emptyList()
) {
    val hasRecords: Boolean
        get() = when (type) {
            ReportType.STAFF_PERFORMANCE -> staffRows.any { it.totalTasks > 0 }
            ReportType.HYGIENE_ISSUES -> totalIssues > 0
        }

    fun pdfFileName(): String {
        val typeName = when (type) {
            ReportType.STAFF_PERFORMANCE -> "Staff_Performance"
            ReportType.HYGIENE_ISSUES -> "Hygiene_Issues"
        }
        return "SafeBite_${typeName}_${startDate}_to_${endDate}.pdf"
    }
}
