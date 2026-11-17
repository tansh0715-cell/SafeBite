package com.example.safebite.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import com.example.safebite.ui.screen.vaccination.VaccinationCard
import com.example.safebite.ui.theme.*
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

/** Staff main page: my typhoid vaccination records. */
@Composable
fun VaccineCertificateScreen(
    userId: String = "",
    onOpenRecord: (String) -> Unit = {},
    onAddRecord: () -> Unit = {},
    vm: MyVaccinationViewModel = viewModel()
) {
    LaunchedEffect(userId) { if (userId.isNotEmpty()) vm.load(userId) }

    Column(Modifier.fillMaxSize().background(BackgroundLight).padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))

        // Short banner about the latest record
        val latest = vm.records.firstOrNull()
        val banner = when (latest?.displayStatus()) {
            null -> if (!vm.isLoading && vm.error == null) "You have no vaccination record yet. Please add one." to ErrorRed else null
            CertStatus.EXPIRED -> "Your vaccination has expired. Please renew it." to ErrorRed
            CertStatus.EXPIRING -> "Your vaccination expires soon. Please renew it." to WarningOrange
            CertStatus.REJECTED -> "Your record was rejected. Check the reason and submit again." to ErrorRed
            CertStatus.PENDING -> "Your record is waiting for the manager to check." to PrimaryBlue
            CertStatus.VALID -> null
        }
        banner?.let { (text, color) ->
            NoteBox(text, color)
            Spacer(Modifier.height(12.dp))
        }

        Box(Modifier.weight(1f)) {
            when {
                vm.isLoading -> LoadingBox()
                vm.error != null -> ErrorBox(vm.error!!) { vm.load(userId) }
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
                    if (vm.records.isEmpty()) item { EmptyBox("No records yet") }
                    items(vm.records, key = { it.id }) { r ->
                        VaccinationCard(r, showName = false) { onOpenRecord(r.id) }
                    }
                }
            }
        }

        Button(
            onClick = onAddRecord,
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).height(50.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Add vaccination record")
        }
    }
}