package com.example.safebite.ui.screen.staff

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.safebite.data.staff.StaffProfile
import com.example.safebite.data.staff.StaffRepository
import com.example.safebite.data.staff.TaskCount
import com.example.safebite.ui.components.*
import com.example.safebite.ui.theme.*
import kotlinx.coroutines.launch

class StaffSummaryViewModel : ViewModel() {
    private val repo = StaffRepository()

    var staff by mutableStateOf<List<StaffProfile>>(emptyList())
    var counts by mutableStateOf<Map<String, TaskCount>>(emptyMap())
    var cleaningDataReady by mutableStateOf(true)
    var isLoading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)

    fun load() {
        viewModelScope.launch {
            isLoading = true
            error = null
            try {
                staff = repo.getStaffList().filter { it.status == "active" }
                val result = runCatching { repo.getTaskCounts() }
                cleaningDataReady = result.isSuccess
                counts = result.getOrDefault(emptyMap())
            } catch (e: Exception) {
                error = "Could not load the task summary"
            }
            isLoading = false
        }
    }
}

@Composable
fun StaffTaskSummaryScreen(
    onBack: () -> Unit,
    onOpenStaff: (String) -> Unit,
    vm: StaffSummaryViewModel = viewModel()
) {
    LaunchedEffect(Unit) { vm.load() }

    Column(Modifier.fillMaxSize().background(BackgroundLight)) {
        SubScreenTopBar("Staff task summary", "Manager workspace", onBack = onBack)
        when {
            vm.isLoading -> LoadingBox()
            vm.error != null -> ErrorBox(vm.error!!) { vm.load() }
            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!vm.cleaningDataReady) {
                    item {
                        NoteBox("Cleaning task data is not available yet. The numbers will show after the Cleaning Schedule module is connected.", WarningOrange)
                    }
                }
                if (vm.staff.isEmpty()) item { EmptyBox("No active staff") }
                items(vm.staff, key = { it.id }) { s ->
                    val c = vm.counts[s.id] ?: TaskCount()
                    SafeCard(onClick = { onOpenStaff(s.id) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(s.name, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                                Text(s.workArea ?: "-", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                            }
                            CountBox("Completed", c.completed, SuccessGreen)
                            Spacer(Modifier.width(8.dp))
                            CountBox("Pending", c.pending, WarningOrange)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CountBox(label: String, value: Int, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(76.dp)) {
        Text(value.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}
