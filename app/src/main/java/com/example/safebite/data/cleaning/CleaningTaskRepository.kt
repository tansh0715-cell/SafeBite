package com.example.safebite.data.cleaning

import com.example.safebite.data.supabase.supabase
import com.example.safebite.model.CleaningTask
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order

class CleaningTaskRepository{
    // Get all cleaning tasks
    suspend fun allTasks(): List<CleaningTask> = supabase.from("cleaning_tasks").select {
        order("due_date", Order.ASCENDING)
    }.decodeList()

    // Get one cleaning task by ID
    suspend fun getTask(id: String): CleaningTask = supabase.from("cleaning_tasks").select {
        filter {
            eq("id", id)
        }
    }.decodeSingle()

    suspend fun getMyTasks(staffId: String): List<CleaningTask> = supabase.from("cleaning_tasks").select {
        filter {
            eq("assigned_to", staffId)
        }
        order("due_date", Order.ASCENDING)
    }.decodeList()
}