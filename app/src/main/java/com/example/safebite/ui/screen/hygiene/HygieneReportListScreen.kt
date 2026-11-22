package com.example.safebite.ui.screen.hygiene

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.safebite.R
import com.example.safebite.model.HygieneReport
import com.example.safebite.ui.components.*
import com.example.safebite.ui.theme.*
import com.example.safebite.viewmodel.HygieneReportListViewModel

@Composable
fun HygieneReportListScreen(
    userId: String,
    isManager: Boolean,
    refreshKey: Int,
    onOpenReport: (String) -> Unit,
    onReportIssue: () -> Unit,
    vm: HygieneReportListViewModel = viewModel()
) {
    LaunchedEffect(isManager, userId, refreshKey) {
        vm.load(isManager = isManager, userId = userId)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    text = if (isManager) {
                        "Review hygiene issues reported by staff."
                    } else {
                        "View and follow up on the hygiene issues you have reported."
                    },
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            item {
                OutlinedButton(
                    onClick = { vm.sortNewestFirst = !vm.sortNewestFirst },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (vm.sortNewestFirst) "Newest first" else "Oldest first")
                }
            }

            item {
                FilterChipRow(
                    options = vm.statusFilters,
                    selected = vm.statusFilter,
                    onSelect = { vm.statusFilter = it }
                )
            }

            item {
                DropdownField(
                    label = "Problem type",
                    options = vm.problemTypeFilters,
                    selected = vm.problemTypeFilter,
                    onSelect = { vm.problemTypeFilter = it }
                )
            }

            when {
                vm.isLoading -> item { ListLoading() }
                vm.error != null -> item {
                    ErrorBox(vm.error!!) {
                        vm.load(isManager = isManager, userId = userId)
                    }
                }
                vm.filteredReports.isEmpty() -> item {
                    EmptyBox("No hygiene reports found")
                }
                else -> items(vm.filteredReports, key = { it.reportId }) { report ->
                    HygieneReportCard(
                        report = report,
                        isManager = isManager,
                        onClick = { onOpenReport(report.reportId) }
                    )
                }
            }
        }

        if (!isManager) {
            ExtendedFloatingActionButton(
                onClick = onReportIssue,
                containerColor = PrimaryBlue,
                contentColor = BackgroundWhite,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Report an issue") },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            )
        }
    }
}

@Composable
private fun HygieneReportCard(
    report: HygieneReport,
    isManager: Boolean,
    onClick: () -> Unit
) {
    SafeCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                color = SecondaryBlue,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(id = R.drawable.gpp_maybe_24dp_cccccc_fill0_wght400_grad0_opsz24),
                        contentDescription = null,
                        tint = PrimaryBlue,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    text = report.problemType,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = Formats.dateTime(report.submitDate),
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                if (isManager) {
                    Text(
                        text = "Reported by ${report.staffName}",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(Modifier.width(8.dp))
            HygieneStatusLabel(report.problemStatus)
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = "Report ID: ${report.reportId}",
            color = TextSecondary,
            style = MaterialTheme.typography.bodySmall
        )
    }
}
