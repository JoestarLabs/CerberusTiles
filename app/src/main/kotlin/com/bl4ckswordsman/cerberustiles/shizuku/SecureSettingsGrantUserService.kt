package com.bl4ckswordsman.cerberustiles.shizuku

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.annotation.Keep
import java.io.IOException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlin.system.exitProcess

/**
 * Shizuku UserService running in a separate privileged process (UID 2000 shell or UID 0 root)
 * solely to grant `android.permission.WRITE_SECURE_SETTINGS` to Cerberus Tiles via `pm grant`.
 *
 * This service intentionally does NOT expose arbitrary shell command execution.
 */
@Keep
class SecureSettingsGrantUserService : ISecureSettingsGrantService.Stub {

    @Suppress("unused")
    constructor()

    @Suppress("unused")
    constructor(@Suppress("UNUSED_PARAMETER") context: Context)

    override fun grantWriteSecureSettings(packageName: String, userId: Int): Int {
        if (!isValidPackageName(packageName)) {
            Log.w(TAG, "Rejected invalid package name: $packageName")
            return EXIT_INVALID_PACKAGE
        }
        if (userId < 0) {
            Log.w(TAG, "Rejected invalid userId: $userId")
            return EXIT_INVALID_USER
        }

        return try {
            runPmGrant(packageName, userId)
        } catch (e: IOException) {
            Log.e(TAG, "I/O failure running pm grant", e)
            EXIT_EXCEPTION
        } catch (e: SecurityException) {
            Log.e(TAG, "Security failure running pm grant", e)
            EXIT_EXCEPTION
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            Log.e(TAG, "Interrupted while running pm grant", e)
            EXIT_EXCEPTION
        }
    }

    private fun runPmGrant(packageName: String, userId: Int): Int {
        val process = ProcessBuilder(
            "pm",
            "grant",
            "--user",
            userId.toString(),
            packageName,
            "android.permission.WRITE_SECURE_SETTINGS"
        ).redirectErrorStream(true).start()

        if (!awaitProcess(process)) {
            destroyProcess(process)
            Log.e(TAG, "Timed out waiting for pm grant")
            return EXIT_TIMEOUT
        }

        val exitCode = process.exitValue()
        if (exitCode != 0) {
            val output = process.inputStream.bufferedReader().use { it.readText() }
            Log.w(TAG, "pm grant exited with $exitCode: $output")
        }
        return exitCode
    }

    private fun destroyProcess(process: Process) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            process.destroyForcibly()
        } else {
            process.destroy()
        }
    }

    private fun awaitProcess(process: Process): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return process.waitFor(PROCESS_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        }
        val executor = Executors.newSingleThreadExecutor()
        return try {
            executor.submit<Int> { process.waitFor() }
                .get(PROCESS_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            true
        } catch (_: TimeoutException) {
            false
        } finally {
            executor.shutdownNow()
        }
    }

    override fun destroy() {
        exitProcess(0)
    }

    companion object {
        private const val TAG = "SecureSettingsGrantSvc"
        private const val PROCESS_TIMEOUT_SECONDS = 5L
        internal const val EXIT_INVALID_PACKAGE = -2
        internal const val EXIT_TIMEOUT = -3
        internal const val EXIT_EXCEPTION = -4
        internal const val EXIT_INVALID_USER = -5

        private val PACKAGE_NAME_REGEX =
            Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$")

        internal fun isValidPackageName(packageName: String): Boolean {
            return PACKAGE_NAME_REGEX.matches(packageName)
        }
    }
}
