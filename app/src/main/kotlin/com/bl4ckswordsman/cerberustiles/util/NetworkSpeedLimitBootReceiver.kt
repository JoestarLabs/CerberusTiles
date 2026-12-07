package com.bl4ckswordsman.cerberustiles.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.bl4ckswordsman.cerberustiles.SettingsUtils

/**
 * Restores the persistent Download Speed Limit notification after device reboot or app update
 * if throttling is still active in system global settings.
 */
class NetworkSpeedLimitBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }
        if (!SettingsUtils.NetworkSpeed.isSupported()) return

        val currentLimit = SettingsUtils.NetworkSpeed.getCurrentSpeedLimit(context)
        NetworkSpeedLimitNotificationManager.syncNotification(context, currentLimit)
    }
}
