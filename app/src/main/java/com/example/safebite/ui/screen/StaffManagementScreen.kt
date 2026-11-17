package com.example.safebite.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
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

class StaffListViewModel : ViewModel() {
    private val repo = StaffRepository()

    var staff by mutableStateOf<List<StaffProfile>>(emptyList())
    var taskCounts by mutableStateOf<Map<String, TaskCount>?>(null) // null = cleaning data not ready
    var isLoading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)

    var search by mutableStateOf("")
    var statusFilter by mutableStateOf("All")

    val filtered: List<StaffProfile>
        get() = staff.filter { s ->
            val matchSearch = search.isBlank() ||
                    s.name.contains(search, ignoreCase = true) ||
                    (s.workArea ?: "").contains(search, ignoreCase = true)
            val matchStatus = when (statusFilter) {
                "Active" -> s.status == "active"
                "Inactive" -> s.status != "active"
                else -> true
            }
            matchSearch && matchStatus
        }

    fun load() {
        viewModelScope.launch {
            isLoading = staff.isEmpty()
            error = null
            try {
                staff = repo.getStaffList()
                taskCounts = runCatching { repo.getTaskCounts() }.getOrNull()
            } catch (e: Exception) {
                error = "Could not load staff. Check your internet connection."
            }
            isLoading = false
        }
    }
}

/** Manager main page: list of staff accounts. */
@Composable
fun StaffManagementScreen(
    onOpenStaff: (String) -> Unit = {},
    onAddStaff: () -> Unit = {},
    onOpenSummary: () -> Unit = {},
    onOpenCertificates: () -> Unit = {},
    vm: StaffListViewModel = viewModel()
) {
    LaunchedEffect(Unit) { vm.load() }

    Column(Modifier.fillMaxSize().background(BackgroundLight).padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        Text("Manage restaurant staff and view their task summary.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onOpenSummary, modifier = Modifier.weight(1f)) { Text("Task summary") }
            OutlinedButton(onClick = onOpenCertificates, modifier = Modifier.weight(1f)) { Text("Certificates") }
        }
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = vm.search,
            onValueChange = { vm.search = it },
            placeholder = { Text("Search name or work area") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        FilterChipRow(listOf("All", "Active", "Inactive"), vm.statusFilter) { vm.statusFilter = it }
        Spacer(Modifier.height(8.dp))

        Box(Modifier.weight(1f)) {
            when {
                vm.isLoading -> LoadingBox()
                vm.error != null -> ErrorBox(vm.error!!) { vm.load() }
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
                    if (vm.filtered.isEmpty()) item { EmptyBox("No staff found") }
                    items(vm.filtered, key = { it.id }) { s ->
                        StaffCard(s, vm.taskCounts?.get(s.id) ?: TaskCount(), showCounts = vm.taskCounts != null) { onOpenStaff(s.id) }
                    }
                }
            }
        }

        Button(
            onClick = onAddStaff,
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).height(50.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Add staff")
        }
    }
}

@Composable
private fun StaffCard(staff: StaffProfile, counts: TaskCount, showCounts: Boolean, onClick: () -> Unit) {
    SafeCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(staff.name, fontWeight = FontWeight.SemiBold, color = TextPrimary, modifier = Modifier.weight(1f))
            AccountStatusLabel(staff.status)
        }
        Spacer(Modifier.height(4.dp))
        Text("Work area: ${staff.workArea ?: "-"}", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
        if (showCounts) {
            Text("${counts.completed} completed · ${counts.pending} pending", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(8.dp))
        Text("View profile", color = PrimaryBlue, style = MaterialTheme.typography.labelLarge)
    }
}