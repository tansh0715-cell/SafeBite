package com.example.safebite.notification.cleaning

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

object CleaningTaskNotificationScheduler {
    private const val PERIODIC_INTERVAL = 15L

    fun syncNow(
        context: Context,
        userId: String,
        userRole: String
    ) {
        val workManager = WorkManager.getInstance(context)

        val inputData = workDataOf(
            CleaningTaskNotificationWorker.KEY_USER_ID to userId,
            CleaningTaskNotificationWorker.KEY_USER_ROLE to userRole
        )

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val syncWork =
            OneTimeWorkRequestBuilder<CleaningTaskNotificationWorker>()
                .setInputData(inputData)
                .setConstraints(constraints)
                .build()

        val workName = if (userRole == "staff") {
            "cleaning_task_staff_sync_$userId"
        } else {
            "cleaning_task_foreground_sync_$userId"
        }

        workManager.enqueueUniqueWork(
            workName,
            ExistingWorkPolicy.KEEP,
            syncWork
        )
    }

    fun start(
        context: Context,
        userId: String,
        userRole: String
    ) {

        val workManager = WorkManager.getInstance(context)

        val inputData = workDataOf(
            CleaningTaskNotificationWorker.KEY_USER_ID to userId,
            CleaningTaskNotificationWorker.KEY_USER_ROLE to userRole
        )

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        // Run one synchronization immediately after login.
        val immediateWork =
            OneTimeWorkRequestBuilder<CleaningTaskNotificationWorker>()
                .setInputData(inputData)
                .setConstraints(constraints)
                .build()

        val workName = if (userRole == "staff") {
            "cleaning_task_staff_sync_$userId"
        } else {
            "cleaning_task_sync_now_$userId"
        }

        workManager.enqueueUniqueWork(
            workName,
            ExistingWorkPolicy.KEEP,
            immediateWork
        )

        // Periodically synchronize tasks in the background.
        val periodicWork =
            PeriodicWorkRequestBuilder<CleaningTaskNotificationWorker>(
                PERIODIC_INTERVAL,
                TimeUnit.MINUTES
            )
                .setInputData(inputData)
                .setConstraints(constraints)
                .build()

        workManager.enqueueUniquePeriodicWork(
            "cleaning_task_periodic_sync_$userId",
            ExistingPeriodicWorkPolicy.UPDATE,
            periodicWork
        )
    }

    fun stop(context: Context, userId: String) {

        val workManager = WorkManager.getInstance(context)

        // Cancel all cleaning task notification work for this user.
        workManager.cancelUniqueWork("cleaning_task_sync_now_$userId")
        workManager.cancelUniqueWork("cleaning_task_foreground_sync_$userId")
        workManager.cancelUniqueWork("cleaning_task_periodic_sync_$userId")
        workManager.cancelUniqueWork("cleaning_task_staff_sync_$userId")
    }
}