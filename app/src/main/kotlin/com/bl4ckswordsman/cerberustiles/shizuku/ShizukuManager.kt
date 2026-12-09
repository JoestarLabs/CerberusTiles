package com.bl4ckswordsman.cerberustiles.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import android.util.Log
import com.bl4ckswordsman.cerberustiles.BuildConfig
import com.bl4ckswordsman.cerberustiles.SettingsUtils
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku

/**
 * Current availability and authorization state of Shizuku / Sui on the device.
 */
enum class ShizukuStatus {
    /** Neither a live Shizuku/Sui binder nor the Shizuku manager app is present. */
    NOT_INSTALLED,

    /** The Shizuku app is installed, but its privileged service is not currently running. */
    NOT_RUNNING,

    /** Shizuku is running an older API (< v11) that does not support UserService. */
    UNSUPPORTED_VERSION,

    /** Shizuku is running, but the user has not yet authorized Cerberus Tiles. */
    PERMISSION_REQUIRED,

    /** The user denied Shizuku permission permanently ("Deny and don't ask again"). */
    PERMISSION_DENIED_PERMANENTLY,

    /** Shizuku binder is active and Cerberus Tiles is authorized. */
    READY
}

/**
 * Result of attempting to grant `WRITE_SECURE_SETTINGS` via Shizuku.
 */
sealed class GrantResult {
    data object Success : GrantResult()
    data class Failure(val reason: String) : GrantResult()
}

/**
 * Abstraction over Shizuku static APIs to enable unit testing without a live Shizuku daemon.
 */
interface ShizukuBackend {
    fun pingBinder(): Boolean
    fun isPreV11(): Boolean
    fun checkSelfPermission(): Int
    fun shouldShowRequestPermissionRationale(): Boolean
    fun requestPermission(requestCode: Int)
    fun bindUserService(args: Shizuku.UserServiceArgs, conn: ServiceConnection)
    fun unbindUserService(args: Shizuku.UserServiceArgs, conn: ServiceConnection, remove: Boolean)
    fun addBinderReceivedListenerSticky(listener: Shizuku.OnBinderReceivedListener)
    fun removeBinderReceivedListener(listener: Shizuku.OnBinderReceivedListener): Boolean
    fun addBinderDeadListener(listener: Shizuku.OnBinderDeadListener)
    fun removeBinderDeadListener(listener: Shizuku.OnBinderDeadListener): Boolean
    fun addRequestPermissionResultListener(listener: Shizuku.OnRequestPermissionResultListener)
    fun removeRequestPermissionResultListener(
        listener: Shizuku.OnRequestPermissionResultListener
    ): Boolean
}

/**
 * Production [ShizukuBackend] delegating directly to [rikka.shizuku.Shizuku].
 */
object DefaultShizukuBackend : ShizukuBackend {
    override fun pingBinder(): Boolean = Shizuku.pingBinder()
    override fun isPreV11(): Boolean = Shizuku.isPreV11()
    override fun checkSelfPermission(): Int = Shizuku.checkSelfPermission()
    override fun shouldShowRequestPermissionRationale(): Boolean =
        Shizuku.shouldShowRequestPermissionRationale()

    override fun requestPermission(requestCode: Int) = Shizuku.requestPermission(requestCode)
    override fun bindUserService(args: Shizuku.UserServiceArgs, conn: ServiceConnection) =
        Shizuku.bindUserService(args, conn)

    override fun unbindUserService(
        args: Shizuku.UserServiceArgs,
        conn: ServiceConnection,
        remove: Boolean
    ) = Shizuku.unbindUserService(args, conn, remove)

    override fun addBinderReceivedListenerSticky(listener: Shizuku.OnBinderReceivedListener) =
        Shizuku.addBinderReceivedListenerSticky(listener)

    override fun removeBinderReceivedListener(listener: Shizuku.OnBinderReceivedListener) =
        Shizuku.removeBinderReceivedListener(listener)

