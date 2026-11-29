
package com.example.safebite.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.safebite.data.foodstorage.FoodStorageRepository
import com.example.safebite.model.FoodStorageRecord
import kotlinx.coroutines.launch

class FoodStorageViewModel : ViewModel() {

    private val repository = FoodStorageRepository()

    // Food Storage List
    var records by mutableStateOf<List<FoodStorageRecord>>(emptyList())
        private set

    // Food Storage Detail
    var selectedRecord by mutableStateOf<FoodStorageRecord?>(null)
        private set

    var recordedByName by mutableStateOf("Loading...")
        private set

    // Loading and Error States
    var isLoading by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    // Delete Record States
    var isDeleting by mutableStateOf(false)
        private set

    var deleteError by mutableStateOf<String?>(null)
        private set

    var deleteSuccess by mutableStateOf(false)
        private set

    // Signed URLs for food photos
    private val _photoSignedUrls = mutableStateMapOf<String, String>()
    val photoSignedUrls: Map<String, String>
        get() = _photoSignedUrls

    // Load all food storage records
    fun loadRecords() {
        viewModelScope.launch {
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

    // Get an existing food storage record
    suspend fun getRecord(recordId: String): FoodStorageRecord {
        return repository.getRecord(recordId)
    }

    // Load one food storage record
    fun loadRecord(recordId: String) {
        viewModelScope.launch {
            isLoading = true
            error = null
            selectedRecord = null
            recordedByName = "Loading..."

            try {
                val record = repository.getRecord(recordId)
                selectedRecord = record

                recordedByName = try {
                    repository.getStaffName(record.recordedBy)
                } catch (e: Exception) {
                    "Unknown staff"
                }

                loadPhotoSignedUrl(record.foodPhotoUrl)
            } catch (e: Exception) {
                error = "Could not load food record: ${e.message}"
            } finally {
                isLoading = false
            }
        }
    }

    // Generate signed URL for a food photo
    fun loadPhotoSignedUrl(photoPath: String?) {
        if (photoPath.isNullOrBlank()) return
        if (_photoSignedUrls.containsKey(photoPath)) return

        viewModelScope.launch {
            try {
                val signedUrl = repository.getFoodPhotoSignedUrl(photoPath)
                _photoSignedUrls[photoPath] = signedUrl
            } catch (e: Exception) {
                // Keep the photo URL unavailable if loading fails.
            }
        }
    }

    // Insert a new food storage record
    suspend fun insertRecord(
        foodName: String,
        storageLocation: String,
        purchaseDate: String,
        expiryDate: String,
        remarks: String,
        foodPhotoUrl: String?,
        recordedBy: String
    ): String {
        return repository.insertRecord(
            foodName = foodName,
            storageLocation = storageLocation,
            purchaseDate = purchaseDate,
            expiryDate = expiryDate,
            remarks = remarks,
            foodPhotoUrl = foodPhotoUrl,
            recordedBy = recordedBy
        )
    }

    // Update an existing food storage record
    suspend fun updateRecord(
        id: String,
        foodName: String,
        storageLocation: String,
        purchaseDate: String,
        expiryDate: String,
        remarks: String,
        foodPhotoUrl: String?
    ) {
        repository.updateRecord(
            id = id,
            foodName = foodName,
            storageLocation = storageLocation,
            purchaseDate = purchaseDate,
            expiryDate = expiryDate,
            remarks = remarks,
            foodPhotoUrl = foodPhotoUrl
        )
    }

    // Upload food photo
    suspend fun uploadFoodPhoto(
        recordId: String,
        userId: String,
        photoBytes: ByteArray,
        fileExtension: String = "jpg"
    ): String {
        return repository.uploadFoodPhoto(
            recordId = recordId,
            userId = userId,
            photoBytes = photoBytes,
            fileExtension = fileExtension
        )
    }

    // Delete a food photo from Storage
    suspend fun deleteFoodPhoto(photoPath: String) {
        repository.deleteFoodPhoto(photoPath)
        _photoSignedUrls.remove(photoPath)
    }

    // Delete a food storage record
    suspend fun deleteRecord(recordId: String) {
        check(!isDeleting) {
            "A delete operation is already in progress."
        }

        isDeleting = true
        deleteError = null
        deleteSuccess = false

        try {
            // Wait until the record is successfully deleted from Supabase
            repository.deleteRecord(recordId)

            // Update the local list after successful deletion
            records = records.filterNot { it.id == recordId }

            if (selectedRecord?.id == recordId) {
                selectedRecord = null
            }

            deleteSuccess = true

        } catch (e: Exception) {
            deleteError = "Could not delete food record: ${e.message}"
            throw e

        } finally {
            isDeleting = false
        }
    }
}