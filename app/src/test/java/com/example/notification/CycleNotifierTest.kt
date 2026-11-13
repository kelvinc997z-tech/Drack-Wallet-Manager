package com.example.notification

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CyclePhase
import com.example.data.model.CycleShare
import com.example.moneymanager.I18n
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CycleNotifierTest {
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private val utc = ZoneId.of("UTC")
    private val nm get() = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private fun share(next: String = "2026-11-18") = CycleShare(CyclePhase.FOLIKULAR, 9, LocalDate.parse(next), 0, "2026-11-10T01:00:00Z")
    private fun tick(now: String, provider: suspend () -> CycleShare?) =
        runBlocking { CycleNotifier.tick(ctx, LocalDateTime.parse(now), utc, provider) }

    @Before fun setUp() {
        I18n.set(ctx, I18n.Lang.ID)
        shadowOf(ctx as android.app.Application).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        CycleNotifier.setEnabled(ctx, false)
        nm.cancelAll()
    }

    @Test fun offByDefaultPostsNothingAndNeverFetches() {
        var fetched = false
        assertEquals(0, tick("2026-11-18T10:00") { fetched = true; share() })
        assertEquals(false, fetched)
        assertEquals(0, shadowOf(nm).allNotifications.size)
    }

    @Test fun postsPrivateNotificationWithPublicVersionAndDeduplicates() {
        CycleNotifier.setEnabled(ctx, true, "c1", "u2", "u1")
        assertEquals(1, tick("2026-11-18T10:00") { share() })
        val n = shadowOf(nm).allNotifications.single()
        assertEquals("Siklus pasangan", n.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("Hari ini perkiraan hari pertama haid pasangan.", n.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
        assertEquals(Notification.VISIBILITY_PRIVATE, n.visibility)
        val pub = n.publicVersion
        assertNotNull(pub)
        assertEquals("Pesan dari DRACK Wallet", pub!!.extras.getString(Notification.EXTRA_TITLE))
        assertNull(pub.extras.getCharSequence(Notification.EXTRA_TEXT))
        assertNotNull(n.contentIntent)
        // putaran kedua: tidak ada duplikat
        assertEquals(0, tick("2026-11-18T16:00") { share() })
        assertEquals(1, shadowOf(nm).allNotifications.size)
        // siklus berikutnya (kunci lain) tetap bisa
        assertEquals(1, tick("2026-12-14T10:00") { share("2026-12-16") })
    }

    @Test fun twoDaysBeforeText() {
        CycleNotifier.setEnabled(ctx, true, "c1", "u2", "u1")
        assertEquals(1, tick("2026-11-16T09:30") { share() })
        assertEquals("Pasangan diperkirakan mulai haid 2 hari lagi.", shadowOf(nm).allNotifications.single().extras.getCharSequence(Notification.EXTRA_TEXT).toString())
    }

    @Test fun nothingWithoutSummaryOnFailureOrBeforeNine() {
        CycleNotifier.setEnabled(ctx, true, "c1", "u2", "u1")
        assertEquals(0, tick("2026-11-18T10:00") { null })
        assertEquals(0, tick("2026-11-18T10:00") { throw IllegalStateException("offline") })
        assertEquals(0, tick("2026-11-18T08:00") { share() })
        assertEquals(0, shadowOf(nm).allNotifications.size)
    }

    @Test fun turningOffCancelsAlarmAndForgetsSentKeys() {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
        CycleNotifier.setEnabled(ctx, true, "c1", "u2", "u1")
        assertEquals(1, shadowOf(am).scheduledAlarms.size)
        assertEquals(1, tick("2026-11-18T10:00") { share() })
        CycleNotifier.setEnabled(ctx, false)
        assertEquals(0, shadowOf(am).scheduledAlarms.size)
        assertEquals(false, CycleNotifier.isEnabled(ctx))
        assertEquals(0, tick("2026-11-18T11:00") { share() }) // mati: tidak ada
        nm.cancelAll()
        CycleNotifier.setEnabled(ctx, true, "c1", "u2", "u1") // dinyalakan lagi: kunci lama sudah dilupakan
        assertEquals(1, tick("2026-11-18T12:00") { share() })
    }
}
