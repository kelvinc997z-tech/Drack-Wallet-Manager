package com.example.moneymanager

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext

/** Ask only on an explicit camera action. A system camera intent also requires this
 * permission once CAMERA is declared in the manifest. Never start a capture on resume. */
@Composable
internal fun rememberCameraAccess(onAllowed: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val allowed by rememberUpdatedState(onAllowed)
    var denied by rememberSaveable { mutableStateOf(false) }
    var asking by rememberSaveable { mutableStateOf(false) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        asking = false
        if (granted) allowed() else denied = true
    }
    if (denied) {
        AlertDialog(
            onDismissRequest = { denied = false },
            title = { Text(tr("Izinkan akses kamera")) },
            text = { Text(tr("Buka Pengaturan, pilih Izin, lalu aktifkan Kamera. Setelah itu, coba lagi.")) },
            confirmButton = {
                TextButton(onClick = {
                    denied = false
                    try {
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)))
                    } catch (_: android.content.ActivityNotFoundException) {
                        Toast.makeText(context, tr("Buka izin kamera di pengaturan aplikasi."), Toast.LENGTH_LONG).show()
                    }
                }) { Text(tr("Pengaturan")) }
            },
            dismissButton = { TextButton(onClick = { denied = false }) { Text(tr("Batal")) } }
        )
    }
    return {
        if (!asking && !denied) {
            when {
                !context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) ->
                    Toast.makeText(context, tr("Kamera tidak tersedia di perangkat ini."), Toast.LENGTH_LONG).show()
                context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED -> allowed()
                else -> {
                    asking = true
                    ask.launch(Manifest.permission.CAMERA)
                }
            }
        }
    }
}
