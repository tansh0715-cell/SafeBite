package com.example.safebite.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.safebite.data.hygiene.HygieneReportRepository
import com.example.safebite.model.HYGIENE_PROBLEM_TYPES
import com.example.safebite.model.HygieneReport
import com.example.safebite.model.HygieneReportStatus
import kotlinx.coroutines.launch

class HygieneReportListViewModel : ViewModel() {
    private val repo = HygieneReportRepository()

    var reports by mutableStateOf<List<HygieneReport>>(emptyList())
    var isLoading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    var sortNewestFirst by mutableStateOf(true)
    var statusFilter by mutableStateOf("All")
    var problemTypeFilter by mutableStateOf("All problem types")

    val statusFilters: List<String> = listOf("All") + HygieneReportStatus.options
    val problemTypeFilters: List<String> = listOf("All problem types") + HYGIENE_PROBLEM_TYPES

    val filteredReports: List<HygieneReport>
        get() {
            val filtered = reports.filter { report ->
                val statusMatches = statusFilter == "All" || report.problemStatus == statusFilter
                val typeMatches = problemTypeFilter == "All problem types" ||
                        report.problemType == problemTypeFilter
                statusMatches && typeMatches
            }
            val sorted = filtered.sortedBy { it.submitDate }
            return if (sortNewestFirst) sorted.reversed() else sorted
        }

    fun load(isManager: Boolean, userId: String) {
        viewModelScope.launch {
            isLoading = true
            error = null
            try {
                reports = repo.getReports(if (isManager) null else userId)
            } catch (e: Exception) {
                error = "Could not load hygiene reports. Check your internet connection."
            } finally {
                isLoading = false
            }
        }
    }
}
