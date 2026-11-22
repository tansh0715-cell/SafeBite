package com.example.safebite.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.safebite.data.report.ReportRepository
import com.example.safebite.model.GeneratedReport
import com.example.safebite.model.HygieneTypeCount
import com.example.safebite.model.ReportType
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

class ReportGenerationViewModel : ViewModel() {
    private val repo = ReportRepository()

    var startDate by mutableStateOf<LocalDate?>(null)
    var endDate by mutableStateOf<LocalDate?>(null)
    var reportType by mutableStateOf<ReportType?>(null)

    var startDateError by mutableStateOf<String?>(null)
    var endDateError by mutableStateOf<String?>(null)
    var reportTypeError by mutableStateOf<String?>(null)

    var generatedReport by mutableStateOf<GeneratedReport?>(null)
    var isGenerating by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    fun onStartDateChange(value: LocalDate) {
        startDate = value
        startDateError = null
        val currentEnd = endDate
        endDateError = if (currentEnd != null && value.isAfter(currentEnd)) {
            "End date cannot be earlier than the start date."
        } else {
            null
        }
    }

    fun onEndDateChange(value: LocalDate) {
        endDate = value
        val currentStart = startDate
        endDateError = when {
            currentStart != null && value.isBefore(currentStart) ->
                "End date cannot be earlier than the start date."
            else -> null
        }
    }

    fun onReportTypeChange(value: ReportType) {
        reportType = value
        reportTypeError = null
    }

    fun generate() {
        if (!validate()) return

        val type = reportType ?: return
        val start = startDate ?: return
        val end = endDate ?: return

        viewModelScope.launch {
            isGenerating = true
            error = null
            try {
                val generated = when (type) {
                    ReportType.STAFF_PERFORMANCE -> {
                        val rows = repo.getStaffPerformance(start, end)
                        GeneratedReport(
                            type = type,
                            startDate = start,
                            endDate = end,
                            generatedAt = LocalDateTime.now(),
                            staffRows = rows
                        )
                    }

                    ReportType.HYGIENE_ISSUES -> {
                        val issueRows = repo.getHygieneIssues(start, end)
                        val total = issueRows.size
                        val typeCounts = issueRows
                            .groupingBy { it.problemType }
                            .eachCount()
                            .map { (problemType, count) ->
                                HygieneTypeCount(
                                    problemType = problemType,
                                    count = count,
                                    percentOfTotal = if (total == 0) 0 else (count * 100) / total
                                )
                            }
                            .sortedByDescending { it.count }

                        GeneratedReport(
                            type = type,
                            startDate = start,
                            endDate = end,
                            generatedAt = LocalDateTime.now(),
                            totalIssues = total,
                            issueTypeCounts = typeCounts,
                            issueRows = issueRows
                        )
                    }
                }
                generatedReport = generated
            } catch (e: Exception) {
                error = friendlyError(e, type)
            } finally {
                isGenerating = false
            }
        }
    }

    fun clearReport() {
        generatedReport = null
        error = null
    }

    private fun validate(): Boolean {
        startDateError = if (startDate == null) "Start date is required." else null

        val currentStart = startDate
        endDateError = when {
            endDate == null -> "End date is required."
            currentStart != null && endDate!!.isBefore(currentStart) ->
                "End date cannot be earlier than the start date."
            else -> null
        }

        reportTypeError = if (reportType == null) "Please select a report type." else null

        return startDateError == null && endDateError == null && reportTypeError == null
    }

    private fun friendlyError(e: Exception, type: ReportType): String {
        val message = e.message.orEmpty()
        val missingTable = message.contains("404") ||
                message.contains("does not exist", ignoreCase = true) ||
                message.contains("Could not find the table", ignoreCase = true)

        return when {
            missingTable && type == ReportType.STAFF_PERFORMANCE ->
                "Cleaning task records are not available yet. Please try again later."
            missingTable ->
                "Hygiene report records are not available yet. Please try again later."
            else ->
                "Could not generate the report. Check your internet connection and try again."
        }
    }
}
