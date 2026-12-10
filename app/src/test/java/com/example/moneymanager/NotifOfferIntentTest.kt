package com.example.moneymanager

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NotifOfferIntentTest {
    private val ctx = ApplicationProvider.getApplicationContext<Context>()
    private fun offer() = Intent(NotifOffer.ACTION_ACCEPT).putExtra("amount", 25_000L)

    @Test fun `intent hanya dikonsumsi sekali`() {
        val i = offer()
        NotifOffer.handleIntent(ctx, i)
        assertNotNull(NotifOffer.pending)
        assertNull(i.action)
        NotifOffer.pending = null
        NotifOffer.handleIntent(ctx, i) // Intent yang sama dikirim ulang
        assertNull(NotifOffer.pending)
    }

    @Test fun `dibuka dari riwayat tidak memicu ulang`() {
        NotifOffer.pending = null
        val i = offer().addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
        NotifOffer.handleIntent(ctx, i)
        assertNull(NotifOffer.pending)
        assertEquals(null, i.action)
    }
}
