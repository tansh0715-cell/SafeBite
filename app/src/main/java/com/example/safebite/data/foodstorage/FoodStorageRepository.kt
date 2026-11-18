package com.example.safebite.data.foodstorage

import com.example.safebite.data.supabase.supabase
import com.example.safebite.model.FoodStorageRecord
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order

class FoodStorageRepository {
    // Get all food storage records
    suspend fun allRecords(): List<FoodStorageRecord> = supabase.from("food_storage_records").select {
        order("expiry_date", Order.ASCENDING)
    }.decodeList()

    // Get one food storage record by ID
    suspend fun getRecord(id: String): FoodStorageRecord = supabase.from("food_storage_records").select {
        filter {
            eq("id", id)
        }
    }.decodeSingle()
}