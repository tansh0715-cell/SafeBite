package com.example.safebite.ui.screen.vaccination

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.safebite.data.vaccination.VaccinationRepository
import com.example.safebite.model.CertStatus
import com.example.safebite.model.Vaccination
import com.example.safebite.model.displayStatus
import com.example.safebite.ui.components.EmptyBox
import com.example.safebite.ui.components.ErrorBox
import com.example.safebite.ui.components.ListLoading
import com.example.safebite.ui.components.NoteBox
import com.example.safebite.ui.theme.BackgroundLight
import com.example.safebite.ui.theme.ErrorRed
import com.example.safebite.ui.theme.PrimaryBlue
import com.example.safebite.ui.theme.WarningOrange
import kotlinx.coroutines.launch

class MyVaccinationViewModel : ViewModel() {
    private val repo = VaccinationRepository()

    var records by mutableStateOf<List<Vaccination>>(emptyList())
    var isLoading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)

    fun load(userId: String) {
        viewModelScope.launch {
            isLoading = records.isEmpty()
            error = null
            try {
                records = repo.myRecords(userId)
            } catch (e: Exception) {
                error = "Could not load your records. Check your internet connection."
            }
            isLoading = false
        }
    }
}

/** Staff main page: my typhoid vaccination record. The whole page scrolls, so it works in landscape. */
@Composable
fun VaccineCertificateScreen(
    userId: String = "",
    onOpenRecord: (String) -> Unit = {},
    onAddRecord: () -> Unit = {},
    vm: MyVaccinationViewModel = viewModel()
) {
    LaunchedEffect(userId) { if (userId.isNotEmpty()) vm.load(userId) }

    // Short message about the record
    val latest = vm.records.firstOrNull()
    val banner = when (latest?.displayStatus()) {
        null -> if (!vm.isLoading && vm.error == null) "You have no vaccination record yet. Please add one." to ErrorRed else null
        CertStatus.EXPIRED -> "Your vaccination has expired. Please renew it." to ErrorRed
        CertStatus.EXPIRING -> "Your vaccination expires soon. Please renew it." to WarningOrange
        CertStatus.REJECTED -> "Your record was rejected. Check the reason and submit again." to ErrorRed
        CertStatus.PENDING -> "Your record is waiting for the manager to check." to PrimaryBlue
        CertStatus.VALID, CertStatus.REPLACED -> null
    }

    Box(Modifier.fillMaxSize().background(BackgroundLight)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            banner?.let { (text, color) -> item { NoteBox(text, color) } }
            when {
                vm.isLoading -> item { ListLoading() }
                vm.error != null -> item { ErrorBox(vm.error!!) { vm.load(userId) } }
                vm.records.isEmpty() -> item { EmptyBox("No record yet") }
                else -> items(vm.records, key = { it.id }) { r ->
                    // Records are newest first, so only the first one is the current record
                    VaccinationCard(
                        r,
                        showName = false,
                        isLatest = r.id == latest?.id
                    ) { onOpenRecord(r.id) }
                }
            }
        }

        // The first record is added here. After that, staff open the latest record and press "Renew record",
        // which adds a new record and keeps the old one as history.
        if (!vm.isLoading && vm.error == null && vm.records.isEmpty()) {
            ExtendedFloatingActionButton(
                onClick = onAddRecord,
                containerColor = PrimaryBlue,
                contentColor = Color.White,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Add record") },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
            )
        }
    }
}