package com.example.safebite.ui.screen.foodstorage

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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

    var records by remember {
        mutableStateOf<List<FoodStorageRecord>>(emptyList())
    }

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
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 100.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // Search
            item {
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
            }

            // Category tabs

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = Color(0xFFDBEAFE),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("All", "My Records").forEach { filter ->
                        val selected = selectedFilter == filter

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (selected) PrimaryBlue
                                    else Color.Transparent
                                )
                                .clickable {
                                    selectedFilter = filter
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = filter,
                                color = if (selected) {
                                    Color.White
                                } else {
                                    TextPrimary
                                },
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }


            // Loading
            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = PrimaryBlue
                        )
                    }
                }
            }

            // Error
            else if (error != null) {
                item {
                    ErrorBox(
                        message = error!!,
                        onRetry = { loadRecords() }
                    )
                }
            }

            // Empty
            else if (filteredRecords.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyBox("No food storage records found")
                    }
                }
            }

            // Food records
            else {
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

        // Add Food Record FAB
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
                if (!isDeleting) {
                    recordToDelete = null
                }
            },
            title = {
                Text("Delete Food Record?")
            },
            text = {
                Text(
                    "Are you sure you want to delete ${record.foodName}? " +
                            "This action cannot be undone."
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
                    onClick = {
                        recordToDelete = null
                    },
                    enabled = !isDeleting
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}