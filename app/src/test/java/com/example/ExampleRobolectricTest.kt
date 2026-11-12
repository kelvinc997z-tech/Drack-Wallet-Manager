package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import com.example.moneymanager.toJsonObject
import com.example.moneymanager.toPlainMap
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("DRACK Wallet Manager", appName)
  }

  @Test
  fun `seruma wallets are properly defined`() {
    val wallets = com.example.data.model.SerumaConstants.WALLETS
    assertEquals(4, wallets.size)
    assert(wallets.first().contains("Kantong Bersama"))
  }

  @Test
  fun `biometric auth manager preferences and status check`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    // Initially disabled
    val initialStatus = com.example.security.BiometricAuthManager.isBiometricLockEnabled(context)
    assertEquals(false, initialStatus)

    // Can enable and persist
    com.example.security.BiometricAuthManager.setBiometricLockEnabled(context, true)
    assertEquals(true, com.example.security.BiometricAuthManager.isBiometricLockEnabled(context))

    // Reset back
    com.example.security.BiometricAuthManager.setBiometricLockEnabled(context, false)
    assertEquals(false, com.example.security.BiometricAuthManager.isBiometricLockEnabled(context))

    // Status check runs safely
    val status = com.example.security.BiometricAuthManager.checkBiometricStatus(context)
    org.junit.Assert.assertNotNull(status)
  }

  @Test
  fun `json conversion keeps firestore-like types for sync`() {
    val map = mapOf("id" to 5L, "amount" to 25000L, "type" to "OUT", "isTransfer" to false, "pocketId" to null, "rate" to 1.5)
    val back = map.toJsonObject().toPlainMap()
    assertEquals(5L, back["id"])
    assertEquals(25000L, back["amount"])
    assertEquals("OUT", back["type"])
    assertEquals(false, back["isTransfer"])
    assertEquals(null, back["pocketId"])
    assertEquals(1.5, back["rate"])
  }
}
