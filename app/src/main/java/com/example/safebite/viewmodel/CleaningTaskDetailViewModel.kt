package com.example.safebite.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.safebite.data.cleaning.CleaningTaskRepository
import com.example.safebite.data.staff.StaffRepository
import com.example.safebite.model.CleaningTask
import kotlinx.coroutines.launch

class CleaningTaskDetailViewModel : ViewModel() {
    private val taskRepo = CleaningTaskRepository()
    private val staffRepo = StaffRepository()

    var task by mutableStateOf<CleaningTask?>(null)
    var staffName by mutableStateOf("")

    var isLoading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)

    fun load(taskId: String) {
        viewModelScope.launch {
            isLoading = true
            error = null

            try {
                val loadedTask = taskRepo.getTask(taskId)
                task = loadedTask
                
                try {
                    val staff = staffRepo.getStaffList().find { it.id == loadedTask.assignedTo }
                    staffName = staff?.name ?: "Unknown staff"
                } catch (e: Exception) {
                    staffName = "Unknown staff"
                }
            } catch (e: Exception) {
                error = "Could not load cleaning task"
            }

            isLoading = false
        }
    }
}
