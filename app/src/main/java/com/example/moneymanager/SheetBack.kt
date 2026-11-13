package com.example.moneymanager

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController

/**
 * Lembar bawah dengan kolom isian: back menurunkan keyboard dulu, baru menutup lembar.
 * Dengan predictive back (targetSdk 36) lembar Material3 menangkap back sebelum keyboard, jadi lembar
 * langsung tertutup. Pakai [ImeFirstSheetProperties] di ModalBottomSheet dan panggil [ImeFirstBack] di isinya.
 */
@OptIn(ExperimentalMaterial3Api::class)
val ImeFirstSheetProperties = ModalBottomSheetProperties(shouldDismissOnBackPress = false)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImeFirstBack(onDismiss: () -> Unit) {
    val imeVisible by rememberUpdatedState(WindowInsets.isImeVisible)
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val dismiss by rememberUpdatedState(onDismiss)
    BackHandler {
        if (imeVisible) { keyboard?.hide(); focus.clearFocus() } else dismiss()
    }
}