    override fun addBinderDeadListener(listener: Shizuku.OnBinderDeadListener) =
        Shizuku.addBinderDeadListener(listener)

    override fun removeBinderDeadListener(listener: Shizuku.OnBinderDeadListener) =
        Shizuku.removeBinderDeadListener(listener)

    override fun addRequestPermissionResultListener(
        listener: Shizuku.OnRequestPermissionResultListener
    ) = Shizuku.addRequestPermissionResultListener(listener)

    override fun removeRequestPermissionResultListener(
        listener: Shizuku.OnRequestPermissionResultListener
    ) = Shizuku.removeRequestPermissionResultListener(listener)
}

/**
 * Coordinates Shizuku availability checks, permission requests, and one-time
 * `WRITE_SECURE_SETTINGS` self-granting via [SecureSettingsGrantUserService].
 */
object ShizukuManager {
    private const val TAG = "ShizukuManager"
    const val SHIZUKU_PACKAGE_NAME = "moe.shizuku.privileged.api"
    const val REQUEST_CODE_SHIZUKU_PERMISSION = 4001
    private const val USER_SERVICE_TAG = "cerberus_secure_settings_grant"
    private const val BIND_TIMEOUT_MS = 10_000L
    private const val USER_UID_RANGE = 100_000

    internal var backend: ShizukuBackend = DefaultShizukuBackend
    internal var secureSettingsChecker: (Context) -> Boolean = {
        SettingsUtils.NetworkSpeed.canWriteSecureSettings(it)
    }
    internal var currentUserIdProvider: () -> Int = {
        android.os.Process.myUid() / USER_UID_RANGE
    }

