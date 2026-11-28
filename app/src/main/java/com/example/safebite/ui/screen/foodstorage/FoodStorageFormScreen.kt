package com.example.safebite.ui.screen.foodstorage

import android.net.Uri
import androidx.activity.compose.BackHandler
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
import coil3.compose.AsyncImage
import com.example.safebite.data.foodstorage.FoodStorageRepository
import com.example.safebite.ui.components.ConfirmDialog
import com.example.safebite.ui.components.DateField
import com.example.safebite.ui.components.FormField
import com.example.safebite.ui.components.PrimaryButton
import com.example.safebite.ui.components.SubScreenTopBar
import com.example.safebite.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class FoodStorageFormData(
    val foodName: String,
    val storageLocation: String,
    val purchaseDate: String,
    val expiryDate: String,
    val foodPhotoUri: String?,
    val removePhoto: Boolean,
    val remarks: String
)

private data class FoodStorageFormSnapshot(
    val foodName: String,
    val storageLocation: String,
    val purchaseDate: LocalDate?,
    val expiryDate: LocalDate?,
    val photo: String,
    val removePhoto: Boolean,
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
    var purchaseDate by remember { mutableStateOf<LocalDate?>(LocalDate.now()) }
    var expiryDate by remember { mutableStateOf<LocalDate?>(null) }
    var remarks by remember { mutableStateOf("") }
    var selectedPhoto by remember { mutableStateOf<Uri?>(null) }
    var removeExistingPhoto by remember { mutableStateOf(false) }
    var existingPhotoSignedUrl by remember { mutableStateOf<String?>(null) }

    var existingPhotoUrl by remember { mutableStateOf<String?>(null) }
    var isLoadingRecord by remember { mutableStateOf(recordId != null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    val repository = remember { FoodStorageRepository() }
    var initialFormSnapshot by remember(recordId) { mutableStateOf<FoodStorageFormSnapshot?>(null) }
    var showDiscardConfirmation by remember { mutableStateOf(false) }

    fun currentFormSnapshot(): FoodStorageFormSnapshot {
        return FoodStorageFormSnapshot(
            foodName = foodName,
            storageLocation = storageLocation,
            purchaseDate = purchaseDate,
            expiryDate = expiryDate,
            photo = selectedPhoto?.toString()
                ?: existingPhotoUrl.orEmpty(),
            remarks = remarks,
            removePhoto = removeExistingPhoto,
        )
    }

    LaunchedEffect(recordId) {
        if (recordId == null) {
            initialFormSnapshot = currentFormSnapshot()
        }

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
                initialFormSnapshot = currentFormSnapshot()

            } catch (e: Exception) {
                loadError = "Unable to load food record: ${e.message}"
            } finally {
                isLoadingRecord = false
            }
        }
    }
    LaunchedEffect(existingPhotoUrl) {
        existingPhotoSignedUrl = null

        if (!existingPhotoUrl.isNullOrBlank()) {
            try {
                existingPhotoSignedUrl =
                    repository.getFoodPhotoSignedUrl(existingPhotoUrl!!)
            } catch (e: Exception) {
                println("Failed to load food photo: ${e.message}")
            }
        }
    }

    val hasUnsavedChanges = initialFormSnapshot != null && currentFormSnapshot() != initialFormSnapshot
    fun handleBack() {
        if (hasUnsavedChanges) {
            showDiscardConfirmation = true
        } else {
            onBack()
        }
    }
    BackHandler(
        enabled = hasUnsavedChanges && !showDiscardConfirmation
    ) {
        showDiscardConfirmation = true
    }

    var showPurchasePicker by remember { mutableStateOf(false) }
    var showExpiryPicker by remember { mutableStateOf(false) }

    var foodNameError by remember { mutableStateOf(false) }
    var locationError by remember { mutableStateOf(false) }
    var expiryDateError by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            selectedPhoto = uri
            removeExistingPhoto = false
        }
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
            onBack = { handleBack() }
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
                DateField(
                    label = "Purchase Date",
                    value = purchaseDate,
                    onValueChange = { purchaseDate = it },
                    required = true
                )

                // Expiry Date
                DateField(
                    label = "Expiry Date",
                    value = expiryDate,
                    onValueChange = {
                        expiryDate = it
                        expiryDateError = purchaseDate?.let { purchase ->
                            it.isBefore(purchase)
                        } ?: false
                    },
                    required = true,
                    error = if (expiryDateError) {
                        "Expiry date cannot be earlier than purchase date"
                    } else null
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

                    if (selectedPhoto == null && (existingPhotoUrl.isNullOrBlank() || removeExistingPhoto)){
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
                                model = selectedPhoto ?: existingPhotoSignedUrl,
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

                                        if (!existingPhotoUrl.isNullOrBlank()) {
                                            removeExistingPhoto = true
                                        }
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
                FormField(
                    label = "Remarks",
                    value = remarks,
                    onValueChange = { remarks = it },
                    hint = "Enter remarks (optional)",
                    singleLine = false,
                    minLines = 3
                )
            }
        }

        // Bottom Save Button
        Surface(
            color = BackgroundWhite
        ) {
            PrimaryButton(
                text = if (isEditing) "Update Record" else "Save Record",
                onClick = {
                    foodNameError = foodName.isBlank()
                    locationError = storageLocation.isBlank()

                    expiryDateError = expiryDate == null ||
                            expiryDate!!.isBefore(purchaseDate!!)

                    val valid =
                        !foodNameError &&
                                !locationError &&
                                !expiryDateError

                    if (valid) {
                        onSave(
                            FoodStorageFormData(
                                foodName = foodName.trim(),
                                storageLocation = storageLocation.trim(),
                                purchaseDate = purchaseDate!!.format(databaseDateFormatter),
                                expiryDate = expiryDate!!.format(databaseDateFormatter),
                                foodPhotoUri = selectedPhoto?.toString(),
                                removePhoto = removeExistingPhoto,
                                remarks = remarks.trim()
                            )
                        )
                    }
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
    }

    if (showDiscardConfirmation) {
        ConfirmDialog(
            title = "Discard changes?",
            text = "You have unsaved changes. Are you sure you want to leave?",
            confirmText = "Discard",
            danger = true,
            onConfirm = {
                showDiscardConfirmation = false
                onBack()
            },
            onDismiss = {
                showDiscardConfirmation = false
            }
        )
    }
}