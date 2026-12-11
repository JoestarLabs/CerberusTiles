package com.bl4ckswordsman.cerberustiles.quicksettingstiles

import android.content.ComponentName
import android.content.Context
import android.database.ContentObserver
import android.graphics.drawable.Icon
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import com.bl4ckswordsman.cerberustiles.R
import com.bl4ckswordsman.cerberustiles.SettingsUtils
import com.bl4ckswordsman.cerberustiles.util.NetworkSpeedLimitNotificationManager

/**
 * A [TileService] that displays the current network download rate limit and cycles through
 * available bandwidth limitation presets when tapped.
 */
class NetworkRateLimitTileService : TileService() {

    private var speedLimitObserver: ContentObserver? = null

    override fun onStartListening() {
        super.onStartListening()
        registerSpeedLimitObserver()
        updateTileFromCurrentLimit()
    }

    override fun onStopListening() {
        super.onStopListening()
        unregisterSpeedLimitObserver()
    }

    private fun updateTileFromCurrentLimit() {
        val tile = qsTile ?: return

        if (!SettingsUtils.NetworkSpeed.isSupported()) {
            tile.state = Tile.STATE_UNAVAILABLE
            tile.label = "Speed Limit"
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                tile.subtitle = "Unsupported"
            }
            tile.updateTile()
            return
        }

        val current = SettingsUtils.NetworkSpeed.getCurrentSpeedLimit(this)
        NetworkSpeedLimitNotificationManager.syncNotification(this, current)
        tile.state = if (current.isUnlimited) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
        tile.label = "Speed Limit"
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            tile.subtitle = current.label
        }
        tile.icon = Icon.createWithResource(this, R.drawable.rounded_network_check_24)
        tile.updateTile()
    }

    private fun registerSpeedLimitObserver() {
        if (!SettingsUtils.NetworkSpeed.isSupported() || speedLimitObserver != null) return
        val uri = Settings.Global.getUriFor(
            SettingsUtils.NetworkSpeed.INGRESS_RATE_LIMIT_BYTES_PER_SECOND
        ) ?: return
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                updateTileFromCurrentLimit()
            }
        }
        try {
            contentResolver.registerContentObserver(uri, false, observer)
            speedLimitObserver = observer
        } catch (_: Exception) {
            // Ignore in environments where contentResolver is unavailable
        }
    }

    private fun unregisterSpeedLimitObserver() {
        val observer = speedLimitObserver ?: return
        speedLimitObserver = null
        try {
            contentResolver.unregisterContentObserver(observer)
        } catch (_: Exception) {
            // Ignore if already unregistered
        }
    }

    override fun onClick() {
        super.onClick()
        val tile = qsTile ?: return

        if (!SettingsUtils.NetworkSpeed.isSupported()) {
            Toast.makeText(
                this,
                "Network speed limit requires Android 13+",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (!SettingsUtils.NetworkSpeed.canWriteSecureSettings(this)) {
            Toast.makeText(
                this,
                "Permission required: Grant WRITE_SECURE_SETTINGS via Shizuku or ADB",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val next = SettingsUtils.NetworkSpeed.cycleNextSpeedLimit(this)
        if (next != null) {
            tile.state = if (next.isUnlimited) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                tile.subtitle = next.label
            }
            tile.updateTile()
        }
    }

    companion object {
        /**
         * Requests the system to refresh the Speed Limit Quick Settings tile state.
         */
        fun requestTileUpdate(context: Context) {
            try {
                requestListeningState(
                    context.applicationContext,
                    ComponentName(context, NetworkRateLimitTileService::class.java)
                )
            } catch (_: Exception) {
                // Ignore if tile service is unavailable in this environment
            }
        }
    }
}
