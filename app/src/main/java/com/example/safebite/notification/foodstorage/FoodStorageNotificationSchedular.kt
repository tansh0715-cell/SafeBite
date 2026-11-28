package com.example.safebite.notification.foodstorage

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

object FoodStorageNotificationScheduler {

    private const val WORK_NAME = "food_storage_notification_work"

    // Start Food Storage Notification checking
    fun start(
        context: Context,
        userId: String,
        userRole: String
    ) {
        val workManager = WorkManager.getInstance(context)

        val inputData = workDataOf(
            FoodStorageNotificationWorker.KEY_USER_ID to userId,
            FoodStorageNotificationWorker.KEY_USER_ROLE to userRole
        )

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        // Check immediately after starting
        val immediateWork =
            OneTimeWorkRequestBuilder<FoodStorageNotificationWorker>()
                .setInputData(inputData)
                .setConstraints(constraints)
                .build()

        workManager.enqueueUniqueWork(
            "${WORK_NAME}_immediate_$userId",
            ExistingWorkPolicy.KEEP,
            immediateWork
        )

        // Periodic background checking (minimum 15 minutes)
        val periodicWork =
            PeriodicWorkRequestBuilder<FoodStorageNotificationWorker>(
                15,
                TimeUnit.MINUTES
            )
                .setInputData(inputData)
                .setConstraints(constraints)
                .build()

        workManager.enqueueUniquePeriodicWork(
            "${WORK_NAME}_$userId",
            ExistingPeriodicWorkPolicy.KEEP,
            periodicWork
        )
    }

    // Trigger an immediate notification check after a record is updated
    fun checkNow(
        context: Context,
        userId: String,
        userRole: String
    ) {
        val workManager = WorkManager.getInstance(context)

        val inputData = workDataOf(
            FoodStorageNotificationWorker.KEY_USER_ID to userId,
            FoodStorageNotificationWorker.KEY_USER_ROLE to userRole
        )

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val immediateWork =
            OneTimeWorkRequestBuilder<FoodStorageNotificationWorker>()
                .setInputData(inputData)
                .setConstraints(constraints)
                .build()

        workManager.enqueueUniqueWork(
            "${WORK_NAME}_immediate_$userId",
            ExistingWorkPolicy.REPLACE,
            immediateWork
        )
    }

    // Stop Food Storage Notification checking
    fun stop(
        context: Context,
        userId: String
    ) {
        val workManager = WorkManager.getInstance(context)

        workManager.cancelUniqueWork(
            "${WORK_NAME}_$userId"
        )

        workManager.cancelUniqueWork(
            "${WORK_NAME}_immediate_$userId"
        )
    }
}