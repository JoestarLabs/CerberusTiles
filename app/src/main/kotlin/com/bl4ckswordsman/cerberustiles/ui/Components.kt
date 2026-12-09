package com.bl4ckswordsman.cerberustiles.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.bl4ckswordsman.cerberustiles.R
import com.bl4ckswordsman.cerberustiles.SettingsUtils
import com.bl4ckswordsman.cerberustiles.models.BrightnessPreset
import com.bl4ckswordsman.cerberustiles.shizuku.GrantResult
import com.bl4ckswordsman.cerberustiles.shizuku.ShizukuManager
import com.bl4ckswordsman.cerberustiles.shizuku.ShizukuStatus
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku

/**
 * A switch with a label and optional leading icon. The label and icon row is clickable and toggles the switch.
 *
 * @param isSwitchedOn Whether the switch is currently in the on (checked) state.
 * @param onCheckedChange Callback invoked with the new checked state when the user
 *   taps the row or the switch directly.
 * @param label The text displayed next to the switch describing the setting.
 * @param modifier Optional [Modifier] applied to the outer [Card].
 * @param icon Optional leading icon composable displayed before the label.
 */
@Composable
fun SwitchWithLabel(
    isSwitchedOn: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = CircleShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onCheckedChange(!isSwitchedOn) }
                .padding(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 14.dp), // Inside padding
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp), // Space between label and switch
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (icon != null) {
                    icon()
                    Spacer(modifier = Modifier.width(16.dp))
                }
                Text(text = label)
            }
            Switch(
                checked = isSwitchedOn,
                onCheckedChange = { onCheckedChange(it) },
                colors = SwitchDefaults.colors(
                    checkedIconColor = MaterialTheme.colorScheme.primary
                ),
                thumbContent = if (isSwitchedOn) {
                    {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(SwitchDefaults.IconSize),
                        )
                    }
                } else {
                    null
                })
        }
    }
}

/**
 * A dialog guiding the user to grant `WRITE_SECURE_SETTINGS` either on-device via Shizuku
 * or from a PC using the displayed ADB command.
 *
 * @param context The application context used to interact with Shizuku, build the ADB command,
 *   and access the [ClipboardManager].
 * @param onDismiss Callback invoked when the dialog is dismissed.
 * @param onPermissionGranted Optional callback invoked when `WRITE_SECURE_SETTINGS` is
 *   successfully granted via Shizuku before the dialog dismisses.
 */
