package com.example.safebite.data.cleaning

import android.R.attr.order
import com.example.safebite.data.supabase.supabase
import com.example.safebite.model.CleaningTask
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import java.util.Locale.filter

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
}