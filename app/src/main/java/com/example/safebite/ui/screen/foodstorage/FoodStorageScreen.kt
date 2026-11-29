
package com.example.safebite.ui.screen.foodstorage

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.safebite.model.FoodStorageRecord
import com.example.safebite.ui.components.*
import com.example.safebite.ui.theme.*
import com.example.safebite.viewmodel.FoodStorageViewModel
import kotlinx.coroutines.launch

@Composable
fun FoodStorageScreen(
    userId: String,
    onAddRecord: () -> Unit,
    onEditRecord: (String) -> Unit,
    onOpenRecord: (String) -> Unit,
    viewModel: FoodStorageViewModel = viewModel()
) {
    val records = viewModel.records
    val isLoading = viewModel.isLoading
    val error = viewModel.error

    var search by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    var selectedFilter by remember { mutableStateOf("All") }

    var recordToDelete by remember {
        mutableStateOf<FoodStorageRecord?>(null)
    }

    val isDeleting = viewModel.isDeleting
    val deleteError = viewModel.deleteError
    val deleteSuccess = viewModel.deleteSuccess

    // Load records when entering the screen
    LaunchedEffect(Unit) {
        viewModel.loadRecords()
    }
    LaunchedEffect(records) {
        records.forEach { record ->
            viewModel.loadPhotoSignedUrl(record.foodPhotoUrl)
        }
    }

    // Close confirmation dialog after successful deletion
    LaunchedEffect(deleteSuccess) {
        if (deleteSuccess) {
            recordToDelete = null
        }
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
                        message = error,
                        onRetry = {
                            viewModel.loadRecords()
                        }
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
                        photoSignedUrl = record.foodPhotoUrl?.let {
                            viewModel.photoSignedUrls[it]
                        },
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
                Column {
                    Text(
                        "Are you sure you want to delete ${record.foodName}? " +
                                "This action cannot be undone."
                    )

                    if (deleteError != null) {
                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = deleteError,
                            color = ErrorRed,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isDeleting,
                    onClick = {
                        scope.launch {
                            try {
                                viewModel.deleteRecord(record.id)
                            } catch (e: Exception) {
                                // Error is already stored in ViewModel.deleteError
                            }
                        }
                    }
                ) {
                    if (isDeleting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Delete", color = ErrorRed)
                    }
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