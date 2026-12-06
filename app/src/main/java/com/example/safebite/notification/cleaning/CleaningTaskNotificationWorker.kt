package com.example.safebite.notification.cleaning

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.safebite.data.cleaning.CleaningTaskRepository
import com.example.safebite.model.CleaningTask
import com.example.safebite.model.CleaningTaskStatus
import com.example.safebite.notification.NotificationHelper
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.Instant

class CleaningTaskNotificationWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        const val KEY_USER_ID = "user_id"
        const val KEY_USER_ROLE = "user_role"

        private val workerMutex = Mutex()

        private const val PREFS_NAME = "CleaningTaskNotificationPrefs"
        private const val KEY_INITIALIZED = "initialized"
        private const val KEY_KNOWN_TASK_IDS = "known_task_ids"
    }

    override suspend fun doWork(): Result = workerMutex.withLock {

        val userId = inputData.getString(KEY_USER_ID)
            ?: return@withLock Result.failure()

        val role = inputData.getString(KEY_USER_ROLE)
            ?: return@withLock Result.failure()

        try {

            if (role != "staff" && role != "manager") {
                return@withLock Result.failure()
            }

            val repository = CleaningTaskRepository()

            val tasks = when (role) {
                "staff" -> repository.getMyTasks(userId)
                "manager" -> repository.allTasks()
                else -> emptyList()
            }
            // Cancel notifications for completed tasks
            tasks.forEach { task ->

                if (task.status == CleaningTaskStatus.COMPLETED) {

                    // Cancel Staff notifications
                    NotificationHelper.cancelNotification(
                        applicationContext,
                        task.id.hashCode()
                    )

                    NotificationHelper.cancelNotification(
                        applicationContext,
                        "pending_${task.id}".hashCode()
                    )

                    NotificationHelper.cancelNotification(
                        applicationContext,
                        "due_${task.id}".hashCode()
                    )

                    // Cancel Manager overdue notification
                    NotificationHelper.cancelNotification(
                        applicationContext,
                        "overdue_${task.id}".hashCode()
                    )

                    // Cancel Staff overdue notification
                    NotificationHelper.cancelNotification(
                        applicationContext,
                        "staff_overdue_${task.id}".hashCode()
                    )
                }
            }

            val prefs = applicationContext.getSharedPreferences(
                PREFS_NAME,
                Context.MODE_PRIVATE
            )

            val preferenceKey = "${KEY_KNOWN_TASK_IDS}_$userId"

            val currentTaskIds = tasks.map { it.id }.toSet()

            val initialized = prefs.getBoolean(
                "${KEY_INITIALIZED}_$userId",
                false
            )

            val previousTaskIds = prefs.getStringSet(
                preferenceKey,
                emptySet()
            )?.toSet() ?: emptySet()
            // Detect rescheduled tasks and cancel old notifications
            tasks.forEach { task ->

                val currentDueKey = "${task.dueDate}_${task.dueTime}"

                val cycleKey = "last_due_cycle_${userId}_${task.id}"

                val previousDueKey = prefs.getString(
                    cycleKey,
                    null
                )

                // Due date or time has changed.
                if (
                    previousDueKey != null &&
                    previousDueKey != currentDueKey
                ) {

                    // Cancel old Pending Reminder
                    NotificationHelper.cancelNotification(
                        applicationContext,
                        "pending_${task.id}".hashCode()
                    )

                    // Cancel old Due Time Reminder
                    NotificationHelper.cancelNotification(
                        applicationContext,
                        "due_${task.id}".hashCode()
                    )

                    // Cancel old Manager Overdue Notification
                    NotificationHelper.cancelNotification(
                        applicationContext,
                        "overdue_${task.id}".hashCode()
                    )

                    // Cancel old Staff Overdue Notification
                    NotificationHelper.cancelNotification(
                        applicationContext,
                        "staff_overdue_${task.id}".hashCode()
                    )
                }

                // Save the current due cycle
                prefs.edit()
                    .putString(cycleKey, currentDueKey)
                    .apply()
            }

            // New Task Notification
            val processedTaskIds = currentTaskIds.toMutableSet()

            if (role == "staff" && initialized) {

                val newTasks = tasks.filter { task ->
                    task.id !in previousTaskIds &&
                            task.status == CleaningTaskStatus.PENDING
                }

                newTasks.forEach { task ->

                    val notificationSent = NotificationHelper.showNotification(
                        context = applicationContext,
                        title = "New Cleaning Task",
                        message = "You have been assigned a new cleaning task: ${task.taskName}.",
                        notificationId = task.id.hashCode(),
                        taskId = task.id
                    )

                    // Retry during the next sync if notification was not submitted.
                    if (!notificationSent) {
                        processedTaskIds.remove(task.id)
                    }
                }
            }

            // Pending Reminder
            if (role == "staff") {

                val now = Instant.now()
                val zoneId = ZoneId.systemDefault()

                tasks.forEach { task ->

                    if (task.status != CleaningTaskStatus.PENDING) {
                        return@forEach
                    }

                    val dueDateTime = getDueDateTime(task, zoneId)
                        ?: return@forEach

                    val dueKey = "${task.dueDate}_${task.dueTime}"

                    val reminderKey =
                        "pending_reminder_${userId}_${task.id}"

                    val previousReminderDue = prefs.getString(
                        reminderKey,
                        null
                    )

                    // Already handled this due cycle.
                    if (previousReminderDue == dueKey) {
                        return@forEach
                    }

                    val remainingTime = Duration.between(
                        now,
                        dueDateTime
                    )

                    // Only notify when remaining time is positive and below 30 minutes.
                    if (
                        remainingTime > Duration.ZERO &&
                        remainingTime < Duration.ofMinutes(30)
                    ) {

                        val createdAt = try {
                            OffsetDateTime.parse(task.createdAt).toInstant()
                        } catch (e: Exception) {
                            null
                        }

                        if (createdAt == null) {
                            return@forEach
                        }

                        val timeFromCreationToDue = Duration.between(
                            createdAt,
                            dueDateTime
                        )

                        if (timeFromCreationToDue >= Duration.ofMinutes(30)) {

                            val notificationSent = NotificationHelper.showNotification(
                                context = applicationContext,
                                title = "Cleaning Task Reminder",
                                message = "You still have an unfinished cleaning task. Please complete it before the due time.",
                                notificationId = "pending_${task.id}".hashCode(),
                                taskId = task.id
                            )

                            if (!notificationSent) {
                                return@forEach
                            }
                        }

                        // Save after successful notification or intentional suppression.
                        prefs.edit()
                            .putString(reminderKey, dueKey)
                            .apply()
                    }
                }
            }

            // Due Time Reminder
            if (role == "staff") {

                val now = Instant.now()
                val zoneId = ZoneId.systemDefault()

                tasks.forEach { task ->

                    if (task.status != CleaningTaskStatus.PENDING) {
                        return@forEach
                    }

                    val dueDateTime = getDueDateTime(task, zoneId)
                        ?: return@forEach

                    val dueKey = "${task.dueDate}_${task.dueTime}"

                    val reminderKey =
                        "due_reminder_${userId}_${task.id}"

                    val previousReminderDue = prefs.getString(
                        reminderKey,
                        null
                    )

                    // Already handled this due cycle.
                    if (previousReminderDue == dueKey) {
                        return@forEach
                    }

                    // Send when the due time has been reached.
                    if (!now.isBefore(dueDateTime)) {

                        val notificationSent = NotificationHelper.showNotification(
                            context = applicationContext,
                            title = "Cleaning Task Due",
                            message = "Your cleaning task is due now. Please complete it as soon as possible.",
                            notificationId = "due_${task.id}".hashCode(),
                            taskId = task.id
                        )

                        if (notificationSent) {
                            prefs.edit()
                                .putString(reminderKey, dueKey)
                                .apply()
                        }
                    }
                }
            }


// Staff Overdue Notification
            if (role == "staff") {

                val now = Instant.now()
                val zoneId = ZoneId.systemDefault()

                tasks.forEach { task ->

                    // Only check overdue tasks.
                    if (task.status != CleaningTaskStatus.OVERDUE) {
                        return@forEach
                    }

                    val dueDateTime = getDueDateTime(task, zoneId)
                        ?: return@forEach

                    // Confirm that the due time has passed.
                    if (now.isBefore(dueDateTime)) {
                        return@forEach
                    }

                    val dueKey = "${task.dueDate}_${task.dueTime}"

                    val notificationKey =
                        "staff_overdue_${userId}_${task.id}"

                    val previousDue = prefs.getString(
                        notificationKey,
                        null
                    )

                    // Already notified for this due cycle.
                    if (previousDue == dueKey) {
                        return@forEach
                    }

                    val notificationSent = NotificationHelper.showNotification(
                        context = applicationContext,
                        title = "Overdue Cleaning Task",
                        message = "Your cleaning task is overdue. Please complete it as soon as possible.",
                        notificationId = "staff_overdue_${task.id}".hashCode(),
                        taskId = task.id
                    )

                    if (notificationSent) {
                        prefs.edit()
                            .putString(notificationKey, dueKey)
                            .apply()
                    }
                }
            }


            // Manager Overdue Notification
            if (role == "manager") {

                val now = Instant.now()
                val zoneId = ZoneId.systemDefault()

                tasks.forEach { task ->

                    if (
                        task.status != CleaningTaskStatus.PENDING &&
                        task.status != CleaningTaskStatus.OVERDUE
                    ) {
                        return@forEach
                    }

                    val dueDateTime = getDueDateTime(task, zoneId)
                        ?: return@forEach

                    val dueKey = "${task.dueDate}_${task.dueTime}"

                    val notificationKey =
                        "manager_overdue_${userId}_${task.id}"

                    val previousDue = prefs.getString(
                        notificationKey,
                        null
                    )

                    // Already notified for this due cycle.
                    if (previousDue == dueKey) {
                        return@forEach
                    }

                    // Notify manager when the task becomes overdue.
                    if (!now.isBefore(dueDateTime)) {
                        // Update task status in Supabase
                        repository.updateTaskStatus(
                            id = task.id,
                            status = "OVERDUE"
                        )

                        val notificationSent = NotificationHelper.showNotification(
                            context = applicationContext,
                            title = "Overdue Cleaning Task",
                            message = "A cleaning task is overdue. Please check the task status.",
                            notificationId = "overdue_${task.id}".hashCode(),
                            taskId = task.id
                        )

                        if (notificationSent) {
                            prefs.edit()
                                .putString(notificationKey, dueKey)
                                .apply()
                        }
                    }
                }
            }

            // Save the latest task IDs.
            prefs.edit()
                .putStringSet(preferenceKey, processedTaskIds)
                .putBoolean("${KEY_INITIALIZED}_$userId", true)
                .apply()

            Result.success()

        } catch (e: Exception) {
            Result.retry()
        }
    }

    private fun getDueDateTime(
        task: CleaningTask,
        zoneId: ZoneId
    ): Instant? {

        return try {

            val date = LocalDate.parse(task.dueDate)
            val time = LocalTime.parse(task.dueTime)

            date.atTime(time)
                .atZone(zoneId)
                .toInstant()

        } catch (e: Exception) {
            null
        }
    }
}