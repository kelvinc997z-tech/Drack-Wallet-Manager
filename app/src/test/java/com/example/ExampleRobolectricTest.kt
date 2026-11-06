package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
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
  fun `auth state models handle states correctly`() {
    val unauth = com.example.ui.viewmodel.AuthState.Unauthenticated
    val loading = com.example.ui.viewmodel.AuthState.Loading
    assert(unauth is com.example.ui.viewmodel.AuthState)
    assert(loading is com.example.ui.viewmodel.AuthState)
  }
}
