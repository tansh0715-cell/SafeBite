package com.example.safebite.ui.screen.foodstorage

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
import androidx.compose.ui.unit.dp
import com.example.safebite.data.foodstorage.FoodStorageRepository
import com.example.safebite.model.FoodStorageRecord
import com.example.safebite.ui.components.*
import com.example.safebite.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun FoodStorageScreen(
    userId: String,
    onAddRecord: () -> Unit,
    onEditRecord: (String) -> Unit,
    onOpenRecord: (String) -> Unit
) {
    val repository = remember { FoodStorageRepository() }
    val scope = rememberCoroutineScope()

    var records by remember { mutableStateOf<List<FoodStorageRecord>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    var search by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }

    var recordToDelete by remember {
        mutableStateOf<FoodStorageRecord?>(null)
    }

    var isDeleting by remember { mutableStateOf(false) }

    fun loadRecords() {
        scope.launch {
            isLoading = true
            error = null

            try {
                records = repository.allRecords()
            } catch (e: Exception) {
                error = "Could not load food storage records: ${e.message}"
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        loadRecords()
    }

    val filteredRecords = records.filter { record ->
        val matchesSearch =
            record.foodName.contains(search, ignoreCase = true) ||
                    record.storageLocation.contains(search, ignoreCase = true)

        val matchesFilter = when (selectedFilter) {
            "My Records" -> record.recordedBy == userId
            else -> true
        }

        matchesSearch && matchesFilter
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
    ){
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundLight)
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text("Search food or location")
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null
                    )
                },
                singleLine = true
            )

            Spacer(Modifier.height(12.dp))

            ScrollableFilterChipRow(
                options = listOf("All", "My Records"),
                selected = selectedFilter,
                onSelect = { selectedFilter = it }
            )

            Spacer(Modifier.height(12.dp))

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = androidx.compose.ui.Alignment.Center
                    ) {
                        CircularProgressIndicator(color = PrimaryBlue)
                    }
                }

                error != null -> {
                    Box(
                        modifier = Modifier.weight(1f)
                    ) {
                        ErrorBox(
                            message = error!!,
                            onRetry = { loadRecords() }
                        )
                    }
                }

                filteredRecords.isEmpty() -> {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = androidx.compose.ui.Alignment.Center
                    ) {
                        EmptyBox("No food storage records found")
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        items(
                            items = filteredRecords,
                            key = { it.id }
                        ) { record ->
                            FoodStorageCard(
                                record = record,
                                onClick = {
                                    onOpenRecord(record.id)
                                }
                            )
                        }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = onAddRecord,
            containerColor = PrimaryBlue,
            contentColor = BackgroundWhite,
            icon = {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null
                )
            },
            text = {
                Text("Add Food Record")
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }

    // Delete confirmation
    recordToDelete?.let { record ->
        AlertDialog(
            onDismissRequest = {
                if (!isDeleting) recordToDelete = null
            },
            title = {
                Text("Delete Food Record?")
            },
            text = {
                Text(
                    "Are you sure you want to delete ${record.foodName}? This action cannot be undone."
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isDeleting,
                    onClick = {
                        scope.launch {
                            isDeleting = true

                            try {
                                repository.deleteRecord(record.id)
                                records = records.filterNot {
                                    it.id == record.id
                                }
                                recordToDelete = null
                            } catch (e: Exception) {
                                error = "Could not delete food record: ${e.message}"
                            } finally {
                                isDeleting = false
                            }
                        }
                    }
                ) {
                    Text("Delete", color = ErrorRed)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { recordToDelete = null },
                    enabled = !isDeleting
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}