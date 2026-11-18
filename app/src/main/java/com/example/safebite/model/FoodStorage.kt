package com.example.safebite.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FoodStorageRecord(
    val id: String,
    @SerialName("food_name") val foodName: String,
    @SerialName("storage_location") val storageLocation: String,
    @SerialName("purchase_date") val purchaseDate: String,
    @SerialName("expiry_date") val expiryDate: String,
    val remarks: String? = null,
    @SerialName("food_photo_url") val foodPhotoUrl: String? = null,
    @SerialName("recorded_by") val recordedBy: String
)