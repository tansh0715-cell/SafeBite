package com.example.safebite.ui.screen.hygiene

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.safebite.model.HygieneReportStatus
import com.example.safebite.ui.components.StatusLabel
import com.example.safebite.ui.theme.PrimaryBlue
import com.example.safebite.ui.theme.SuccessGreen
import com.example.safebite.ui.theme.WarningOrange

fun hygieneStatusColor(status: String): Color = when (status) {
    HygieneReportStatus.UNDER_REVIEW -> PrimaryBlue
    HygieneReportStatus.ACTION_TAKEN -> SuccessGreen
    else -> WarningOrange
}

@Composable
fun HygieneStatusLabel(status: String) {
    StatusLabel(status, hygieneStatusColor(status))
}
