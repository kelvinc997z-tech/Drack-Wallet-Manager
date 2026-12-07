package com.example.moneymanager

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes JVM murni: daftar aplikasi bawaan konsisten dengan AndroidManifest, dan pencocokan rekening aman. */
class NotifSourcesTest {
    @Test fun packagesAreUniqueAndWellFormed() {
        val pkgs = NotifSources.DEFAULT.map { it.pkg }
        assertEquals("paket ganda", pkgs.size, pkgs.toSet().size)
        pkgs.forEach { assertTrue(it, Regex("[A-Za-z0-9._]+").matches(it)) }
        NotifSources.DEFAULT.forEach { assertTrue(it.pkg, it.label.isNotBlank() && it.hints.isNotEmpty()) }
    }

    @Test fun everyDefaultPackageIsDeclaredInManifestQueries() {
        val manifest = File("src/main/AndroidManifest.xml")
        assertTrue("Manifest tidak ditemukan: ${manifest.absolutePath}", manifest.exists())
        val text = manifest.readText()
        val declared = Regex("<package android:name=\"([^\"]+)\"").findAll(text).map { it.groupValues[1] }.toSet()
        val missing = NotifSources.DEFAULT.map { it.pkg }.filter { it !in declared }
        assertTrue("Belum ada di <queries>: $missing", missing.isEmpty())
    }

    @Test fun manifestDeclaresListenerServiceWithRequiredPermission() {
        val text = File("src/main/AndroidManifest.xml").readText()
        assertTrue(text.contains("android:name=\"com.example.moneymanager.NotifCaptureService\""))
        assertTrue(text.contains("android:permission=\"android.permission.BIND_NOTIFICATION_LISTENER_SERVICE\""))
        assertTrue(text.contains("<action android:name=\"android.service.notification.NotificationListenerService\" />"))
        // Tidak meminta izin lain (SMS, baca semua aplikasi) untuk fitur ini
        assertTrue(!text.contains("QUERY_ALL_PACKAGES"))
        assertTrue(!text.contains("READ_SMS"))
    }

    @Test fun pickAccountMatchesByNameHints() {
        val accounts = listOf(1L to "Tunai", 2L to "BCA Utama", 3L to "GoPay Saya", 4L to "Blue Savings")
        assertEquals(2L, NotifSources.pickAccount(accounts, listOf("bca")))
        assertEquals(3L, NotifSources.pickAccount(accounts, listOf("gopay", "gojek")))
        // "blu" pendek harus sama persis dengan satu kata, jadi tidak cocok dengan "Blue Savings"
        assertNull(NotifSources.pickAccount(accounts, listOf("blu")))
        assertNull(NotifSources.pickAccount(accounts, listOf("ovo")))
        assertNull(NotifSources.pickAccount(emptyList(), listOf("bca")))
        assertNull(NotifSources.pickAccount(accounts, emptyList()))
    }

    @Test fun danaHintDoesNotMatchEmergencyFund() {
        val accounts = listOf(1L to "Dana Darurat", 2L to "DANA")
        assertEquals(2L, NotifSources.pickAccount(accounts, listOf("dana")))
        assertNull(NotifSources.pickAccount(listOf(1L to "Dana Darurat"), listOf("dana")))
    }

    @Test fun hintsForUnknownAppUseItsLabel() {
        assertEquals(listOf("bca"), NotifSources.hintsFor("com.bca", "ignored"))
        assertEquals(listOf("aplikasikeren"), NotifSources.hintsFor("com.x.y", "Aplikasi Keren"))
        assertEquals(emptyList<String>(), NotifSources.hintsFor("com.x.y", "ab"))
    }
}
