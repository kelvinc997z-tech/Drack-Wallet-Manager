package com.example.report

import androidx.test.core.app.ApplicationProvider
import com.example.moneymanager.TxEntity
import com.example.moneymanager.TxType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Regresi: laporan lebih dari satu halaman dulu gagal (kanvas halaman yang sudah ditutup bernilai null). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], shadows = [ShadowPdfDocumentFake::class])
class PdfReportGeneratorTest {
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    private fun txs(n: Int): List<TxEntity> {
        val day = 86_400_000L
        val base = 1_765_000_000_000L
        return (0 until n).map {
            TxEntity(
                accountId = 1, categoryId = if (it % 3 == 0) "makan" else "transport",
                amount = 10_000L + it * 500L, type = if (it % 7 == 0) TxType.IN else TxType.OUT,
                note = "Transaksi contoh $it", date = base + (it / 4) * day + it * 60_000L
            )
        }
    }

    private fun pageCount(bytes: ByteArray): Int =
        Regex("/Type\\s*/Page(?![a-zA-Z])").findAll(String(bytes, Charsets.ISO_8859_1)).count()

    @org.junit.Before fun reset() { ShadowPdfDocumentFake.all.clear() }

    private fun generate(n: Int): java.io.File {
        val list = txs(n)
        val inc = list.filter { it.type == TxType.IN }.sumOf { it.amount }
        val exp = list.filter { it.type == TxType.OUT }.sumOf { it.amount }
        return PdfReportGenerator.generateAndDownloadMonthlyReport(app, "Desember 2026", list, inc, exp).file
    }

    @Test fun satuHalaman() {
        val f = generate(5)
        assertTrue(f.length() > 0); assertEquals(1, pageCount(f.readBytes()))
    }

    @Test fun banyakHalamanTidakCrash() {
        val f = generate(120)
        assertTrue(f.length() > 0)
        assertTrue("harus >1 halaman", pageCount(f.readBytes()) > 1)
        // Tangkapan lokal untuk dicek mata (tidak jadi asersi)
        val dir = java.io.File("build/shots").apply { mkdirs() }
        ShadowPdfDocumentFake.all.last().bitmaps.forEachIndexed { i, b ->
            java.io.FileOutputStream(java.io.File(dir, "pdf-halaman-${i + 1}.png")).use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test fun kosong() { assertTrue(generate(0).length() > 0) }
}
