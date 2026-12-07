package com.bl4ckswordsman.cerberustiles.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.bl4ckswordsman.cerberustiles.SettingsUtils
import com.bl4ckswordsman.cerberustiles.models.NetworkSpeedLimit

/**
 * Handles notification action taps ("Turn off" and "Cycle") for the Download Speed Limit
 * persistent status notification.
 */
class NetworkSpeedLimitActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return
        when (intent.action) {
            NetworkSpeedLimitNotificationManager.ACTION_DISABLE_SPEED_LIMIT -> {
                SettingsUtils.NetworkSpeed.setSpeedLimit(context, NetworkSpeedLimit.NO_LIMIT)
            }

            NetworkSpeedLimitNotificationManager.ACTION_CYCLE_SPEED_LIMIT -> {
                SettingsUtils.NetworkSpeed.cycleNextSpeedLimit(context)
            }
        }
    }
}
