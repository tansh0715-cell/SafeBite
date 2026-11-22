package com.example.safebite.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.safebite.data.hygiene.HygieneReportRepository
import com.example.safebite.model.HYGIENE_CORRECTIVE_ACTION_MAX_LENGTH
import com.example.safebite.model.HYGIENE_CORRECTIVE_ACTION_MIN_LENGTH
import com.example.safebite.model.HygieneReport
import com.example.safebite.model.HygieneReportStatus
import kotlinx.coroutines.launch

class HygieneReportDetailViewModel : ViewModel() {
    private val repo = HygieneReportRepository()

    var report by mutableStateOf<HygieneReport?>(null)
    var isLoading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    var correctiveAction by mutableStateOf("")
    var correctiveActionError by mutableStateOf<String?>(null)
    var isSaving by mutableStateOf(false)

    var autoMarkedUnderReview by mutableStateOf(false)
    var statusWarning by mutableStateOf<String?>(null)

    /** Incremented when the list needs to refresh after a status change. */
    var reportVersion by mutableIntStateOf(0)

    fun load(reportId: String, isManager: Boolean) {
        if (isLoading) return

        viewModelScope.launch {
            isLoading = true
            error = null
            statusWarning = null
            autoMarkedUnderReview = false
            try {
                val loaded = repo.getReport(reportId)
                var current = loaded

                if (isManager && loaded.problemStatus == HygieneReportStatus.NEW) {
                    try {
                        repo.markUnderReview(reportId)
                        current = loaded.copy(problemStatus = HygieneReportStatus.UNDER_REVIEW)
                        autoMarkedUnderReview = true
                        reportVersion++
                    } catch (e: Exception) {
                        statusWarning = "Could not change the status to Under Review. Please try again."
                    }
                }

                report = current
                correctiveAction = current.correctiveAction.orEmpty()
            } catch (e: Exception) {
                error = "Could not load the hygiene report. Check your internet connection."
            } finally {
                isLoading = false
            }
        }
    }

    fun onCorrectiveActionChange(value: String) {
        correctiveAction = value
        correctiveActionError = when {
            value.length > HYGIENE_CORRECTIVE_ACTION_MAX_LENGTH ->
                "Corrective action cannot exceed $HYGIENE_CORRECTIVE_ACTION_MAX_LENGTH characters."
            else -> null
        }
    }

    fun validateCorrectiveAction(): Boolean {
        val trimmed = correctiveAction.trim()
        correctiveActionError = when {
            trimmed.isEmpty() ->
                "Corrective action is required before marking the report as Action Taken."
            trimmed.length < HYGIENE_CORRECTIVE_ACTION_MIN_LENGTH ->
                "Corrective action must be at least $HYGIENE_CORRECTIVE_ACTION_MIN_LENGTH characters."
            trimmed.length > HYGIENE_CORRECTIVE_ACTION_MAX_LENGTH ->
                "Corrective action cannot exceed $HYGIENE_CORRECTIVE_ACTION_MAX_LENGTH characters."
            else -> null
        }
        return correctiveActionError == null
    }

    fun markActionTaken(reportId: String, onMessage: (String) -> Unit) {
        if (!validateCorrectiveAction()) return
        val current = report ?: return
        val action = correctiveAction.trim()

        viewModelScope.launch {
            isSaving = true
            try {
                repo.markActionTaken(reportId, action)
                report = current.copy(
                    problemStatus = HygieneReportStatus.ACTION_TAKEN,
                    correctiveAction = action
                )
                reportVersion++
                onMessage("Report marked as Action Taken.")
            } catch (e: Exception) {
                onMessage("Could not update the report. Please try again.")
            } finally {
                isSaving = false
            }
        }
    }
}
