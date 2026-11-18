
package com.example.safebite.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.safebite.data.cleaning.CleaningTaskRepository
import com.example.safebite.data.staff.StaffRepository
import com.example.safebite.model.CleaningTask
import com.example.safebite.model.CleaningTaskStatus
import com.example.safebite.model.StaffProfile
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class CleaningTaskViewModel : ViewModel() {

    private val taskRepo = CleaningTaskRepository()
    private val staffRepo = StaffRepository()

    var tasks by mutableStateOf<List<CleaningTask>>(emptyList())
    var staffList by mutableStateOf<List<StaffProfile>>(emptyList())

    var isLoading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)

    var search by mutableStateOf("")
    var statusFilter by mutableStateOf("All")
    var staffFilter by mutableStateOf("All")

    val statusFilters = listOf(
        "All", "Pending", "In Progress", "Completed", "Overdue"
    )

    val staffFilters: List<String>
        get() = listOf("All") + staffList.map { it.name }

    // Check whether a task is overdue
    private fun isOverdue(task: CleaningTask): Boolean {
        if (task.status == CleaningTaskStatus.COMPLETED) return false

        return try {
            val dueDateTime = LocalDate.parse(task.dueDate)
                .atTime(LocalTime.parse(task.dueTime.take(8)))

            dueDateTime.isBefore(LocalDateTime.now())
        } catch (e: Exception) {
            false
        }
    }

    // Display task status
    fun displayStatus(task: CleaningTask): String {
        return if (isOverdue(task)) {
            "Overdue"
        } else {
            when (task.status) {
                CleaningTaskStatus.PENDING -> "Pending"
                CleaningTaskStatus.IN_PROGRESS -> "In Progress"
                CleaningTaskStatus.COMPLETED -> "Completed"
            }
        }
    }

    // Get staff name
    fun staffName(staffId: String): String {
        return staffList.find { it.id == staffId }?.name ?: "Unknown staff"
    }

    // Filter tasks
    val filteredTasks: List<CleaningTask>
        get() = tasks.filter { task ->

            val matchSearch =
                search.isBlank() ||
                        task.taskName.contains(search, ignoreCase = true) ||
                        task.cleaningArea.contains(search, ignoreCase = true)

            val matchStatus =
                statusFilter == "All" ||
                        displayStatus(task) == statusFilter

            val matchStaff =
                staffFilter == "All" ||
                        staffName(task.assignedTo) == staffFilter

            matchSearch && matchStatus && matchStaff
        }

    // Load tasks according to user role
    fun loadTasks(
        isManager: Boolean,
        userId: String
    ) {
        viewModelScope.launch {
            isLoading = true
            error = null

            try {
                tasks = if (isManager) {
                    taskRepo.allTasks()
                } else {
                    taskRepo.getMyTasks(userId)
                }

                // Only Manager needs staff information
                if (isManager) {
                    staffList = staffRepo.getStaffList()
                } else {
                    staffList = emptyList()
                }

                android.util.Log.d(
                    "CleaningTask",
                    "Loaded ${tasks.size} tasks"
                )

            } catch (e: Exception) {
                android.util.Log.e(
                    "CleaningTask",
                    "Failed to load cleaning tasks",
                    e
                )

                error = "Could not load cleaning tasks: ${e.message}"
            } finally {
                isLoading = false
            }
        }
    }
}