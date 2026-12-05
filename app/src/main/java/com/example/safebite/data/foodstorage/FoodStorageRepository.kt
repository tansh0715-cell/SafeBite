package com.example.safebite.data.foodstorage

import com.example.safebite.data.supabase.supabase
import com.example.safebite.model.FoodStorageRecord
import com.example.safebite.model.UserProfile
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant
import java.util.UUID
import kotlin.time.Duration.Companion.minutes

@Serializable
private data class FoodStorageInsert(
    val id: String,
    @SerialName("food_name") val foodName: String,
    @SerialName("storage_location") val storageLocation: String,
    @SerialName("purchase_date") val purchaseDate: String,
    @SerialName("expiry_date") val expiryDate: String,
    val remarks: String?,
    @SerialName("food_photo_url") val foodPhotoUrl: String?,
    @SerialName("recorded_by") val recordedBy: String
)

@Serializable
private data class FoodStorageUpdate(
    @SerialName("food_name") val foodName: String,
    @SerialName("storage_location") val storageLocation: String,
    @SerialName("purchase_date") val purchaseDate: String,
    @SerialName("expiry_date") val expiryDate: String,
    val remarks: String?,
    @SerialName("food_photo_url") val foodPhotoUrl: String?,
    @SerialName("updated_at") val updatedAt: String
)

@Serializable
private data class StaffNameResult(
    val name: String
)

class FoodStorageRepository {
    // Get all food storage records
    suspend fun allRecords(): List<FoodStorageRecord> =
        supabase.from("food_storage_records").select {
        order("expiry_date", Order.ASCENDING)
    }.decodeList()

    // Get one food storage record by ID
    suspend fun getRecord(id: String): FoodStorageRecord = supabase.from("food_storage_records").select {
        filter {
            eq("id", id)
        }
    }.decodeSingle()

    // Get staff name using recorded_by (profiles.id)
    suspend fun getStaffName(userId: String): String {
        val result = supabase.postgrest.rpc(
            "get_staff_name",
            buildJsonObject {
                put("p_user_id", userId)
            }
        ).decodeSingle<StaffNameResult>()

        return result.name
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

        val recordId = UUID.randomUUID().toString()

        supabase.from("food_storage_records").insert(
            FoodStorageInsert(
                id = recordId,
                foodName = foodName,
                storageLocation = storageLocation,
                purchaseDate = purchaseDate,
                expiryDate = expiryDate,
                remarks = remarks.ifBlank { null },
                foodPhotoUrl = foodPhotoUrl,
                recordedBy = recordedBy
            )
        )

        return recordId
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
        supabase.from("food_storage_records").update(
            FoodStorageUpdate(
                foodName = foodName,
                storageLocation = storageLocation,
                purchaseDate = purchaseDate,
                expiryDate = expiryDate,
                remarks = remarks.ifBlank { null },
                foodPhotoUrl = foodPhotoUrl,
                updatedAt = Instant.now().toString()
            )
        ) {
            filter {
                eq("id", id)
            }
        }
    }

    // Upload food storage photo to Supabase Storage
    suspend fun uploadFoodPhoto(
        recordId: String,
        userId: String,
        photoBytes: ByteArray,
        fileExtension: String = "jpg"
    ): String {

        require(recordId.isNotBlank()) {
            "Food record ID is required"
        }

        require(userId.isNotBlank()) {
            "User ID is required"
        }

        require(photoBytes.isNotEmpty()) {
            "Photo file is empty"
        }

        val extension = fileExtension
            .trim()
            .lowercase()
            .removePrefix(".")

        require(extension in listOf("jpg", "jpeg", "png", "webp")) {
            "Unsupported photo format"
        }

        val photoPath = "$userId/$recordId/${UUID.randomUUID()}.$extension"

        supabase.storage
            .from("food-storage-photos")
            .upload(photoPath, photoBytes) {
                upsert = false
            }

        return photoPath
    }

    // Delete a food photo from Supabase Storage
    suspend fun deleteFoodPhoto(photoPath: String) {
        if (photoPath.isBlank()) return

        supabase.storage
            .from("food-storage-photos")
            .delete(photoPath)
    }

    // Delete an existing food storage record and its photo
    suspend fun deleteRecord(id: String) {
        require(id.isNotBlank()) { "Food record ID is required" }

        // Get the record before deleting it
        val record: FoodStorageRecord = getRecord(id)

        // Delete the database record
        supabase.from("food_storage_records").delete {
            filter {
                eq("id", id)
            }
        }

        // Delete the photo separately (best effort)
        val photoPath = record.foodPhotoUrl

        if (!photoPath.isNullOrBlank()) {
            try {
                supabase.storage
                    .from("food-storage-photos")
                    .delete(photoPath)
            } catch (e: Exception) {
                println("Warning: Failed to delete food photo: ${e.message}")
            }
        }
    }

    // Generate a temporary URL for viewing a private food photo
    suspend fun getFoodPhotoSignedUrl(photoPath: String): String {
        require(photoPath.isNotBlank()) {
            "Photo path is required"
        }

        return supabase.storage
            .from("food-storage-photos")
            .createSignedUrl(
                path = photoPath,
                expiresIn = 60.minutes
            )
    }
}