package com.example.moneymanager

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class I18nTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @After fun reset() = I18n.set(ctx, I18n.Lang.ID)

    @Test fun indonesianIsIdentity() {
        I18n.set(ctx, I18n.Lang.ID)
        assertEquals("Simpan Transaksi", tr("Simpan Transaksi"))
    }

    @Test fun englishFromAssetsWithPlaceholders() {
        I18n.set(ctx, I18n.Lang.EN)
        assertEquals("Save transaction", tr("Simpan Transaksi"))
        assertEquals("Monthly limit: Rp 10", tr("Batas bulanan: {0}", "Rp 10"))
        assertEquals("Belum ada kunci ini", tr("Belum ada kunci ini")) // kunci tak dikenal tetap Indonesia
    }

    @Test fun malayAndChinese() {
        I18n.set(ctx, I18n.Lang.MS)
        assertEquals("Had Perbelanjaan", tr("Batas Pengeluaran"))
        I18n.set(ctx, I18n.Lang.ZH)
        assertEquals("应用语言", tr("Bahasa aplikasi"))
    }
}
