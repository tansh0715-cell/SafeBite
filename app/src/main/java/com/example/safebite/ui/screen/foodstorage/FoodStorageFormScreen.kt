package com.example.safebite.ui.screen.foodstorage

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import com.example.safebite.data.foodstorage.FoodStorageRepository
import com.example.safebite.ui.components.SubScreenTopBar
import com.example.safebite.ui.theme.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class FoodStorageFormData(
    val foodName: String,
    val storageLocation: String,
    val purchaseDate: String,
    val expiryDate: String,
    val foodPhotoUri: String?,
    val remarks: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodStorageFormScreen(
    recordId: String? = null,
    onBack: () -> Unit,
    onSave: (FoodStorageFormData) -> Unit
) {
    val isEditing = recordId != null

    var foodName by remember { mutableStateOf("") }
    var storageLocation by remember { mutableStateOf("") }
    var purchaseDate by remember { mutableStateOf(LocalDate.now()) }
    var expiryDate by remember { mutableStateOf(LocalDate.now()) }
    var remarks by remember { mutableStateOf("") }
    var selectedPhoto by remember { mutableStateOf<Uri?>(null) }

    var existingPhotoUrl by remember { mutableStateOf<String?>(null) }
    var isLoadingRecord by remember { mutableStateOf(recordId != null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    val repository = remember { FoodStorageRepository() }

    LaunchedEffect(recordId) {
        if (recordId != null) {
            isLoadingRecord = true
            loadError = null

            try {
                val record = repository.getRecord(recordId)

                foodName = record.foodName
                storageLocation = record.storageLocation

                purchaseDate = LocalDate.parse(record.purchaseDate.take(10))
                expiryDate = LocalDate.parse(record.expiryDate.take(10))

                remarks = record.remarks.orEmpty()
                existingPhotoUrl = record.foodPhotoUrl

            } catch (e: Exception) {
                loadError = "Unable to load food record: ${e.message}"
            } finally {
                isLoadingRecord = false
            }
        }
    }

    var showPurchasePicker by remember { mutableStateOf(false) }
    var showExpiryPicker by remember { mutableStateOf(false) }

    var foodNameError by remember { mutableStateOf(false) }
    var locationError by remember { mutableStateOf(false) }
    var purchaseDateError by remember { mutableStateOf(false) }
    var expiryDateError by remember { mutableStateOf(false) }

    val context = LocalContext.current

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        selectedPhoto = uri
    }

    val displayDateFormatter = DateTimeFormatter.ofPattern(
        "dd/MM/yyyy",
        Locale.ENGLISH
    )

    val databaseDateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
    ) {
        SubScreenTopBar(
            title = if (isEditing) "Edit food record" else "Add food record",
            subtitle = "Staff workspace",
            onBack = onBack
        )
        if (isLoadingRecord) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = PrimaryBlue)
            }
        } else if (loadError != null) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = loadError.orEmpty(),
                    color = ErrorRed
                )

                TextButton(
                    onClick = {
                        // Return and reopen the form to retry loading
                        onBack()
                    }
                ) {
                    Text("Back")
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Record food details and dates for your storage area.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )

                // Food Name
                OutlinedTextField(
                    value = foodName,
                    onValueChange = {
                        foodName = it
                        foodNameError = false
                    },
                    label = { Text("Food Name *") },
                    placeholder = { Text("Enter food name") },
                    singleLine = true,
                    isError = foodNameError,
                    supportingText = {
                        if (foodNameError) Text("Food name is required")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )

                // Storage Location
                OutlinedTextField(
                    value = storageLocation,
                    onValueChange = {
                        storageLocation = it
                        locationError = false
                    },
                    label = { Text("Storage Location *") },
                    placeholder = { Text("e.g. Freezer 2, Fridge 1") },
                    singleLine = true,
                    isError = locationError,
                    supportingText = {
                        if (locationError) Text("Storage location is required")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )

                // Purchase Date
                OutlinedTextField(
                    value = purchaseDate.format(displayDateFormatter),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Purchase Date *") },
                    trailingIcon = {
                        TextButton(
                            onClick = {
                                showPurchasePicker = true
                            }
                        ) {
                            Text("Select")
                        }
                    },
                    supportingText = {
                        if (purchaseDateError) {
                            Text("Purchase date cannot be in the future")
                        }
                    },
                    isError = purchaseDateError,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )

                // Expiry Date
                OutlinedTextField(
                    value = expiryDate.format(displayDateFormatter),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Expiry Date *") },
                    trailingIcon = {
                        TextButton(onClick = { showExpiryPicker = true }) {
                            Text("Select")
                        }
                    },
                    supportingText = {
                        if (expiryDateError) {
                            Text("Expiry date cannot be earlier than purchase date")
                        }
                    },
                    isError = expiryDateError,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )

                // Food Photo
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Food Photo (Optional)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )

                    if (selectedPhoto == null && existingPhotoUrl.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(145.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = LightBlue,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                PrimaryBlue.copy(alpha = 0.35f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = PrimaryBlue,
                                    modifier = Modifier.size(32.dp)
                                )

                                Spacer(Modifier.height(6.dp))

                                Text(
                                    text = "Upload Food Photo",
                                    color = TextPrimary,
                                    style = MaterialTheme.typography.titleSmall
                                )

                                Text(
                                    text = "Add a photo of the stored food",
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.bodySmall
                                )

                                TextButton(
                                    onClick = {
                                        photoPicker.launch("image/*")
                                    }
                                ) {
                                    Icon(
                                        Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Choose Photo")
                                }
                            }
                        }
                    } else {
                        Box {
                            AsyncImage(
                                model = selectedPhoto ?: existingPhotoUrl,
                                contentDescription = "Selected food photo",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )

                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(
                                        MaterialTheme.colorScheme.surface.copy(
                                            alpha = 0.9f
                                        )
                                    )
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                TextButton(
                                    onClick = {
                                        photoPicker.launch("image/*")
                                    }
                                ) {
                                    Text("Change Photo")
                                }

                                TextButton(
                                    onClick = {
                                        selectedPhoto = null
                                    }
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = null,
                                        tint = ErrorRed
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "Remove",
                                        color = ErrorRed
                                    )
                                }
                            }
                        }
                    }
                }

                // Remarks
                OutlinedTextField(
                    value = remarks,
                    onValueChange = { remarks = it },
                    label = { Text("Remarks") },
                    placeholder = { Text("Enter remarks (optional)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 100.dp),
                    minLines = 3,
                    shape = RoundedCornerShape(10.dp)
                )
            }
        }

        // Bottom Save Button
        Surface(
            color = BackgroundWhite
        ) {
            Button(
                onClick = {
                    foodNameError = foodName.isBlank()
                    locationError = storageLocation.isBlank()
                    purchaseDateError = purchaseDate.isAfter(LocalDate.now())
                    expiryDateError = expiryDate.isBefore(purchaseDate)

                    val valid =
                        !foodNameError && !locationError && !purchaseDateError && !expiryDateError

                    if (valid) {
                        onSave(
                            FoodStorageFormData(
                                foodName = foodName.trim(),
                                storageLocation = storageLocation.trim(),
                                purchaseDate = purchaseDate.format(
                                    databaseDateFormatter
                                ),
                                expiryDate = expiryDate.format(
                                    databaseDateFormatter
                                ),
                                foodPhotoUri = selectedPhoto?.toString(),
                                remarks = remarks.trim()
                            )
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryBlue
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(if (isEditing) "Update Record" else "Save Record")
            }
        }
    }

    // Purchase Date Picker
    if (showPurchasePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = purchaseDate
                .atStartOfDay(ZoneId.of("UTC"))
                .toInstant()
                .toEpochMilli()
        )

        DatePickerDialog(
            onDismissRequest = { showPurchasePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            purchaseDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneId.of("UTC"))
                                .toLocalDate()
                            
                            purchaseDateError = false
                            expiryDateError = expiryDate.isBefore(purchaseDate)
                        }
                        showPurchasePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPurchasePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Expiry Date Picker
    if (showExpiryPicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = expiryDate
                .atStartOfDay(ZoneId.of("UTC"))
                .toInstant()
                .toEpochMilli()
        )

        DatePickerDialog(
            onDismissRequest = { showExpiryPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedMillis = datePickerState.selectedDateMillis

                        // Close the DatePicker first
                        showExpiryPicker = false

                        // Update selected date
                        if (selectedMillis != null) {
                            expiryDate = Instant.ofEpochMilli(selectedMillis)
                                .atZone(ZoneId.of("UTC"))
                                .toLocalDate()

                            expiryDateError = expiryDate.isBefore(purchaseDate)
                        }
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExpiryPicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}