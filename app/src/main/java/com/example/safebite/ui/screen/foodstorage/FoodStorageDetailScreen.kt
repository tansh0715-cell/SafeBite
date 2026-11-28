package com.example.safebite.ui.screen.foodstorage

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.safebite.data.foodstorage.FoodStorageRepository
import com.example.safebite.model.FoodStorageRecord
import com.example.safebite.notification.NotificationHelper
import com.example.safebite.ui.components.SubScreenTopBar
import com.example.safebite.ui.theme.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun FoodStorageDetailScreen(
    recordId: String,
    currentUserId: String,
    refreshTrigger: Int = 0,
    onBack: () -> Unit,
    onEdit: (String) -> Unit
) {
    val repository = remember { FoodStorageRepository() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var record by remember { mutableStateOf<FoodStorageRecord?>(null) }
    var photoSignedUrl by remember { mutableStateOf<String?>(null) }
    var recordedByName by remember { mutableStateOf("Loading...") }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }

    fun loadRecord() {
        scope.launch {
            isLoading = true
            error = null

            try {
                val loadedRecord = repository.getRecord(recordId)
                record = loadedRecord

                // Generate Signed URL for private Storage photo
                photoSignedUrl = if (!loadedRecord.foodPhotoUrl.isNullOrBlank()) {
                    try {
                        repository.getFoodPhotoSignedUrl(
                            loadedRecord.foodPhotoUrl
                        )
                    } catch (e: Exception) {
                        android.util.Log.e(
                            "FoodStoragePhoto",
                            "Failed to generate signed URL",
                            e
                        )
                        null
                    }
                } else {
                    null
                }

                recordedByName = try {
                    repository.getStaffName(loadedRecord.recordedBy)
                } catch (e: Exception) {
                    "Unknown staff"
                }
            } catch (e: Exception) {
                error = "Could not load food record: ${e.message}"
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(recordId, refreshTrigger) {
        loadRecord()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
    ) {
        SubScreenTopBar(
            title = "Food record details",
            subtitle = "Staff workspace",
            onBack = onBack
        )

        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = PrimaryBlue)
                }
            }

            error != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(error ?: "Something went wrong")

                    TextButton(onClick = { loadRecord() }) {
                        Text("Retry")
                    }
                }
            }

            record != null -> {
                val food = record!!
                val isOwner = food.recordedBy == currentUserId

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "Food Information",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )

                    Spacer(Modifier.height(12.dp))

                    DetailInfoRow(
                        label = "Food Name",
                        value = food.foodName
                    )

                    DetailInfoRow(
                        label = "Storage Location",
                        value = food.storageLocation
                    )

                    DetailInfoRow(
                        label = "Purchase Date",
                        value = formatFoodDate(food.purchaseDate)
                    )

                    DetailInfoRow(
                        label = "Expiry Date",
                        value = formatFoodDate(food.expiryDate)
                    )

                    DetailInfoRow(
                        label = "Recorded By",
                        value = recordedByName
                    )

                    Spacer(Modifier.height(16.dp))

                    HorizontalDivider(color = BorderLight)

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = "Remarks",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )

                    Spacer(Modifier.height(6.dp))

                    Text(
                        text = food.remarks?.takeIf { it.isNotBlank() }
                            ?: "No remarks provided",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Spacer(Modifier.height(16.dp))

                    HorizontalDivider(color = BorderLight)

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = "Food Photo",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )

                    Spacer(Modifier.height(10.dp))

                    if (!photoSignedUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = photoSignedUrl,
                            contentDescription = "Food photo",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    MaterialTheme.shapes.medium
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (food.foodPhotoUrl.isNullOrBlank()) {
                                    "No photo attached"
                                } else {
                                    "Unable to load photo"
                                },
                                color = TextSecondary
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                }

                // Bottom actions - Owner only
                if (isOwner) {
                    Surface(
                        color = BackgroundWhite
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    onEdit(food.id)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrimaryBlue
                                )
                            ) {
                                Text("Edit Record")
                            }

                            OutlinedButton(
                                onClick = {
                                    showDeleteDialog = true
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = ErrorRed
                                )
                            ) {
                                Text("Delete Record")
                            }
                        }
                    }
                }
            }
        }
    }

    // Delete confirmation
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isDeleting) {
                    showDeleteDialog = false
                }
            },
            title = {
                Text("Delete Food Record?")
            },
            text = {
                Text(
                    "Are you sure you want to delete ${record?.foodName}? " +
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
                                repository.deleteRecord(recordId)
                                // Cancel existing Food Storage notifications
                                NotificationHelper.cancelFoodStorageNotifications(
                                    context = context,
                                    foodRecordId = recordId
                                )
                                showDeleteDialog = false
                                onBack()
                            }catch (e: Exception) {
                                error = "Could not delete food record: ${e.message}"
                                showDeleteDialog = false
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
                    enabled = !isDeleting,
                    onClick = {
                        showDeleteDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DetailInfoRow(
    label: String,
    value: String
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = TextSecondary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )

            Spacer(Modifier.width(12.dp))

            Text(
                text = value,
                color = TextPrimary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1.2f)
            )
        }

        HorizontalDivider(color = BorderLight)
    }
}

private fun formatFoodDate(date: String): String {
    return runCatching {
        LocalDate.parse(date.take(10)).format(
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
        )
    }.getOrDefault(date)
}
