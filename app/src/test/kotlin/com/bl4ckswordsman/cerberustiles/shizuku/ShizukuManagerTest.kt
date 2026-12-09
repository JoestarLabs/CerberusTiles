package com.bl4ckswordsman.cerberustiles.shizuku

import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Binder
import android.os.IBinder
import io.mockk.MockKAnnotations
import io.mockk.every
import io.mockk.impl.annotations.MockK
import io.mockk.mockk
import io.mockk.slot
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import rikka.shizuku.Shizuku

class ShizukuManagerTest {

    @MockK(relaxed = true)
    private lateinit var context: Context

    @MockK(relaxed = true)
    private lateinit var packageManager: PackageManager

    @MockK(relaxed = true)
    private lateinit var backend: ShizukuBackend

    @Before
    fun setUp() {
        MockKAnnotations.init(this)
        every { context.packageName } returns "com.bl4ckswordsman.cerberustiles"
        every { context.packageManager } returns packageManager

        ShizukuManager.backend = backend
        ShizukuManager.secureSettingsChecker = { false }
        ShizukuManager.currentUserIdProvider = { 0 }
    }

    @After
    fun tearDown() {
        ShizukuManager.backend = DefaultShizukuBackend
        ShizukuManager.currentUserIdProvider = { android.os.Process.myUid() / 100_000 }
        unmockkAll()
    }

    @Test
    fun `getStatus returns NOT_INSTALLED when binder dead and Shizuku package missing`() {
        every { backend.pingBinder() } returns false
        every {
            packageManager.getPackageInfo(ShizukuManager.SHIZUKU_PACKAGE_NAME, 0)
        } throws PackageManager.NameNotFoundException()

        assertEquals(ShizukuStatus.NOT_INSTALLED, ShizukuManager.getStatus(context))
    }

    @Test
    fun `getStatus returns NOT_RUNNING when binder dead and Shizuku package installed`() {
        every { backend.pingBinder() } returns false
        every {
            packageManager.getPackageInfo(ShizukuManager.SHIZUKU_PACKAGE_NAME, 0)
        } returns PackageInfo()

        assertEquals(ShizukuStatus.NOT_RUNNING, ShizukuManager.getStatus(context))
    }

    @Test
    fun `getStatus returns UNSUPPORTED_VERSION when Shizuku is pre-v11`() {
        every { backend.pingBinder() } returns true
        every { backend.isPreV11() } returns true

        assertEquals(ShizukuStatus.UNSUPPORTED_VERSION, ShizukuManager.getStatus(context))
    }

    @Test
    fun `getStatus returns PERMISSION_REQUIRED when permission denied and rationale false`() {
        every { backend.pingBinder() } returns true
        every { backend.isPreV11() } returns false
        every { backend.checkSelfPermission() } returns PackageManager.PERMISSION_DENIED
        every { backend.shouldShowRequestPermissionRationale() } returns false

        assertEquals(ShizukuStatus.PERMISSION_REQUIRED, ShizukuManager.getStatus(context))
    }

    @Test
    fun `getStatus returns PERMISSION_DENIED_PERMANENTLY when permission denied and rationale true`() {
        every { backend.pingBinder() } returns true
        every { backend.isPreV11() } returns false
        every { backend.checkSelfPermission() } returns PackageManager.PERMISSION_DENIED
        every { backend.shouldShowRequestPermissionRationale() } returns true

        assertEquals(ShizukuStatus.PERMISSION_DENIED_PERMANENTLY, ShizukuManager.getStatus(context))
    }

    @Test
    fun `getStatus returns READY when binder alive and permission granted`() {
        every { backend.pingBinder() } returns true
        every { backend.isPreV11() } returns false
        every { backend.checkSelfPermission() } returns PackageManager.PERMISSION_GRANTED

        assertEquals(ShizukuStatus.READY, ShizukuManager.getStatus(context))
    }

