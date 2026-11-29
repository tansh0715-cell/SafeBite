package com.example.safebite.viewmodel

import android.util.Log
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

    // Create Task states
    var isCreating by mutableStateOf(false)
    var createError by mutableStateOf<String?>(null)
    var createSuccess by mutableStateOf(false)

    // ID of the newly created task for UI highlighting
    var newlyCreatedTaskId by mutableStateOf<String?>(null)

    // Update Task states
    var isUpdating by mutableStateOf(false)
    var updateError by mutableStateOf<String?>(null)
    var updateSuccess by mutableStateOf(false)

    var search by mutableStateOf("")
    var statusFilter by mutableStateOf("All")
    var staffFilter by mutableStateOf("All")

    val statusFilters = listOf(
        "All", "Pending", "Completed", "Overdue"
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
                CleaningTaskStatus.COMPLETED -> "Completed"
                CleaningTaskStatus.OVERDUE -> "Overdue"
            }
        }
    }

    // Get staff name
    fun staffName(staffId: String): String {
        return staffList.find { it.id == staffId }?.name
            ?: "Unknown staff"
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
                    staffList = staffRepo.getActiveStaffList()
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

    // Create a new cleaning task
    fun createTask(
        cleaningArea: String,
        taskName: String,
        description: String,
        assignedTo: String,
        dueDate: String,
        dueTime: String,
        managerId: String
    ) {
        if (isCreating) return

        viewModelScope.launch {
            isCreating = true
            createError = null
            createSuccess = false
            newlyCreatedTaskId = null

            try {
                // Insert task into Supabase and get its ID
                val createdTaskId = taskRepo.createTask(
                    cleaningArea = cleaningArea,
                    taskName = taskName,
                    description = description,
                    assignedTo = assignedTo,
                    dueDate = dueDate,
                    dueTime = dueTime,
                    createdBy = managerId
                )

                // Store the newly created task ID
                newlyCreatedTaskId = createdTaskId

                // Insert succeeded
                createSuccess = true

                //Refresh task list separately
                try {
                    tasks = taskRepo.allTasks()
                    error = null
                } catch (e: Exception) {
                    Log.e("CleaningTaskViewModel", "Task inserted but refresh failed", e)

                    error = "Task created, but failed to refresh the task list."
                }

            } catch (e: Exception) {
                Log.e("CleaningTaskViewModel", "Create task failed", e)

                createError = "Could not create cleaning task: ${e.message}"

            } finally {
                isCreating = false
            }
        }
    }

    // Update an existing cleaning task
    fun updateTask(
        taskId: String,
        cleaningArea: String,
        taskName: String,
        description: String,
        assignedTo: String,
        dueDate: String,
        dueTime: String
    ) {
        if (isUpdating) return

        viewModelScope.launch {
            isUpdating = true
            updateError = null
            updateSuccess = false

            try {
                // Update existing task in Supabase
                taskRepo.updateTask(
                    id = taskId,
                    cleaningArea = cleaningArea,
                    taskName = taskName,
                    description = description,
                    assignedTo = assignedTo,
                    dueDate = dueDate,
                    dueTime = dueTime
                )

                // Update succeeded
                updateSuccess = true

                // Step 2: Refresh Manager task list
                try {
                    tasks = taskRepo.allTasks()
                    error = null
                } catch (e: Exception) {
                    Log.e(
                        "CleaningTaskViewModel",
                        "Task updated but refresh failed",
                        e
                    )

                    error = "Task updated, but failed to refresh the task list."
                }

            } catch (e: Exception) {
                Log.e(
                    "CleaningTaskViewModel",
                    "Update task failed",
                    e
                )

                updateError = "Could not update cleaning task: ${e.message}"

            } finally {
                isUpdating = false
            }
        }
    }

    // Reset Update Task result
    fun resetUpdateState() {
        updateError = null
        updateSuccess = false
    }

    // Reset Create Task result before another submission
    fun resetCreateState() {
        createError = null
        createSuccess = false
    }
}
