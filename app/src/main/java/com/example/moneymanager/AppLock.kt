package com.example.moneymanager

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.security.AppPinManager
import com.example.security.BiometricAuthManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Status kunci aplikasi yang bisa diamati dari layar mana pun. */
object AppLockState {
    var biometric by mutableStateOf(false)
        private set
    var pin by mutableStateOf(false)
        private set
    val enabled: Boolean get() = biometric || pin

    fun refresh(context: Context) {
        biometric = BiometricAuthManager.isBiometricLockEnabled(context)
        pin = AppPinManager.isSet(context)
    }
}

/** Waktu di latar belakang sebelum aplikasi terkunci lagi. */
const val APP_RELOCK_AFTER_MS = 30_000L

private fun formatWait(ms: Long): String {
    val s = (ms + 999) / 1000
    return if (s >= 60) "${s / 60} mnt ${s % 60} dtk" else "$s dtk"
}

@Composable
private fun PinDots(length: Int, filled: Int, error: Boolean, shakeX: Float) {
    Row(
        Modifier.graphicsLayer { translationX = shakeX }.semantics { contentDescription = tr("{0} dari {1} angka PIN", filled, length) },
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        repeat(length) { i ->
            val on = i < filled
            Box(
                Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(if (error) Coral else if (on) Sky else Color.Transparent)
                    .border(1.5.dp, if (error) Coral else if (on) Sky else Dim.copy(alpha = 0.6f), CircleShape)
            )
        }
    }
}

/** Papan angka PIN. [leftKey] opsional (mis. tombol sidik jari). */
@Composable
fun PinPad(onDigit: (Char) -> Unit, onDelete: () -> Unit, enabled: Boolean = true, leftKey: (@Composable () -> Unit)? = null) {
    val haptic = LocalHapticFeedback.current
    val rows = listOf(listOf('1', '2', '3'), listOf('4', '5', '6'), listOf('7', '8', '9'))
    Column(verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                row.forEach { d -> PadKey(d.toString(), enabled) { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onDigit(d) } }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) { leftKey?.invoke() }
            PadKey("0", enabled) { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onDigit('0') }
            Box(
                Modifier.size(72.dp).clip(CircleShape).pressScale(enabled = enabled) { onDelete() }.semantics { contentDescription = tr("Hapus angka") },
                contentAlignment = Alignment.Center
            ) { Text("⌫", color = Ink, fontSize = 24.sp) }
        }
    }
}

@Composable
private fun PadKey(label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(Hairline.copy(alpha = if (enabled) 0.07f else 0.03f))
            .border(1.dp, Hairline.copy(alpha = 0.10f), CircleShape)
            .pressScale(targetScale = 0.9f, enabled = enabled, onClick = onClick)
            .testTag("pin_key_$label"),
        contentAlignment = Alignment.Center
    ) { Text(label, color = if (enabled) Ink else Dim, fontSize = 28.sp, fontWeight = FontWeight.SemiBold) }
}

/**
 * Layar kunci aplikasi: PIN dan/atau sidik jari. Tidak ada jalan pintas "tamu".
 * [onForgot] = keluar akun & hapus data di HP ini (data akun tetap di cloud).
 */
