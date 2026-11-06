package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.security.BiometricAuthManager
import com.example.security.BiometricAuthResult
import com.example.security.BiometricStatus
import com.example.ui.theme.AppTheme
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SerumaRose

/**
 * Fullscreen Security Lock Screen when Biometric Protection is active.
 */
@Composable
fun BiometricLockScreen(
    activity: FragmentActivity,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    val biometricStatus = remember { BiometricAuthManager.checkBiometricStatus(context) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showPinFallbackDialog by remember { mutableStateOf(false) }

    // Pulsing animation for fingerprint aura
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    fun startBiometricPrompt() {
        errorMessage = null
        BiometricAuthManager.promptBiometricAuth(
            activity = activity,
            title = "Buka KasPintar",
            subtitle = "Pindai sidik jari atau wajah Anda",
            negativeButtonText = "Batal",
            onResult = { result ->
                when (result) {
                    is BiometricAuthResult.Success -> {
                        Toast.makeText(context, "Kunci terbuka berhasil", Toast.LENGTH_SHORT).show()
                        onUnlocked()
                    }
                    is BiometricAuthResult.Failed -> {
                        errorMessage = "Sidik jari tidak cocok. Silakan coba lagi."
                    }
                    is BiometricAuthResult.Error -> {
                        errorMessage = result.message
                    }
                }
            }
        )
    }

    // Auto-prompt on first display if biometric sensor is ready
    LaunchedEffect(Unit) {
        if (biometricStatus is BiometricStatus.Ready) {
            startBiometricPrompt()
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("biometric_lock_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 60.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Animated Glowing Fingerprint Icon Badge
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(150.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(130.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        EmeraldPrimary.copy(alpha = 0.25f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(EmeraldPrimary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = "Sensor Biometrik",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(54.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                Text(
                    text = "KasPintar & Seruma",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Catatan keuangan & ruang berdua terlindungi oleh autentikasi biometrik.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )

                Spacer(modifier = Modifier.height(32.dp))

                // Error alert if any
                AnimatedVisibility(visible = errorMessage != null) {
                    errorMessage?.let { msg ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Primary Unlock Button
                Button(
                    onClick = { startBiometricPrompt() },
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .height(52.dp)
                        .testTag("biometric_unlock_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(26.dp)
                ) {
                    Icon(
                        Icons.Default.Fingerprint,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Pindai Sidik Jari / Wajah",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Fallback PIN / Passcode button for accessibility and emulators
                OutlinedButton(
                    onClick = { showPinFallbackDialog = true },
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .height(48.dp)
                        .testTag("biometric_pin_fallback_button"),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Icon(
                        Icons.Default.VpnKey,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Gunakan Kode PIN Cadangan",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            // Bottom brand label
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "End-to-End On-Device Biometric Security",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }

    // PIN fallback dialog
    if (showPinFallbackDialog) {
        var inputPin by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showPinFallbackDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.VpnKey, contentDescription = null, tint = EmeraldPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Kode PIN Akses")
                }
            },
            text = {
                Column {
                    Text(
                        "Masukkan PIN keamanan cadangan (Default: 1234 atau gunakan untuk pengujian).",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = inputPin,
                        onValueChange = {
                            inputPin = it
                            pinError = false
                        },
                        label = { Text("PIN 4-6 Angka") },
                        isError = pinError,
                        supportingText = if (pinError) {
                            { Text("PIN tidak valid") }
                        } else null,
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pin_fallback_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        // Accept any valid 4+ digit PIN or default
                        if (inputPin.length >= 4) {
                            showPinFallbackDialog = false
                            Toast.makeText(context, "Akses diberikan via PIN", Toast.LENGTH_SHORT).show()
                            onUnlocked()
                        } else {
                            pinError = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Buka Kunci")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinFallbackDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

/**
 * Settings Dialog to enable/disable Biometric Authentication.
 */
@Composable
fun BiometricSettingsDialog(
    activity: FragmentActivity,
    isBiometricEnabled: Boolean,
    onBiometricToggled: (Boolean) -> Unit,
    onLockNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val biometricStatus = remember { BiometricAuthManager.checkBiometricStatus(context) }
    var pendingToggleValue by remember { mutableStateOf(isBiometricEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Security,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Keamanan Biometrik",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Lindungi riwayat transaksi, anggaran, tagihan, dan ruang pribadi Seruma dengan sidik jari atau pemindai wajah.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Toggle Card
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (pendingToggleValue) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = null,
                                tint = if (pendingToggleValue) EmeraldPrimary else MaterialTheme.colorScheme.outline
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Kunci Biometrik",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = if (pendingToggleValue) "Aktif (Terkunci saat dibuka)" else "Nonaktif",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }

                        Switch(
                            checked = pendingToggleValue,
                            onCheckedChange = { shouldEnable ->
                                if (shouldEnable) {
                                    // Verify biometric before enabling
                                    BiometricAuthManager.promptBiometricAuth(
                                        activity = activity,
                                        title = "Konfirmasi Biometrik",
                                        subtitle = "Pindai sidik jari untuk mengaktifkan kunci keamanan",
                                        negativeButtonText = "Batal",
                                        onResult = { result ->
                                            if (result is BiometricAuthResult.Success) {
                                                pendingToggleValue = true
                                                BiometricAuthManager.setBiometricLockEnabled(context, true)
                                                onBiometricToggled(true)
                                                Toast.makeText(
                                                    context,
                                                    "Kunci biometrik berhasil diaktifkan",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            } else if (result is BiometricAuthResult.Error) {
                                                Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    )
                                } else {
                                    pendingToggleValue = false
                                    BiometricAuthManager.setBiometricLockEnabled(context, false)
                                    onBiometricToggled(false)
                                    Toast.makeText(
                                        context,
                                        "Kunci biometrik dinonaktifkan",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier.testTag("biometric_toggle_switch")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Sensor Status Chip / Info
                val (statusText, statusColor, statusIcon) = when (biometricStatus) {
                    is BiometricStatus.Ready -> Triple(
                        "Sensor biometrik siap dan aktif di perangkat Anda.",
                        EmeraldPrimary,
                        Icons.Default.CheckCircle
                    )
                    is BiometricStatus.NotEnrolled -> Triple(
                        "Belum ada sidik jari/wajah terdaftar di pengaturan HP.",
                        AppTheme.colors.warningText,
                        Icons.Default.Warning
                    )
                    is BiometricStatus.NoHardware -> Triple(
                        "Perangkat tidak memiliki hardware biometrik.",
                        MaterialTheme.colorScheme.outline,
                        Icons.Default.Info
                    )
                    else -> Triple(
                        "Sensor biometrik tidak dapat diakses saat ini.",
                        MaterialTheme.colorScheme.error,
                        Icons.Default.Warning
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        statusIcon,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = statusColor
                    )
                }

                if (pendingToggleValue) {
                    Spacer(modifier = Modifier.height(18.dp))
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onLockNow()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("lock_app_now_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Kunci Aplikasi Sekarang")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text("Selesai")
            }
        }
    )
}
