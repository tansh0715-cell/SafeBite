package com.example.safebite.notification.foodstorage

import android.content.Context
import android.content.SharedPreferences
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.safebite.data.foodstorage.FoodStorageRepository
import com.example.safebite.model.FoodStorageRecord
import com.example.safebite.notification.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class FoodStorageNotificationWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        const val KEY_USER_ID = "user_id"
        const val KEY_USER_ROLE = "user_role"

        private const val PREF_NAME = "food_storage_notification_prefs"
    }

    private val repository = FoodStorageRepository()

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {

        try {
            val userId = inputData.getString(KEY_USER_ID)
                ?: return@withContext Result.failure()

            val userRole = inputData.getString(KEY_USER_ROLE)
                ?: return@withContext Result.failure()

            // Only active Staff should receive Food Storage Notifications
            if (userRole != "staff") {
                return@withContext Result.success()
            }

            val records = repository.allRecords()
            val preferences = applicationContext.getSharedPreferences(
                PREF_NAME,
                Context.MODE_PRIVATE
            )

            val today = LocalDate.now()

            for (record in records) {

                val expiryDate = try {
                    LocalDate.parse(record.expiryDate)
                } catch (e: Exception) {
                    continue
                }

                val daysUntilExpiry = ChronoUnit.DAYS.between(
                    today,
                    expiryDate
                )
                when {
                    // Food has expired
                    daysUntilExpiry < 0 -> {
                        sendNotificationOnce(
                            record = record,
                            type = "expired",
                            daysUntilExpiry = daysUntilExpiry,
                            preferences = preferences
                        )
                    }
                    // Food will expire within 3 days
                    daysUntilExpiry in 0L..3L -> {
                        sendNotificationOnce(
                            record = record,
                            type = "expiring",
                            daysUntilExpiry = daysUntilExpiry,
                            preferences = preferences
                        )
                    }
                }
            }

            Result.success()

        } catch (e: Exception) {
            Result.retry()
        }
    }


    private fun sendNotificationOnce(
        record: FoodStorageRecord,
        type: String,
        daysUntilExpiry: Long,
        preferences: SharedPreferences
    ){
        val notificationKey = "${record.id}_${record.expiryDate}_$type"

        // Prevent duplicate notifications
        if (preferences.getBoolean(notificationKey, false)) {
            return
        }

        val title: String
        val message: String

        when (type) {
            "expiring" -> {
                title = "Food Expiring Soon"
                message = if (daysUntilExpiry == 0L) {
                    "${record.foodName} expires today. Please check the food item."
                } else {
                    "${record.foodName} will expire in $daysUntilExpiry days. Please check the food item."
                }
            }

            "expired" -> {
                title = "Food Expired"
                message = "${record.foodName} has expired. Please check and remove the food item."
            }

            else -> return
        }

        val notificationId =
            "${record.id}_$type".hashCode()

        val notificationSent =
            NotificationHelper.showFoodStorageNotification(
                context = applicationContext,
                title = title,
                message = message,
                notificationId = notificationId,
                foodRecordId = record.id
            )

        // Only mark as sent if notification was successfully displayed
        if (notificationSent) {
            preferences.edit()
                .putBoolean(notificationKey, true)
                .apply()
        }
    }

}
