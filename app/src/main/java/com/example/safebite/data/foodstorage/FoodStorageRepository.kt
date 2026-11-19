package com.example.safebite.data.foodstorage

import com.example.safebite.data.supabase.supabase
import com.example.safebite.model.FoodStorageRecord
import com.example.safebite.model.UserProfile
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
private data class FoodStorageInsert(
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
        val profile = supabase.from("profiles").select {
            filter {
                eq("id", userId)
            }
        }.decodeSingle<StaffNameResult>()

        return profile.name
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
    ) {
        supabase.from("food_storage_records").insert(
            FoodStorageInsert(
                foodName = foodName,
                storageLocation = storageLocation,
                purchaseDate = purchaseDate,
                expiryDate = expiryDate,
                remarks = remarks.ifBlank { null },
                foodPhotoUrl = foodPhotoUrl,
                recordedBy = recordedBy
            )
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
    
    // Delete a record
    suspend fun deleteRecord(id: String) {
        supabase.from("food_storage_records").delete {
            filter {
                eq("id", id)
            }
        }
    }
}

// Delete a food storage record
suspend fun deleteRecord(id: String) {
    supabase.from("food_storage_records").delete {
        filter {
            eq("id", id)
        }
    }
}

suspend fun getStaffName(userId: String): String {
    val profile = supabase
        .from("profiles")
        .select {
            filter {
                eq("id", userId)
            }
        }
        .decodeSingle<UserProfile>()

    return profile.name
}