    /**
     * Checks whether the Shizuku manager application is installed on the device.
     */
    fun isShizukuAppInstalled(context: Context): Boolean {
        return try {
            context.packageManager.getPackageInfo(SHIZUKU_PACKAGE_NAME, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Evaluates the current [ShizukuStatus].
     *
     * Checks `pingBinder()` first so Sui (root-module implementation without the Shizuku app)
     * is supported seamlessly.
     */
    fun getStatus(context: Context): ShizukuStatus {
        val binderAlive = try {
            backend.pingBinder()
        } catch (e: Exception) {
            Log.w(TAG, "pingBinder failed", e)
            false
        }

        if (!binderAlive) {
            return if (isShizukuAppInstalled(context)) {
                ShizukuStatus.NOT_RUNNING
            } else {
                ShizukuStatus.NOT_INSTALLED
            }
        }

        val preV11 = try {
            backend.isPreV11()
        } catch (e: Exception) {
            Log.w(TAG, "isPreV11 check failed", e)
            return ShizukuStatus.NOT_RUNNING
        }

        if (preV11) {
            return ShizukuStatus.UNSUPPORTED_VERSION
        }

        return try {
            if (backend.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                ShizukuStatus.READY
            } else if (backend.shouldShowRequestPermissionRationale()) {
                ShizukuStatus.PERMISSION_DENIED_PERMANENTLY
            } else {
                ShizukuStatus.PERMISSION_REQUIRED
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to query Shizuku permission state", e)
            ShizukuStatus.NOT_RUNNING
        }
    }

    /**
     * Requests Shizuku authorization from the user if the binder is alive.
     */
    fun requestPermission(requestCode: Int = REQUEST_CODE_SHIZUKU_PERMISSION) {
        try {
            if (backend.pingBinder() && !backend.isPreV11()) {
                backend.requestPermission(requestCode)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to request Shizuku permission", e)
        }
    }

    /**
     * Opens the Shizuku manager app if installed.
     *
     * @return true if the launch intent was started, false otherwise.
     */
    fun openShizukuApp(context: Context): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE_NAME)
            ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(launchIntent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Failed to launch Shizuku app", e)
            false
        }
    }

    fun addBinderReceivedListenerSticky(listener: Shizuku.OnBinderReceivedListener) {
        backend.addBinderReceivedListenerSticky(listener)
    }

    fun removeBinderReceivedListener(listener: Shizuku.OnBinderReceivedListener) {
        backend.removeBinderReceivedListener(listener)
    }

    fun addBinderDeadListener(listener: Shizuku.OnBinderDeadListener) {
        backend.addBinderDeadListener(listener)
    }

    fun removeBinderDeadListener(listener: Shizuku.OnBinderDeadListener) {
        backend.removeBinderDeadListener(listener)
    }

    fun addRequestPermissionResultListener(listener: Shizuku.OnRequestPermissionResultListener) {
        backend.addRequestPermissionResultListener(listener)
    }

    fun removeRequestPermissionResultListener(listener: Shizuku.OnRequestPermissionResultListener) {
        backend.removeRequestPermissionResultListener(listener)
    }

    /**
     * Binds [SecureSettingsGrantUserService] via Shizuku on [Dispatchers.IO] and runs a one-time
     * `pm grant <packageName> android.permission.WRITE_SECURE_SETTINGS`.
     *
     * Always unbinds the temporary UserService when finished.
     */
    suspend fun grantWriteSecureSettings(context: Context): GrantResult =
        withContext(Dispatchers.IO) {
            if (secureSettingsChecker(context)) {
                return@withContext GrantResult.Success
            }

            when (getStatus(context)) {
                ShizukuStatus.NOT_INSTALLED ->
                    return@withContext GrantResult.Failure("Shizuku is not installed.")
                ShizukuStatus.NOT_RUNNING ->
                    return@withContext GrantResult.Failure("Shizuku service is not running.")
                ShizukuStatus.UNSUPPORTED_VERSION ->
                    return@withContext GrantResult.Failure("Shizuku v11 or newer is required.")
                ShizukuStatus.PERMISSION_REQUIRED ->
                    return@withContext GrantResult.Failure("Shizuku permission is required.")
                ShizukuStatus.PERMISSION_DENIED_PERMANENTLY ->
                    return@withContext GrantResult.Failure("Shizuku permission was denied. Enable it in the Shizuku app.")
                ShizukuStatus.READY -> Unit
            }

            val serviceDeferred = CompletableDeferred<ISecureSettingsGrantService?>()
            val connection = object : ServiceConnection {
                override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                    if (binder != null && binder.pingBinder()) {
                        serviceDeferred.complete(ISecureSettingsGrantService.Stub.asInterface(binder))
                    } else {
                        serviceDeferred.complete(null)
                    }
                }

                override fun onServiceDisconnected(name: ComponentName?) {
                    if (!serviceDeferred.isCompleted) {
                        serviceDeferred.complete(null)
                    }
                }
            }

            val userServiceArgs = Shizuku.UserServiceArgs(
                ComponentName(context.packageName, SecureSettingsGrantUserService::class.java.name)
            )
                .tag(USER_SERVICE_TAG)
                .daemon(false)
                .debuggable(BuildConfig.DEBUG)
                .processNameSuffix("shizuku_grant")
                .version(BuildConfig.VERSION_CODE)

            try {
                backend.bindUserService(userServiceArgs, connection)
                val service = withTimeoutOrNull(BIND_TIMEOUT_MS) { serviceDeferred.await() }
                    ?: return@withContext GrantResult.Failure(
                        "Timed out connecting to Shizuku helper service."
                    )

                val userId = currentUserIdProvider()
                val exitCode = service.grantWriteSecureSettings(context.packageName, userId)
                if (exitCode == 0 && secureSettingsChecker(context)) {
                    GrantResult.Success
                } else {
                    GrantResult.Failure(
                        "Failed to grant permission (exit code $exitCode). Try the ADB command instead."
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error granting WRITE_SECURE_SETTINGS via Shizuku", e)
                GrantResult.Failure("Shizuku error: ${e.message ?: "Unknown error"}")
            } finally {
                try {
                    backend.unbindUserService(userServiceArgs, connection, true)
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to unbind Shizuku UserService", e)
                }
            }
        }
}