    @Test
    fun `getStatus handles IllegalStateException from checkSelfPermission gracefully`() {
        every { backend.pingBinder() } returns true
        every { backend.isPreV11() } returns false
        every { backend.checkSelfPermission() } throws IllegalStateException("Not an attached client")

        assertEquals(ShizukuStatus.NOT_RUNNING, ShizukuManager.getStatus(context))
    }

    @Test
    fun `grantWriteSecureSettings returns Success immediately if already granted`() = runTest {
        ShizukuManager.secureSettingsChecker = { true }

        val result = ShizukuManager.grantWriteSecureSettings(context)

        assertEquals(GrantResult.Success, result)
        verify(exactly = 0) { backend.bindUserService(any(), any()) }
    }

    @Test
    fun `grantWriteSecureSettings binds service, forwards userId, grants permission, and unbinds on success`() =
        runTest {
            every { backend.pingBinder() } returns true
            every { backend.isPreV11() } returns false
            every { backend.checkSelfPermission() } returns PackageManager.PERMISSION_GRANTED

            var granted = false
            var capturedUserId = -1
            ShizukuManager.secureSettingsChecker = { granted }
            ShizukuManager.currentUserIdProvider = { 10 }

            val fakeService = object : ISecureSettingsGrantService.Stub() {
                override fun destroy() {}
                override fun grantWriteSecureSettings(packageName: String, userId: Int): Int {
                    assertEquals("com.bl4ckswordsman.cerberustiles", packageName)
                    capturedUserId = userId
                    granted = true
                    return 0
                }
            }
            val fakeBinder = mockk<IBinder>(relaxed = true) {
                every { pingBinder() } returns true
                every { queryLocalInterface(any()) } returns fakeService
            }

            val connSlot = slot<ServiceConnection>()
            every { backend.bindUserService(any(), capture(connSlot)) } answers {
                connSlot.captured.onServiceConnected(null, fakeBinder)
            }

            val result = ShizukuManager.grantWriteSecureSettings(context)

            assertEquals(GrantResult.Success, result)
            assertEquals(10, capturedUserId)
            verify(exactly = 1) { backend.unbindUserService(any(), any(), true) }
        }

    @Test
    fun `grantWriteSecureSettings returns Failure and still unbinds when pm grant fails`() =
        runTest {
            every { backend.pingBinder() } returns true
            every { backend.isPreV11() } returns false
            every { backend.checkSelfPermission() } returns PackageManager.PERMISSION_GRANTED

            val fakeService = object : ISecureSettingsGrantService.Stub() {
                override fun destroy() {}
                override fun grantWriteSecureSettings(packageName: String, userId: Int): Int = 1
            }
            val fakeBinder = mockk<Binder>(relaxed = true) {
                every { pingBinder() } returns true
                every { queryLocalInterface(any()) } returns fakeService
            }

            val connSlot = slot<ServiceConnection>()
            every { backend.bindUserService(any(), capture(connSlot)) } answers {
                connSlot.captured.onServiceConnected(null, fakeBinder)
            }

            val result = ShizukuManager.grantWriteSecureSettings(context)

            assertTrue(result is GrantResult.Failure)
            verify(exactly = 1) { backend.unbindUserService(any(), any(), true) }
        }

    @Test
    fun `SecureSettingsGrantUserService rejects negative userId`() {
        val service = SecureSettingsGrantUserService()
        val exitCode = service.grantWriteSecureSettings("com.bl4ckswordsman.cerberustiles", -1)
        assertEquals(SecureSettingsGrantUserService.EXIT_INVALID_USER, exitCode)
    }

    @Test
    fun `isValidPackageName accepts valid Android package names and rejects shell metacharacters`() {
        assertTrue(SecureSettingsGrantUserService.isValidPackageName("com.bl4ckswordsman.cerberustiles"))
        assertTrue(SecureSettingsGrantUserService.isValidPackageName("com.bl4ckswordsman.cerberustiles.debug"))
        assertFalse(SecureSettingsGrantUserService.isValidPackageName("com.example; rm -rf /"))
        assertFalse(SecureSettingsGrantUserService.isValidPackageName("singleword"))
        assertFalse(SecureSettingsGrantUserService.isValidPackageName(""))
    }
}
