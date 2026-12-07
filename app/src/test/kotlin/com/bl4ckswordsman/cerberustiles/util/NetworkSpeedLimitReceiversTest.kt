package com.bl4ckswordsman.cerberustiles.util

import android.content.Context
import android.content.Intent
import com.bl4ckswordsman.cerberustiles.SettingsUtils
import com.bl4ckswordsman.cerberustiles.models.NetworkSpeedLimit
import io.mockk.MockKAnnotations
import io.mockk.every
import io.mockk.impl.annotations.MockK
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import io.mockk.verify
import org.junit.After
import org.junit.Before
import org.junit.Test

class NetworkSpeedLimitReceiversTest {

    @MockK(relaxed = true)
    private lateinit var context: Context

    @Before
    fun setUp() {
        MockKAnnotations.init(this)
        mockkObject(SettingsUtils.NetworkSpeed)
        mockkObject(NetworkSpeedLimitNotificationManager)
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    private fun mockIntent(actionValue: String?): Intent = mockk {
        every { action } returns actionValue
    }

    @Test
    fun `ActionReceiver disables speed limit on ACTION_DISABLE_SPEED_LIMIT`() {
        val receiver = NetworkSpeedLimitActionReceiver()
        val intent = mockIntent(NetworkSpeedLimitNotificationManager.ACTION_DISABLE_SPEED_LIMIT)
        every { SettingsUtils.NetworkSpeed.setSpeedLimit(context, NetworkSpeedLimit.NO_LIMIT) } returns true

        receiver.onReceive(context, intent)

        verify { SettingsUtils.NetworkSpeed.setSpeedLimit(context, NetworkSpeedLimit.NO_LIMIT) }
    }

    @Test
    fun `ActionReceiver cycles speed limit on ACTION_CYCLE_SPEED_LIMIT`() {
        val receiver = NetworkSpeedLimitActionReceiver()
        val intent = mockIntent(NetworkSpeedLimitNotificationManager.ACTION_CYCLE_SPEED_LIMIT)
        every { SettingsUtils.NetworkSpeed.cycleNextSpeedLimit(context) } returns NetworkSpeedLimit.LIMIT_5M

        receiver.onReceive(context, intent)

        verify { SettingsUtils.NetworkSpeed.cycleNextSpeedLimit(context) }
    }

    @Test
    fun `ActionReceiver ignores unknown actions`() {
        val receiver = NetworkSpeedLimitActionReceiver()
        val intent = mockIntent("com.example.UNKNOWN")

        receiver.onReceive(context, intent)

        verify(exactly = 0) { SettingsUtils.NetworkSpeed.setSpeedLimit(any(), any(), any()) }
        verify(exactly = 0) { SettingsUtils.NetworkSpeed.cycleNextSpeedLimit(any(), any()) }
    }

    @Test
    fun `BootReceiver syncs notification on ACTION_BOOT_COMPLETED when supported`() {
        val receiver = NetworkSpeedLimitBootReceiver()
        val intent = mockIntent(Intent.ACTION_BOOT_COMPLETED)
        every { SettingsUtils.NetworkSpeed.isSupported() } returns true
        every { SettingsUtils.NetworkSpeed.getCurrentSpeedLimit(context) } returns NetworkSpeedLimit.LIMIT_1M
        every { NetworkSpeedLimitNotificationManager.syncNotification(any(), any()) } returns Unit

        receiver.onReceive(context, intent)

        verify {
            NetworkSpeedLimitNotificationManager.syncNotification(context, NetworkSpeedLimit.LIMIT_1M)
        }
    }

    @Test
    fun `BootReceiver syncs notification on ACTION_MY_PACKAGE_REPLACED when supported`() {
        val receiver = NetworkSpeedLimitBootReceiver()
        val intent = mockIntent(Intent.ACTION_MY_PACKAGE_REPLACED)
        every { SettingsUtils.NetworkSpeed.isSupported() } returns true
        every { SettingsUtils.NetworkSpeed.getCurrentSpeedLimit(context) } returns NetworkSpeedLimit.NO_LIMIT
        every { NetworkSpeedLimitNotificationManager.syncNotification(any(), any()) } returns Unit

        receiver.onReceive(context, intent)

        verify {
            NetworkSpeedLimitNotificationManager.syncNotification(context, NetworkSpeedLimit.NO_LIMIT)
        }
    }

    @Test
    fun `BootReceiver does nothing when feature is unsupported`() {
        val receiver = NetworkSpeedLimitBootReceiver()
        val intent = mockIntent(Intent.ACTION_BOOT_COMPLETED)
        every { SettingsUtils.NetworkSpeed.isSupported() } returns false

        receiver.onReceive(context, intent)

        verify(exactly = 0) { NetworkSpeedLimitNotificationManager.syncNotification(any(), any()) }
    }
}