@Composable
fun AppLockScreen(
    pinEnabled: Boolean,
    biometricEnabled: Boolean,
    biometricError: String?,
    onBiometric: () -> Unit,
    onUnlocked: () -> Unit,
    onForgot: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var entered by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var lockedMs by remember { mutableLongStateOf(AppPinManager.lockRemainingMs(context)) }
    var showForgot by remember { mutableStateOf(false) }
    val shake = remember { Animatable(0f) }

    LaunchedEffect(lockedMs > 0) {
        while (lockedMs > 0) { delay(1000); lockedMs = AppPinManager.lockRemainingMs(context) }
    }

    fun submit(pin: String) {
        checking = true
        scope.launch {
            when (val r = AppPinManager.verify(context, pin)) {
                AppPinManager.Result.Ok -> { message = null; onUnlocked() }
                is AppPinManager.Result.Wrong -> {
                    error = true; message = tr("PIN salah. {0} percobaan lagi sebelum dijeda.", r.attemptsBeforeLock)
                    shake.animateTo(0f, tween(0)); repeat(3) { shake.animateTo(18f, tween(40)); shake.animateTo(-18f, tween(40)) }; shake.animateTo(0f, tween(40))
                }
                is AppPinManager.Result.Locked -> { error = true; lockedMs = r.remainingMs; message = null }
            }
            entered = ""
            checking = false
            delay(600)
            error = false
        }
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 24.dp)) {
            Box(
                Modifier.size(72.dp).clip(CircleShape).background(BankBlue.copy(alpha = 0.18f)).border(1.5.dp, BankBlue, CircleShape),
                contentAlignment = Alignment.Center
            ) { AppIcon("🔒", size = 34.dp) }
            Spacer(Modifier.height(14.dp))
            Text(tr("DRACK Wallet Terkunci"), color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(
                when {
                    pinEnabled && biometricEnabled -> tr("Masukkan PIN atau gunakan sidik jari")
                    pinEnabled -> tr("Masukkan PIN 6 digit Anda")
                    else -> tr("Gunakan sidik jari / biometrik untuk membuka")
                },
                color = Dim, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp)
            )
            if (pinEnabled) {
                Spacer(Modifier.height(26.dp))
                PinDots(AppPinManager.PIN_LENGTH, entered.length, error, shake.value)
            }
            val note = when {
                lockedMs > 0 -> tr("Terlalu banyak salah. Coba lagi dalam {0}.", formatWait(lockedMs))
                message != null -> message
                biometricError != null -> biometricError
                else -> null
            }
            Box(Modifier.height(44.dp).padding(top = 12.dp), contentAlignment = Alignment.Center) {
                if (checking) CircularProgressIndicator(Modifier.size(20.dp), color = Sky, strokeWidth = 2.dp)
                else if (note != null) Text(note, color = appExpenseColor(), fontSize = 12.sp, textAlign = TextAlign.Center)
            }
        }

        if (pinEnabled) {
            PinPad(
                enabled = lockedMs <= 0 && !checking,
                onDigit = { d ->
                    if (entered.length < AppPinManager.PIN_LENGTH) {
                        entered += d
                        if (entered.length == AppPinManager.PIN_LENGTH) submit(entered)
                    }
                },
                onDelete = { if (entered.isNotEmpty()) entered = entered.dropLast(1) },
                leftKey = if (biometricEnabled) ({
                    Box(Modifier.size(72.dp).clip(CircleShape).pressScale { onBiometric() }.semantics { contentDescription = tr("Buka dengan sidik jari") }, contentAlignment = Alignment.Center) {
                        AppIcon("👆", tint = Sky, size = 30.dp)
                    }
                }) else null
            )
        } else {
            Box(
                Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(16.dp)).background(BankBlue).pressScale { onBiometric() },
                contentAlignment = Alignment.Center
            ) { Text(tr("Buka dengan Biometrik"), color = BankOnPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
        }

        TextButton(onClick = { showForgot = true }, modifier = Modifier.padding(top = 8.dp)) {
            Text(if (pinEnabled) tr("Lupa PIN?") else tr("Tidak bisa membuka?"), color = Dim, fontSize = 13.sp)
        }
    }

    if (showForgot) {
        AlertDialog(
            onDismissRequest = { showForgot = false },
            containerColor = DialogSurface,
            title = { DialogTitle(tr("Atur ulang kunci aplikasi?")) },
            text = {
                Text(
                    tr("Demi keamanan, PIN tidak bisa dilihat atau dipulihkan. Anda akan keluar dari akun dan data di HP ini dihapus. ") +
                        tr("Masuk lagi dengan email & kata sandi untuk memuat kembali semua data dari cloud.\n\n") +
                        tr("Data mode tamu (tanpa akun) akan hilang."),
                    color = Dim, fontSize = 13.sp, lineHeight = 18.sp
                )
            },
            confirmButton = { TextButton(onClick = { showForgot = false; onForgot() }) { Text(tr("Keluar & atur ulang"), color = appExpenseColor(), fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = { showForgot = false }) { Text(tr("Batal"), color = Dim) } }
        )
    }
}

