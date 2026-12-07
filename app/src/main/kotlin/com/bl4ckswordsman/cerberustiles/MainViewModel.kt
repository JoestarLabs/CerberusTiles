package com.bl4ckswordsman.cerberustiles

import android.content.Context
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.bl4ckswordsman.cerberustiles.SettingsUtils.canWriteSettings
import com.bl4ckswordsman.cerberustiles.models.NetworkSpeedLimit
import com.bl4ckswordsman.cerberustiles.models.RingerMode
import com.bl4ckswordsman.cerberustiles.util.NetworkSpeedLimitNotificationManager
import com.bl4ckswordsman.cerberustiles.util.Ringer

/**
 * Shared ViewModel holding settings state for Cerberus Tiles activities.
 *
 * All mutable settings state is managed here, refreshed on lifecycle resume,
 * and consumed reactively by the Compose UI layer.
 */
class MainViewModel : ViewModel() {
    /** Whether the app has WRITE_SETTINGS permission. */
    val canWrite = MutableLiveData<Boolean>()

    /** Whether adaptive brightness is currently enabled. */
    val isAdaptiveBrightnessOn = mutableStateOf(false)

    /** Whether vibration mode is currently active. */
    val isVibrationModeOn = mutableStateOf(false)

    /** Whether charging optimization (80% limit) is currently enabled. */
    val isChargingOptimizationOn = mutableStateOf(false)

    /** Whether the device supports charging optimization. */
    val isChargingOptimizationSupported = mutableStateOf(false)

    /** Whether the ADB-instructions dialog should be shown. */
    val showAdbDialog = mutableStateOf(false)

    /** The current ringer mode of the device. */
    val currentRingerMode = MutableLiveData(RingerMode.NORMAL)

    /** Whether the Smart Pixels AccessibilityService is enabled. */
    val isAccessibilityEnabled = MutableLiveData<Boolean>()

    /** Whether Smart Pixels is currently enabled. */
    val isSmartPixelsOn = mutableStateOf(false)

    /** Current intensity for Smart Pixels (10% to 90%, default 50%). */
    val smartPixelsIntensity = mutableFloatStateOf(SettingsUtils.SmartPixels.DEFAULT_INTENSITY)

    /** Whether Smart Pixels should pause during screen recording / casting. */
    val isSmartPixelsDisableOnCast = mutableStateOf(true)

    /** Whether Smart Pixels renders pitch-black pixels instead of dimmed pixels. */
    val isSmartPixelsPitchBlack = mutableStateOf(false)

    /** Whether network download rate limiting is supported on this device (Android 13+). */
    val isNetworkSpeedLimitSupported = mutableStateOf(false)

    /** Currently active network download speed limit. */
    val currentNetworkSpeedLimit = mutableStateOf(NetworkSpeedLimit.NO_LIMIT)

    /**
     * Updates the state of the canWrite setting.
     */
    fun updateCanWrite(context: Context) {
        canWrite.value = canWriteSettings(context)
    }

    /**
     * Updates the state of the adaptive brightness setting.
     */
    fun updateIsAdaptiveBrightnessOn(context: Context) {
        isAdaptiveBrightnessOn.value = SettingsUtils.Brightness.isAdaptiveBrightnessEnabled(context)
    }

    /**
     * Updates the state of the vibration mode setting.
     */
    fun updateIsVibrationModeOn(context: Context) {
        isVibrationModeOn.value = SettingsUtils.Vibration.isVibrationModeEnabled(context)
    }

    /**
     * Updates the state of the charging optimization setting.
     */
    fun updateIsChargingOptimizationOn(context: Context) {
        isChargingOptimizationSupported.value =
            SettingsUtils.Charging.isChargingOptimizationSupported(context)
        isChargingOptimizationOn.value =
            isChargingOptimizationSupported.value && SettingsUtils.Charging.isChargingOptimizationEnabled(
                context
            )
    }

    /**
     * Reads the current ringer mode from the device and updates [currentRingerMode].
     */
    fun updateCurrentRingerMode(context: Context) {
        currentRingerMode.value = Ringer.getCurrentRingerMode(context)
    }

    /**
     * Updates the state of the Smart Pixels settings and accessibility status.
     */
    fun updateSmartPixelsState(context: Context) {
        isAccessibilityEnabled.value =
            SettingsUtils.SmartPixels.isAccessibilityServiceEnabled(context)
        isSmartPixelsOn.value = SettingsUtils.SmartPixels.isSmartPixelsEnabled(context)
        smartPixelsIntensity.value = SettingsUtils.SmartPixels.getSmartPixelsIntensity(context)
        isSmartPixelsDisableOnCast.value = SettingsUtils.SmartPixels.isDisableOnCastEnabled(context)
        isSmartPixelsPitchBlack.value = SettingsUtils.SmartPixels.isPitchBlackEnabled(context)
    }

    /**
     * Updates the network speed limitation state.
     */
    fun updateNetworkSpeedLimitState(context: Context) {
        val supported = SettingsUtils.NetworkSpeed.isSupported()
        isNetworkSpeedLimitSupported.value = supported
        if (supported) {
            val current = SettingsUtils.NetworkSpeed.getCurrentSpeedLimit(context)
            currentNetworkSpeedLimit.value = current
            NetworkSpeedLimitNotificationManager.syncNotification(context, current)
        }
    }

    /**
     * Refreshes all settings states from the device.
     */
    fun refreshAll(context: Context) {
        updateCanWrite(context)
        updateIsAdaptiveBrightnessOn(context)
        updateIsVibrationModeOn(context)
        updateIsChargingOptimizationOn(context)
        updateCurrentRingerMode(context)
        updateSmartPixelsState(context)
        updateNetworkSpeedLimitState(context)
    }

    /**
     * Toggles adaptive brightness and updates [isAdaptiveBrightnessOn].
     */
    fun toggleAdaptiveBrightness(context: Context) {
        val params = SettingsUtils.SettingsToggleParams(
            context = context,
            onSettingChanged = { newValue -> isAdaptiveBrightnessOn.value = newValue }
        )
        SettingsUtils.Brightness.toggleAdaptiveBrightness(params)
    }

    /**
     * Sets charging optimization to [enabled] and updates [isChargingOptimizationOn],
     * showing [showAdbDialog] if `WRITE_SECURE_SETTINGS` is missing.
     */
    fun toggleChargingOptimization(context: Context, enabled: Boolean) {
        val params = SettingsUtils.SettingsToggleParams(
            context = context,
            onSettingChanged = { newValue -> isChargingOptimizationOn.value = newValue },
            onPermissionDenied = {
                updateIsChargingOptimizationOn(context)
                showAdbDialog.value = true
            }
        )
        SettingsUtils.Charging.setChargingOptimization(enabled, params)
    }

    /**
     * Toggles Smart Pixels and updates [isSmartPixelsOn].
     */
    fun toggleSmartPixels(context: Context, enabled: Boolean) {
        SettingsUtils.SmartPixels.setSmartPixelsEnabled(context, enabled)
        isSmartPixelsOn.value = enabled
    }
}
