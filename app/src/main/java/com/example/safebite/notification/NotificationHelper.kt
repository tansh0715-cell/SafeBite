package com.example.safebite.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import android.app.PendingIntent
import android.content.Intent
import com.example.safebite.MainActivity

object NotificationHelper {

    private const val CHANNEL_ID = "safebite_cleaning_notifications"
    private const val CHANNEL_NAME = "Cleaning Task Notifications"

    private const val FOOD_CHANNEL_ID = "safebite_food_storage_notifications"
    private const val FOOD_CHANNEL_NAME = "Food Storage Notifications"

    // Create notification channel

    fun createNotificationChannel(context: Context) {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            // Cleaning Task Notification Channel
            val cleaningChannel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for cleaning tasks"
            }

            // Food Storage Notification Channel
            val foodChannel = NotificationChannel(
                FOOD_CHANNEL_ID,
                FOOD_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for food expiry reminders"
            }

            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE)
                        as NotificationManager

            notificationManager.createNotificationChannel(cleaningChannel)
            notificationManager.createNotificationChannel(foodChannel)
        }
    }

    // Display local notification
    fun showNotification(
        context: Context,
        title: String,
        message: String,
        notificationId: Int,
        taskId: String
    ): Boolean {

        // Check notification permission on Android 13+
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            return false
        }

        return try {

            // Pass the specific task ID to MainActivity
            val intent = Intent(context, MainActivity::class.java).apply {
                putExtra("notification_task_id", taskId)
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or
                        PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(
                context,
                CHANNEL_ID
            )
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText(message)
                )
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

            NotificationManagerCompat
                .from(context)
                .notify(notificationId, notification)

            true

        } catch (e: SecurityException) {
            false
        }
    }

    fun showFoodStorageNotification(
        context: Context,
        title: String,
        message: String,
        notificationId: Int,
        foodRecordId: String
    ): Boolean {

        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            return false
        }

        return try {

            val intent = Intent(context, MainActivity::class.java).apply {
                putExtra("notification_food_id", foodRecordId)

                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or
                        PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(
                context,
                FOOD_CHANNEL_ID
            )
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(
                    NotificationCompat.BigTextStyle().bigText(message)
                )
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

            NotificationManagerCompat
                .from(context)
                .notify(notificationId, notification)

            true

        } catch (e: SecurityException) {
            false
        }
    }

    // Cancel an existing notification
    fun cancelNotification(
        context: Context,
        notificationId: Int
    ) {
        NotificationManagerCompat
            .from(context)
            .cancel(notificationId)
    }

    // Cancel Food Storage notifications for a specific record
    fun cancelFoodStorageNotifications(
        context: Context,
        foodRecordId: String
    ) {
        cancelNotification(
            context,
            "${foodRecordId}_expiring".hashCode()
        )

        cancelNotification(
            context,
            "${foodRecordId}_expired".hashCode()
        )
    }
}