enum class PinSetupMode { Create, Change, Remove }

/** Dialog layar penuh untuk membuat, mengubah, atau menghapus PIN aplikasi. */
@Composable
fun PinSetupDialog(mode: PinSetupMode, onDismiss: () -> Unit, onDone: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Langkah: 0 = PIN lama, 1 = PIN baru, 2 = konfirmasi
    var step by remember { mutableIntStateOf(if (mode == PinSetupMode.Create) 1 else 0) }
    var entered by remember { mutableStateOf("") }
    var first by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun finishStep(pin: String) {
        busy = true
        scope.launch {
            when (step) {
                0 -> when (val r = AppPinManager.verify(context, pin)) {
                    AppPinManager.Result.Ok -> {
                        if (mode == PinSetupMode.Remove) {
                            AppPinManager.clear(context)
                            AppLockState.refresh(context)
                            GooseyCenter.toast(tr("PIN aplikasi dihapus"))
                            onDone()
                        } else { step = 1; message = null }
                    }
                    is AppPinManager.Result.Wrong -> message = tr("PIN lama salah. {0} percobaan lagi.", r.attemptsBeforeLock)
                    is AppPinManager.Result.Locked -> message = tr("Terlalu banyak salah. Coba lagi dalam {0}.", formatWait(r.remainingMs))
                }
                1 -> if (AppPinManager.isWeak(pin)) message = tr("PIN terlalu mudah ditebak. Hindari angka berurutan atau sama semua.")
                     else { first = pin; step = 2; message = null }
                2 -> if (pin != first) { message = tr("PIN tidak sama. Ulangi dari awal."); step = 1; first = "" }
                     else {
                         AppPinManager.setPin(context, pin)
                         AppLockState.refresh(context)
                         GooseyCenter.toast(if (mode == PinSetupMode.Create) tr("PIN aplikasi aktif") else tr("PIN aplikasi diperbarui"))
                         onDone()
                     }
            }
            entered = ""
            busy = false
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxSize().background(DialogSurface).statusBarsPadding().navigationBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDismiss) { Text(tr("Batal"), color = Dim) }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    when (step) { 0 -> tr("Masukkan PIN lama"); 1 -> tr("Buat PIN baru"); else -> tr("Ulangi PIN baru") },
                    color = Ink, fontSize = 21.sp, fontWeight = FontWeight.Bold
                )
                Text(
                    when (step) {
                        0 -> if (mode == PinSetupMode.Remove) tr("Verifikasi untuk menghapus PIN") else tr("Verifikasi sebelum mengganti PIN")
                        1 -> tr("6 angka, jangan berurutan atau sama semua")
                        else -> tr("Masukkan sekali lagi untuk konfirmasi")
                    },
                    color = Dim, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp)
                )
                Spacer(Modifier.height(26.dp))
                PinDots(AppPinManager.PIN_LENGTH, entered.length, message != null && entered.isEmpty(), 0f)
                Box(Modifier.height(48.dp).padding(top = 12.dp), contentAlignment = Alignment.Center) {
                    if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = Sky, strokeWidth = 2.dp)
                    else message?.let { Text(it, color = appExpenseColor(), fontSize = 12.sp, textAlign = TextAlign.Center) }
                }
            }
            PinPad(
                enabled = !busy,
                onDigit = { d ->
                    if (entered.length < AppPinManager.PIN_LENGTH) {
                        entered += d
                        if (entered.length == AppPinManager.PIN_LENGTH) finishStep(entered)
                    }
                },
                onDelete = { if (entered.isNotEmpty()) entered = entered.dropLast(1) }
            )
            Text(tr("PIN disimpan sebagai hash terenkripsi di HP ini, tidak pernah dikirim ke server."), color = Dim, fontSize = 11.sp, textAlign = TextAlign.Center)
        }
    }
}