@Composable
fun AdbPermissionDialog(
    context: Context,
    onDismiss: () -> Unit,
    onPermissionGranted: () -> Unit = {}
) {
    val adbCommand =
        "adb shell pm grant ${context.packageName} android.permission.WRITE_SECURE_SETTINGS"
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var shizukuStatus by remember { mutableStateOf(ShizukuManager.getStatus(context)) }
    var isGranting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun executeShizukuGrant() {
        if (isGranting) return
        isGranting = true
        errorMessage = null
        coroutineScope.launch {
            when (val result = ShizukuManager.grantWriteSecureSettings(context)) {
                is GrantResult.Success -> {
                    isGranting = false
                    Toast.makeText(
                        context,
                        "WRITE_SECURE_SETTINGS granted via Shizuku",
                        Toast.LENGTH_SHORT
                    ).show()
                    onPermissionGranted()
                    onDismiss()
                }

                is GrantResult.Failure -> {
                    isGranting = false
                    errorMessage = result.reason
                    shizukuStatus = ShizukuManager.getStatus(context)
                }
            }
        }
    }

    DisposableEffect(context, lifecycleOwner) {
        val binderReceivedListener = Shizuku.OnBinderReceivedListener {
            shizukuStatus = ShizukuManager.getStatus(context)
        }
        val binderDeadListener = Shizuku.OnBinderDeadListener {
            shizukuStatus = ShizukuManager.getStatus(context)
        }
        val permissionResultListener =
            Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
                if (requestCode == ShizukuManager.REQUEST_CODE_SHIZUKU_PERMISSION) {
                    shizukuStatus = ShizukuManager.getStatus(context)
                    if (grantResult == PackageManager.PERMISSION_GRANTED) {
                        executeShizukuGrant()
                    } else {
                        errorMessage = "Shizuku permission was denied."
                    }
                }
            }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                shizukuStatus = ShizukuManager.getStatus(context)
            }
        }

        ShizukuManager.addBinderReceivedListenerSticky(binderReceivedListener)
        ShizukuManager.addBinderDeadListener(binderDeadListener)
        ShizukuManager.addRequestPermissionResultListener(permissionResultListener)
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            ShizukuManager.removeBinderReceivedListener(binderReceivedListener)
            ShizukuManager.removeBinderDeadListener(binderDeadListener)
            ShizukuManager.removeRequestPermissionResultListener(permissionResultListener)
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Permission Required") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "This feature requires the WRITE_SECURE_SETTINGS permission. Grant it once on-device with Shizuku or via ADB from a PC.",
                    style = MaterialTheme.typography.bodyMedium
                )

                Text(
                    text = "Option 1: Shizuku (No PC required)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )

                when (shizukuStatus) {
                    ShizukuStatus.READY, ShizukuStatus.PERMISSION_REQUIRED -> {
                        Button(
                            onClick = {
                                errorMessage = null
                                if (shizukuStatus == ShizukuStatus.READY) {
                                    executeShizukuGrant()
                                } else {
                                    ShizukuManager.requestPermission()
                                }
                            },
                            enabled = !isGranting,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isGranting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Granting...")
                            } else {
                                Text("Grant via Shizuku")
                            }
                        }
                    }

                    ShizukuStatus.NOT_RUNNING -> {
                        Text(
                            text = "Shizuku is installed but not running. Start it in the Shizuku app (via Wireless Debugging), then return here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(
                            onClick = { ShizukuManager.openShizukuApp(context) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Open Shizuku")
                        }
                    }

                    ShizukuStatus.PERMISSION_DENIED_PERMANENTLY -> {
                        Text(
                            text = "Shizuku access was denied. Open Shizuku to authorize Cerberus Tiles, then try again.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(
                            onClick = { ShizukuManager.openShizukuApp(context) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Open Shizuku")
                        }
                    }

                    ShizukuStatus.UNSUPPORTED_VERSION -> {
                        Text(
                            text = "Your installed Shizuku version is too old (v11+ required). Update Shizuku or use ADB below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    ShizukuStatus.NOT_INSTALLED -> {
                        Text(
                            text = "Install and start Shizuku to grant this permission directly on your device without a PC.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                HorizontalDivider()

                Text(
                    text = "Option 2: ADB Command (PC)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = adbCommand,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = {
                val clipboard =
                    context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("ADB Command", adbCommand)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
            }) {
                Text("Copy ADB")
            }
        }
    )
}

/**
 * A segmented button group for selecting screen brightness presets (Min, Balanced, Max).
 *
 * Each button applies the preset brightness level in real-time via
 * [SettingsUtils.Brightness.setScreenBrightness] and updates the selection state.
 *
 * @param context Application context used to read and set screen brightness.
 * @param modifier Optional [Modifier] applied to the root [Column].
 * @param isOverlayContext Whether this component is rendered inside an overlay
 *   (compact view with smaller icons and no labels).
 * @param initialPreset Optional initial preset to override system brightness lookup.
 * @param canWriteState Whether the app currently has permission to write system settings.
 * @param isAdaptiveBrightnessOn Whether adaptive brightness is currently enabled.
 *   When enabled, preset selection is disabled and no preset is marked as selected.
 * @param onTurnOffAdaptiveBrightness Optional callback to turn off adaptive brightness.
 * @param openPermissionSettings Callback to open the system write settings permission screen.
 * @param onPresetSelected Optional callback invoked when a preset is selected.
 */
@Composable
fun BrightnessPresetButtonGroup(
    context: Context,
    modifier: Modifier = Modifier,
    isOverlayContext: Boolean = false,
    initialPreset: BrightnessPreset? = null,
    canWriteState: Boolean = true,
    isAdaptiveBrightnessOn: Boolean = false,
    openPermissionSettings: (() -> Unit)? = null,
    onPresetSelected: ((BrightnessPreset) -> Unit)? = null
) {
    var selectedPreset by rememberSaveable {
        mutableStateOf(
            initialPreset ?: BrightnessPreset.fromBrightness(
                SettingsUtils.Brightness.getScreenBrightness(context)
            )
        )
    }
    var previousAdaptiveState by rememberSaveable { mutableStateOf(isAdaptiveBrightnessOn) }
    var hasInitialized by remember { mutableStateOf(false) }

    LaunchedEffect(isAdaptiveBrightnessOn) {
        if (!isAdaptiveBrightnessOn && ((!hasInitialized && initialPreset == null) || previousAdaptiveState)) {
            selectedPreset = BrightnessPreset.fromBrightness(
                SettingsUtils.Brightness.getScreenBrightness(context)
            )
        }
        hasInitialized = true
        previousAdaptiveState = isAdaptiveBrightnessOn
    }

    val presets = BrightnessPreset.entries

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
        ) {
            presets.forEachIndexed { index, preset ->
                val isSelected = !isAdaptiveBrightnessOn && selectedPreset == preset

                ToggleButton(
                    checked = isSelected,
                    onCheckedChange = {
                        if (isAdaptiveBrightnessOn) {
                            return@ToggleButton
                        }
                        if (!canWriteState) {
                            openPermissionSettings?.invoke()
                        } else {
                            val writeSucceeded =
                                SettingsUtils.Brightness.setScreenBrightness(context, preset.level)
                            if (writeSucceeded) {
                                selectedPreset = preset
                                onPresetSelected?.invoke(preset)
                            }
                        }
                    },
                    enabled = !isAdaptiveBrightnessOn,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { role = Role.RadioButton },
                    shapes = when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        presets.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                ) {
                    Icon(
                        painter = painterResource(
                            id = when (preset) {
                                BrightnessPreset.MIN -> R.drawable.rounded_brightness_empty_24
                                BrightnessPreset.BALANCED -> R.drawable.rounded_brightness_6_24
                                BrightnessPreset.MAX -> R.drawable.rounded_brightness_7_24
                            }
                        ),
                        contentDescription = preset.contentDescription,
                        modifier = if (isOverlayContext)
                            Modifier.size(16.dp)
                        else
                            Modifier.size(ToggleButtonDefaults.IconSize)
                    )
                    if (!isOverlayContext) {
                        Spacer(Modifier.size(ToggleButtonDefaults.IconSpacing))
                        Text(text = preset.label)
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isAdaptiveBrightnessOn,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Text(
                text = "Adaptive brightness is active",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, start = 4.dp)
            )
        }
    }
}
