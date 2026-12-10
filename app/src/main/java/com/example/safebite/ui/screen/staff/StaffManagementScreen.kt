package com.example.safebite.ui.screen.staff

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.safebite.data.staff.StaffRepository
import com.example.safebite.model.StaffProfile
import com.example.safebite.model.TaskCount
import com.example.safebite.ui.components.AccountStatusLabel
import com.example.safebite.ui.components.EmptyBox
import com.example.safebite.ui.components.ErrorBox
import com.example.safebite.ui.components.FilterChipRow
import com.example.safebite.ui.components.ListLoading
import com.example.safebite.ui.components.SafeCard
import com.example.safebite.ui.theme.BackgroundLight
import com.example.safebite.ui.theme.PrimaryBlue
import com.example.safebite.ui.theme.TextPrimary
import com.example.safebite.ui.theme.TextSecondary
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

/** Manager main page: list of staff accounts. The whole page scrolls, so it works in landscape. */
@Composable
fun StaffManagementScreen(
    onOpenStaff: (String) -> Unit = {},
    onAddStaff: () -> Unit = {},
    onOpenSummary: () -> Unit = {},
    onOpenCertificates: () -> Unit = {},
    vm: StaffListViewModel = viewModel()
) {
    LaunchedEffect(Unit) { vm.load() }

    Box(Modifier.fillMaxSize().background(BackgroundLight)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    "Manage restaurant staff and view their task summary.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenSummary,
                        modifier = Modifier.weight(1f)
                    ) { Text("Task summary") }
                    OutlinedButton(
                        onClick = onOpenCertificates,
                        modifier = Modifier.weight(1f)
                    ) { Text("Certificates") }
                }
            }
            item {
                OutlinedTextField(
                    value = vm.search,
                    onValueChange = { vm.search = it },
                    placeholder = { Text("Search name or work area") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                FilterChipRow(
                    listOf("All", "Active", "Inactive"),
                    vm.statusFilter
                ) { vm.statusFilter = it }
            }
            when {
                vm.isLoading -> item { ListLoading() }
                vm.error != null -> item { ErrorBox(vm.error!!) { vm.load() } }
                vm.filtered.isEmpty() -> item { EmptyBox("No staff found") }
                else -> items(vm.filtered, key = { it.id }) { s ->
                    StaffCard(
                        s,
                        vm.taskCounts?.get(s.id) ?: TaskCount(),
                        showCounts = vm.taskCounts != null
                    ) { onOpenStaff(s.id) }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onAddStaff,
            containerColor = PrimaryBlue,
            contentColor = Color.White,
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("Add staff") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        )
    }
}

@Composable
private fun StaffCard(staff: StaffProfile, counts: TaskCount, showCounts: Boolean, onClick: () -> Unit) {
    SafeCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                staff.name,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            AccountStatusLabel(staff.status)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "Work area: ${staff.workArea ?: "-"}",
            color = TextSecondary,
            style = MaterialTheme.typography.bodyMedium
        )
        if (showCounts) {
            Text(
                "${counts.completed} completed · ${counts.pending} unfinished",
                color = TextSecondary,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Spacer(Modifier.height(8.dp))
        Text("View profile", color = PrimaryBlue, style = MaterialTheme.typography.labelLarge)
    }
}