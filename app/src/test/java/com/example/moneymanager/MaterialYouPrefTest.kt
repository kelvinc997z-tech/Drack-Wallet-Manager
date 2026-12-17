package com.example.moneymanager

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Pilihan warna Material You: ada di Android 12+, jatuh ke Netral di Android lama. */
@RunWith(RobolectricTestRunner::class)
class MaterialYouPrefTest {
    private val app get() = ApplicationProvider.getApplicationContext<Application>()

    @After fun reset() { AppPrefs.choosePalette("netral") }

    @Config(sdk = [36])
    @Test fun offeredAndActiveOnAndroid12Plus() {
        AppPrefs.init(app)
        FreshSchemes.loadDynamic(app)
        assertTrue(FreshSchemes.choices.any { it.first == FreshSchemes.YOU_ID })
        assertNotNull(FreshSchemes.you)
        AppPrefs.choosePalette(FreshSchemes.YOU_ID)
        assertEquals(FreshSchemes.YOU_ID, FreshSchemes.active.id)
    }

    @Config(sdk = [30])
    @Test fun hiddenAndFallsBackBelowAndroid12() {
        AppPrefs.init(app)
        FreshSchemes.loadDynamic(app)
        assertFalse(FreshSchemes.choices.any { it.first == FreshSchemes.YOU_ID })
        assertNull(FreshSchemes.you)
        AppPrefs.choosePalette(FreshSchemes.YOU_ID)
        assertEquals("netral", FreshSchemes.active.id)
    }
}
