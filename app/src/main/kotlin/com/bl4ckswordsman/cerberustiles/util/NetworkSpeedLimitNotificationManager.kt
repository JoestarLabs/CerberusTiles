package com.bl4ckswordsman.cerberustiles.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.bl4ckswordsman.cerberustiles.R
import com.bl4ckswordsman.cerberustiles.activities.MainActivity
import com.bl4ckswordsman.cerberustiles.models.NetworkSpeedLimit

/**
 * Manages the persistent, silent status notification displayed while a network
 * download speed limit is active.
 */
object NetworkSpeedLimitNotificationManager {
    const val CHANNEL_ID = "network_speed_limit_status"
    const val NOTIFICATION_ID = 1001
    const val ACTION_DISABLE_SPEED_LIMIT =
        "com.bl4ckswordsman.cerberustiles.action.DISABLE_SPEED_LIMIT"
    const val ACTION_CYCLE_SPEED_LIMIT =
        "com.bl4ckswordsman.cerberustiles.action.CYCLE_SPEED_LIMIT"

    private const val REQUEST_CODE_OPEN_APP = 0
    private const val REQUEST_CODE_DISABLE = 1
    private const val REQUEST_CODE_CYCLE = 2

    /**
     * Returns true if the app is allowed to post notifications on this device.
     */
    fun canPostNotifications(context: Context): Boolean {
        val hasRuntimePermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        if (!hasRuntimePermission) return false
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            if (isChannelImportanceNone(notificationManager)) return false
        }
        return true
    }

    @androidx.annotation.RequiresApi(Build.VERSION_CODES.O)
    internal fun isChannelImportanceNone(notificationManager: NotificationManager?): Boolean {
        val channel = notificationManager?.getNotificationChannel(CHANNEL_ID) ?: return false
        return channel.importance == NotificationManager.IMPORTANCE_NONE
    }

    /**
     * Creates the low-importance notification channel if running on Android O+.
     */
    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.network_speed_limit_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.network_speed_limit_channel_description)
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    /**
     * Synchronizes the ongoing notification with [limit]:
     * cancels it when [NetworkSpeedLimit.isUnlimited] is true, or posts/updates it
     * when throttling is active and notification permission is granted.
     */
    @SuppressLint("MissingPermission")
    fun syncNotification(context: Context, limit: NetworkSpeedLimit) {
        if (limit.isUnlimited) {
            cancelNotification(context)
            return
        }

        if (!canPostNotifications(context)) return

        ensureNotificationChannel(context)

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return

        notificationManager.notify(NOTIFICATION_ID, buildNotification(context, limit))
    }

    private fun buildNotification(
        context: Context,
        limit: NetworkSpeedLimit
    ): android.app.Notification {
        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE_OPEN_APP,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val disablePendingIntent =
            createActionPendingIntent(context, REQUEST_CODE_DISABLE, ACTION_DISABLE_SPEED_LIMIT)
        val cyclePendingIntent =
            createActionPendingIntent(context, REQUEST_CODE_CYCLE, ACTION_CYCLE_SPEED_LIMIT)

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.rounded_network_check_24)
            .setContentTitle(context.getString(R.string.network_speed_limit_notification_title))
            .setContentText(
                context.getString(R.string.network_speed_limit_notification_text, limit.label)
            )
            .setContentIntent(contentPendingIntent)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(
                0,
                context.getString(R.string.network_speed_limit_action_turn_off),
                disablePendingIntent
            )
            .addAction(
                0,
                context.getString(R.string.network_speed_limit_action_cycle),
                cyclePendingIntent
            )
            .build()
    }

    private fun createActionPendingIntent(
        context: Context,
        requestCode: Int,
        actionName: String
    ): PendingIntent {
        val intent = Intent(context, NetworkSpeedLimitActionReceiver::class.java).apply {
            action = actionName
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /**
     * Cancels the active Download Limit notification if present.
     */
    fun cancelNotification(context: Context) {
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
        notificationManager.cancel(NOTIFICATION_ID)
    }
}
