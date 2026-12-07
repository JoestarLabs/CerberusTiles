package com.bl4ckswordsman.cerberustiles.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.bl4ckswordsman.cerberustiles.R
import com.bl4ckswordsman.cerberustiles.models.NetworkSpeedLimit
import io.mockk.MockKAnnotations
import io.mockk.every
import io.mockk.impl.annotations.MockK
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class NetworkSpeedLimitNotificationManagerTest {

    @MockK(relaxed = true)
    private lateinit var context: Context

    @MockK(relaxed = true)
    private lateinit var notificationManager: NotificationManager

    @MockK(relaxed = true)
    private lateinit var notificationManagerCompat: NotificationManagerCompat

    @Before
    fun setUp() {
        MockKAnnotations.init(this)
        every { context.getSystemService(Context.NOTIFICATION_SERVICE) } returns notificationManager
        every { context.getString(R.string.network_speed_limit_channel_name) } returns "Download Speed Limit"
        every { context.getString(R.string.network_speed_limit_channel_description) } returns "Status indicator"
        every { context.getString(R.string.network_speed_limit_notification_title) } returns "Download limit active"
        every {
            context.getString(R.string.network_speed_limit_notification_text, any())
        } answers { "Limited to ${secondArg<Array<Any>>().firstOrNull()}" }
        every { context.getString(R.string.network_speed_limit_action_turn_off) } returns "Turn off"
        every { context.getString(R.string.network_speed_limit_action_cycle) } returns "Cycle"

        mockkStatic(NotificationManagerCompat::class)
        every { NotificationManagerCompat.from(context) } returns notificationManagerCompat

        mockkStatic(PendingIntent::class)
        val mockPendingIntent = mockk<PendingIntent>(relaxed = true)
        every { PendingIntent.getActivity(any(), any(), any(), any()) } returns mockPendingIntent
        every { PendingIntent.getBroadcast(any(), any(), any(), any()) } returns mockPendingIntent
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun `canPostNotifications returns true when system notifications are enabled`() {
        every { notificationManagerCompat.areNotificationsEnabled() } returns true

        assertTrue(NetworkSpeedLimitNotificationManager.canPostNotifications(context))
    }

    @Test
    fun `canPostNotifications returns false when system notifications are disabled`() {
        every { notificationManagerCompat.areNotificationsEnabled() } returns false

        assertFalse(NetworkSpeedLimitNotificationManager.canPostNotifications(context))
    }

    @Test
    fun `isChannelImportanceNone returns false when channel has not been created yet`() {
        every {
            notificationManager.getNotificationChannel(NetworkSpeedLimitNotificationManager.CHANNEL_ID)
        } returns null

        assertFalse(NetworkSpeedLimitNotificationManager.isChannelImportanceNone(notificationManager))
    }

    @Test
    fun `isChannelImportanceNone returns false when channel importance is low`() {
        val channel = mockk<NotificationChannel> {
            every { importance } returns NotificationManager.IMPORTANCE_LOW
        }
        every {
            notificationManager.getNotificationChannel(NetworkSpeedLimitNotificationManager.CHANNEL_ID)
        } returns channel

        assertFalse(NetworkSpeedLimitNotificationManager.isChannelImportanceNone(notificationManager))
    }

    @Test
    fun `isChannelImportanceNone returns true when channel is blocked`() {
        val channel = mockk<NotificationChannel> {
            every { importance } returns NotificationManager.IMPORTANCE_NONE
        }
        every {
            notificationManager.getNotificationChannel(NetworkSpeedLimitNotificationManager.CHANNEL_ID)
        } returns channel

        assertTrue(NetworkSpeedLimitNotificationManager.isChannelImportanceNone(notificationManager))
    }

    @Test
    fun `syncNotification cancels notification when limit is unlimited`() {
        NetworkSpeedLimitNotificationManager.syncNotification(context, NetworkSpeedLimit.NO_LIMIT)

        verify {
            notificationManager.cancel(NetworkSpeedLimitNotificationManager.NOTIFICATION_ID)
        }
        verify(exactly = 0) { notificationManager.notify(any(), any()) }
    }

    @Test
    fun `syncNotification does not post when notifications are disabled`() {
        every { notificationManagerCompat.areNotificationsEnabled() } returns false

        NetworkSpeedLimitNotificationManager.syncNotification(context, NetworkSpeedLimit.LIMIT_1M)

        verify(exactly = 0) { notificationManager.notify(any(), any()) }
        verify(exactly = 0) { notificationManager.cancel(any()) }
    }

    @Test
    fun `syncNotification posts ongoing notification when throttled and permitted`() {
        every { notificationManagerCompat.areNotificationsEnabled() } returns true

        val mockNotification = mockk<Notification>(relaxed = true)
        mockkConstructor(NotificationCompat.Builder::class)
        every { anyConstructed<NotificationCompat.Builder>().setSmallIcon(any<Int>()) } answers {
            self as NotificationCompat.Builder
        }
        every { anyConstructed<NotificationCompat.Builder>().setContentTitle(any()) } answers {
            self as NotificationCompat.Builder
        }
        every { anyConstructed<NotificationCompat.Builder>().setContentText(any()) } answers {
            self as NotificationCompat.Builder
        }
        every { anyConstructed<NotificationCompat.Builder>().setContentIntent(any()) } answers {
            self as NotificationCompat.Builder
        }
        every { anyConstructed<NotificationCompat.Builder>().setOngoing(true) } answers {
            self as NotificationCompat.Builder
        }
        every { anyConstructed<NotificationCompat.Builder>().setAutoCancel(false) } answers {
            self as NotificationCompat.Builder
        }
        every { anyConstructed<NotificationCompat.Builder>().setOnlyAlertOnce(true) } answers {
            self as NotificationCompat.Builder
        }
        every { anyConstructed<NotificationCompat.Builder>().setSilent(true) } answers {
            self as NotificationCompat.Builder
        }
        every { anyConstructed<NotificationCompat.Builder>().setCategory(any()) } answers {
            self as NotificationCompat.Builder
        }
        every { anyConstructed<NotificationCompat.Builder>().setVisibility(any()) } answers {
            self as NotificationCompat.Builder
        }
        every { anyConstructed<NotificationCompat.Builder>().setPriority(any()) } answers {
            self as NotificationCompat.Builder
        }
        every { anyConstructed<NotificationCompat.Builder>().addAction(any<Int>(), any(), any()) } answers {
            self as NotificationCompat.Builder
        }
        every { anyConstructed<NotificationCompat.Builder>().build() } returns mockNotification

        NetworkSpeedLimitNotificationManager.syncNotification(context, NetworkSpeedLimit.LIMIT_1M)

        verify {
            anyConstructed<NotificationCompat.Builder>().setOngoing(true)
        }
        verify {
            anyConstructed<NotificationCompat.Builder>().addAction(0, "Turn off", any())
        }
        verify {
            anyConstructed<NotificationCompat.Builder>().addAction(0, "Cycle", any())
        }
        verify {
            notificationManager.notify(
                NetworkSpeedLimitNotificationManager.NOTIFICATION_ID,
                mockNotification
            )
        }
    }

    @Test
    fun `cancelNotification cancels active notification`() {
        NetworkSpeedLimitNotificationManager.cancelNotification(context)

        verify {
            notificationManager.cancel(NetworkSpeedLimitNotificationManager.NOTIFICATION_ID)
        }
    }
}
