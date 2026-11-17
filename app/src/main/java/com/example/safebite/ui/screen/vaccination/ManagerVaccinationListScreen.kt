package com.example.safebite.ui.screen.vaccination

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.safebite.data.vaccination.CertStatus
import com.example.safebite.data.vaccination.Vaccination
import com.example.safebite.data.vaccination.VaccinationRepository
import com.example.safebite.data.vaccination.displayStatus
import com.example.safebite.ui.components.*
import com.example.safebite.ui.theme.*
import kotlinx.coroutines.launch

private const val ALL = "All"

class ManagerVaccinationViewModel : ViewModel() {
    private val repo = VaccinationRepository()

    var records by mutableStateOf<List<Vaccination>>(emptyList())
    var isLoading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)
    var search by mutableStateOf("")
    var filter by mutableStateOf(ALL)

    val filters = listOf(ALL) + CertStatus.entries.map { it.label }

    val pendingCount: Int get() = records.count { it.displayStatus() == CertStatus.PENDING }

    val filtered: List<Vaccination>
        get() = records.filter { r ->
            val matchName = search.isBlank() || r.staffName.contains(search, ignoreCase = true)
            val matchStatus = filter == ALL || r.displayStatus().label == filter
            matchName && matchStatus
        }

    fun load() {
        viewModelScope.launch {
            isLoading = records.isEmpty()
            error = null
            try {
                records = repo.allRecords()
            } catch (e: Exception) {
                error = "Could not load vaccination records"
            }
            isLoading = false
        }
    }
}

@Composable
fun ManagerVaccinationListScreen(
    onBack: () -> Unit,
    onOpenRecord: (String) -> Unit,
    vm: ManagerVaccinationViewModel = viewModel()
) {
    LaunchedEffect(Unit) { vm.load() }

    Column(Modifier.fillMaxSize().background(BackgroundLight)) {
        SubScreenTopBar("Typhoid vaccination records", "Manager workspace", onBack = onBack)

        Column(Modifier.padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(12.dp))
            if (vm.pendingCount > 0) {
                NoteBox("${vm.pendingCount} record(s) waiting for your review", WarningOrange)
                Spacer(Modifier.height(12.dp))
            }
            OutlinedTextField(
                value = vm.search,
                onValueChange = { vm.search = it },
                placeholder = { Text("Search by employee name") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            FilterChipRow(vm.filters, vm.filter) { vm.filter = it }
            Spacer(Modifier.height(8.dp))
        }

        when {
            vm.isLoading -> LoadingBox()
            vm.error != null -> ErrorBox(vm.error!!) { vm.load() }
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (vm.filtered.isEmpty()) item { EmptyBox("No records found") }
                items(vm.filtered, key = { it.id }) { r ->
                    VaccinationCard(r, showName = true) { onOpenRecord(r.id) }
                }
            }
        }
    }
}
