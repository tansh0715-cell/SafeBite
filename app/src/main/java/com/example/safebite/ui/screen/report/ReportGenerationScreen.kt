package com.example.safebite.ui.screen.report

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.safebite.data.report.ReportPdfWriter
import com.example.safebite.model.GeneratedReport
import com.example.safebite.model.HygieneTypeCount
import com.example.safebite.model.ReportType
import com.example.safebite.model.StaffPerformanceRow
import com.example.safebite.ui.components.*
import com.example.safebite.ui.screen.hygiene.HygieneStatusLabel
import com.example.safebite.ui.theme.*
import com.example.safebite.viewmodel.ReportGenerationViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ReportGenerationScreen(
    vm: ReportGenerationViewModel = viewModel()
) {
    val context = LocalContext.current
    val messenger = LocalMessenger.current
    val scope = rememberCoroutineScope()

    var isExporting by remember { mutableStateOf(false) }
    var pendingPdfReport by remember { mutableStateOf<GeneratedReport?>(null) }

    val createPdf = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val report = pendingPdfReport
        pendingPdfReport = null

        if (uri != null && report != null) {
            scope.launch {
                isExporting = true
                try {
                    withContext(Dispatchers.IO) {
                        ReportPdfWriter.write(context, uri, report)
                    }
                    messenger.show("Report downloaded as PDF.")
                } catch (e: Exception) {
                    messenger.show("Could not save the PDF. Please try again.")
                } finally {
                    isExporting = false
                }
            }
        }
    }

    val report = vm.generatedReport

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (report == null) {
                ReportFormContent(
                    vm = vm,
                    onGenerate = vm::generate
                )
            } else {
                ReportPreviewContent(
                    report = report,
                    isExporting = isExporting,
                    onDownload = {
                        pendingPdfReport = report
                        createPdf.launch(report.pdfFileName())
                    },
                    onCancel = vm::clearReport
                )
            }
        }
    }
}

@Composable
private fun ReportFormContent(
    vm: ReportGenerationViewModel,
    onGenerate: () -> Unit
) {
    Text(
        text = "Choose a date range and the type of report you want to create.",
        color = TextSecondary,
        style = MaterialTheme.typography.bodyMedium
    )

    DateField(
        label = "Start date",
        value = vm.startDate,
        onValueChange = vm::onStartDateChange,
        required = true,
        error = vm.startDateError
    )

    DateField(
        label = "End date",
        value = vm.endDate,
        onValueChange = vm::onEndDateChange,
        required = true,
        error = vm.endDateError
    )

    DropdownField(
        label = "Report type",
        options = ReportType.entries.map { it.label },
        selected = vm.reportType?.label ?: "",
        onSelect = { label ->
            ReportType.entries.firstOrNull { it.label == label }?.let(vm::onReportTypeChange)
        },
        required = true,
        error = vm.reportTypeError
    )

    NoteBox(
        "The report only includes records that already exist when you press Generate Report. "
    )

    if (vm.error != null) {
        Text(
            text = vm.error.orEmpty(),
            color = ErrorRed,
            style = MaterialTheme.typography.bodyMedium
        )
    }

    PrimaryButton(
        text = "Generate Report",
        onClick = onGenerate,
        loading = vm.isGenerating
    )

    if (vm.isGenerating) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        Text(
            text = "Collecting records...",
            color = TextSecondary,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun ReportPreviewContent(
    report: GeneratedReport,
    isExporting: Boolean,
    onDownload: () -> Unit,
    onCancel: () -> Unit
) {
    Text(
        text = "Report preview",
        color = TextPrimary,
        fontWeight = FontWeight.SemiBold,
        style = MaterialTheme.typography.titleLarge
    )

    SafeCard {
        Text(
            text = report.type.label,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${Formats.date(report.startDate)} to ${Formats.date(report.endDate)}",
            color = TextSecondary,
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = "Generated ${Formats.dateTime(report.generatedAt)}",
            color = TextSecondary,
            style = MaterialTheme.typography.bodySmall
        )
    }

    if (!report.hasRecords) {
        NoteBox(
            "No matching records were found for the selected dates and report type.",
            WarningOrange
        )
    } else {
        when (report.type) {
            ReportType.STAFF_PERFORMANCE -> StaffPerformancePreview(report.staffRows)
            ReportType.HYGIENE_ISSUES -> HygieneIssuesPreview(report)
        }
    }

    PrimaryButton(
        text = "Download PDF",
        onClick = onDownload,
        enabled = report.hasRecords && !isExporting,
        loading = isExporting
    )

    OutlinedButton(
        onClick = onCancel,
        enabled = !isExporting,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = RoundedCornerShape(10.dp)
    ) {
        Text("Cancel report")
    }

    Text(
        text = "Cancel returns to the report options. Nothing is saved.",
        color = TextSecondary,
        style = MaterialTheme.typography.bodySmall
    )
}

@Composable
private fun StaffPerformancePreview(rows: List<StaffPerformanceRow>) {
    Text(
        text = "Staff performance",
        color = TextPrimary,
        fontWeight = FontWeight.SemiBold
    )

    rows.forEach { row ->
        SafeCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = row.name,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = row.workArea ?: "No work area",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Text(
                    text = "${row.activenessPercent}%",
                    color = PrimaryBlue,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                )
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = "${row.totalTasks} tasks · ${row.completedTasks} completed · " +
                        "${row.overdueTasks} overdue",
                color = TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )

            Spacer(Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { row.activenessPercent / 100f },
                color = SuccessGreen,
                trackColor = BorderLight,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            )
        }
    }
}

@Composable
private fun HygieneIssuesPreview(report: GeneratedReport) {
    SafeCard {
        Text(
            text = "Total hygiene issues",
            color = TextSecondary,
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = report.totalIssues.toString(),
            color = PrimaryBlue,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.headlineMedium
        )
    }

    Text(
        text = "Issues by problem type",
        color = TextPrimary,
        fontWeight = FontWeight.SemiBold
    )

    report.issueTypeCounts.forEach { row ->
        HygieneTypeRow(row)
    }

    Text(
        text = "Reports included",
        color = TextPrimary,
        fontWeight = FontWeight.SemiBold
    )

    SafeCard {
        report.issueRows.forEachIndexed { index, row ->
            if (index > 0) {
                HorizontalDivider(
                    color = BorderLight,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            Text(
                text = row.reportId,
                color = TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = row.problemType,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                HygieneStatusLabel(row.status)
            }
            Text(
                text = Formats.dateTime(row.submitDate),
                color = TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun HygieneTypeRow(row: HygieneTypeCount) {
    SafeCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = row.problemType,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = row.count.toString(),
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${row.percentOfTotal}%",
                color = TextSecondary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.width(42.dp)
            )
        }

        Spacer(Modifier.height(6.dp))

        LinearProgressIndicator(
            progress = { row.percentOfTotal / 100f },
            color = PrimaryBlue,
            trackColor = BorderLight,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        )
    }
}
