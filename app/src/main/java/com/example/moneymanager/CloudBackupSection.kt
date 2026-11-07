package com.example.moneymanager

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun backupTime(ms: Long): String =
    if (ms <= 0) "-" else SimpleDateFormat("d MMM yyyy, HH:mm", Locale("id", "ID")).format(Date(ms))

private fun sizeLabel(bytes: Long): String = when {
    bytes >= 1_048_576 -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1024 -> "${bytes / 1024} KB"
    else -> "$bytes B"
}

/**
 * Profil → Data → Cadangan & Pulihkan.
 * Utama: Cadangan Cloud DRACK (database aplikasi, per akun email); pemulihan dikonfirmasi kode OTP ke email.
 * Tambahan: simpan/buka file .json manual.
 */
@Composable
fun CloudBackupSection(
    isDark: Boolean,
    signedInEmail: String?,
    onNotify: (GooseyNotification) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val otp = remember { EmailOtpService(context) }
    var busy by remember { mutableStateOf<String?>(null) }
    var auto by remember { mutableStateOf(CloudBackup.autoEnabled(context)) }
    var lastAt by remember(signedInEmail) { mutableStateOf(CloudBackup.lastBackupAt(context)) }
    var backups by remember { mutableStateOf<List<CloudBackup.Backup>?>(null) }
    // Cadangan yang dipilih untuk dipulihkan, menunggu kode OTP
    var otpFor by remember { mutableStateOf<CloudBackup.Backup?>(null) }
    var otpSentTo by remember { mutableStateOf<String?>(null) }
    var otpCode by remember { mutableStateOf("") }
    var otpError by remember { mutableStateOf<String?>(null) }
    var resendIn by remember { mutableIntStateOf(0) }
    var pendingJsonData by remember { mutableStateOf<String?>(null) }
    val signedIn = signedInEmail != null

    fun ok(title: String, msg: String, emoji: String = "☁️") =
        onNotify(GooseyNotification(title = title, message = msg, iconEmoji = emoji, accentColor = Mint))
    fun fail(title: String, e: Throwable?) =
        onNotify(GooseyNotification(title = title, message = e?.message ?: "Terjadi kesalahan.", iconEmoji = "⚠️", accentColor = Coral))

    fun runOp(label: String, block: suspend () -> Unit) {
        if (busy != null) return
        busy = label
        scope.launch { try { block() } catch (e: Exception) { fail("Cadangan Cloud", e) } finally { busy = null } }
    }

    LaunchedEffect(resendIn) { if (resendIn > 0) { delay(1000); resendIn-- } }

    /** Kirim kode OTP ke email akun untuk mengonfirmasi pemulihan. */
    fun sendOtp(target: CloudBackup.Backup) {
        runOp("otp") {
            otpError = null
            val d = otp.sendOtp(signedInEmail.orEmpty(), "").getOrElse { throw it }
            when (d) {
                is EmailOtpService.Delivery.Sent -> { otpFor = target; otpSentTo = d.email; otpCode = ""; resendIn = 60 }
                is EmailOtpService.Delivery.LinkSent -> throw IllegalStateException(
                    "Email kode OTP tidak dapat dikirim saat ini (layanan email belum aktif). Coba lagi nanti."
                )
                is EmailOtpService.Delivery.Demo -> throw IllegalStateException("Masuk dengan email terlebih dulu.")
            }
        }
    }

    fun confirmRestore() {
        val target = otpFor ?: return
        val code = otpCode.trim()
        if (code.length != EmailOtpService.OTP_LENGTH) { otpError = "Masukkan ${EmailOtpService.OTP_LENGTH} digit kode dari email."; return }
        runOp("restore") {
            when (val r = otp.verify(code)) {
                EmailOtpService.VerifyResult.Success -> {
                    otpFor = null
                    CloudBackup.restore(context, target)
                        .onSuccess { ok("Restore Berhasil! ☁️", "Dipulihkan: ${it.txCount} transaksi, ${it.accountCount} rekening, ${it.pocketCount} kantong.", "🎉") }
                        .onFailure { fail("Gagal Memulihkan", it) }
                }
                is EmailOtpService.VerifyResult.Wrong -> otpError = "Kode salah. Sisa percobaan: ${r.attemptsLeft}."
                EmailOtpService.VerifyResult.Expired -> otpError = "Kode kedaluwarsa. Kirim ulang kode."
                EmailOtpService.VerifyResult.TooManyAttempts -> otpError = "Terlalu banyak percobaan. Kirim ulang kode."
                is EmailOtpService.VerifyResult.Error -> otpError = r.message
            }
        }
    }

    // ---- file manual (.json) ----
    val createDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        val data = pendingJsonData
        pendingJsonData = null
        if (uri == null || data == null) { busy = null; return@rememberLauncherForActivityResult }
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(data.toByteArray(Charsets.UTF_8)) }
                        ?: throw IllegalStateException("Tidak dapat menulis file.")
                }
                ok("File Tersimpan", "File cadangan .json berhasil disimpan.", "💾")
            } catch (e: Exception) { fail("Gagal Menyimpan", e) } finally { busy = null }
        }
    }
    val openDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runOp("file") {
            val stream = withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri) }
                ?: throw IllegalStateException("Gagal membaca berkas.")
            GoogleDriveBackupManager.restoreFromInputStream(context, stream)
                .onSuccess { ok("Restore Berhasil!", "Dipulihkan: ${it.txCount} transaksi, ${it.accountCount} rekening, ${it.pocketCount} kantong.", "🎉") }
                .onFailure { fail("Gagal Memulihkan", it) }
        }
    }

    GlassCard(modifier = modifier.fillMaxWidth().testTag("section_cloud_backup")) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.size(38.dp).clip(CircleShape)
                        .background(BankBlue.copy(alpha = 0.20f))
                        .border(1.dp, BankBlue.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) { AppIcon("☁️", size = 21.dp) }
                Column(Modifier.weight(1f)) {
                    Text("Cadangan Cloud DRACK", color = appTextPrimary(), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (signedIn) "Cadangan terakhir di HP ini: ${backupTime(lastAt)}" else "Masuk dengan email untuk memakai",
                        color = if (signedIn) Mint else appTextDim(), fontSize = 11.sp
                    )
                }
                if (busy != null) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Sky)
            }

            Text(
                if (signedIn) "Salinan data disimpan di database DRACK, terhubung ke akun $signedInEmail. " +
                    "Memulihkan cadangan wajib memasukkan kode OTP yang dikirim ke email Anda."
                else "Masuk atau daftar dengan email (diverifikasi kode OTP) di halaman ini. Setelah itu data Anda " +
                    "otomatis tersimpan di database dan bisa dicadangkan serta dipulihkan.",
                color = appTextDim(), fontSize = 12.sp, lineHeight = 17.sp
            )

            if (signedIn) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            runOp("backup") {
                                val b = CloudBackup.backupNow(context)
                                lastAt = CloudBackup.lastBackupAt(context)
                                ok("Backup Berhasil! ☁️", "${b.txCount} transaksi tersimpan di Cadangan Cloud. ${CloudBackup.KEEP} cadangan terbaru disimpan.", "💾")
                            }
                        },
                        enabled = busy == null,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("btn_backup_cloud"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BankBlue, contentColor = BankOnPrimary)
                    ) { Text("Backup sekarang", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                    Button(
                        onClick = { runOp("list") { backups = CloudBackup.list(context) } },
                        enabled = busy == null,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("btn_restore_cloud"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDark) Color(0xFF232A36) else Color(0xFFE2E8F0),
                            contentColor = if (isDark) Sky else Color(0xFF0369A1)
                        )
                    ) { Text("Pulihkan…", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Backup otomatis harian", color = appTextPrimary(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("Saat aplikasi ditutup, paling sering sekali sehari", color = appTextDim(), fontSize = 11.sp)
                    }
                    Switch(
                        checked = auto,
                        onCheckedChange = { auto = it; CloudBackup.setAutoEnabled(context, it) },
                        modifier = Modifier.testTag("switch_auto_cloud"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF04213B), checkedTrackColor = Mint,
                            uncheckedThumbColor = Dim, uncheckedTrackColor = Hairline.copy(alpha = 0.1f)
                        )
                    )
                }
            }

            // File manual
            Box(Modifier.fillMaxWidth().height(1.dp).background(Hairline.copy(alpha = 0.12f)))
            Text("File manual (.json)", color = appTextDim(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(
                    onClick = {
                        busy = "file"
                        scope.launch {
                            try {
                                pendingJsonData = GoogleDriveBackupManager.createBackupPayload(context)
                                val name = "drack_wallet_backup_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())}.json"
                                createDocLauncher.launch(name)
                            } catch (e: Exception) { busy = null; fail("Gagal Membuat Cadangan", e) }
                        }
                    },
                    enabled = busy == null,
                    modifier = Modifier.weight(1f).testTag("btn_export_json")
                ) { Text("Simpan ke file", color = Sky, fontSize = 12.sp) }
                TextButton(
                    onClick = { openDocLauncher.launch(arrayOf("application/json", "*/*")) },
                    enabled = busy == null,
                    modifier = Modifier.weight(1f).testTag("btn_import_json")
                ) { Text("Buka file", color = Sky, fontSize = 12.sp) }
            }
        }
    }

    // Daftar cadangan
    backups?.let { list ->
        AlertDialog(
            onDismissRequest = { backups = null },
            containerColor = DialogSurface,
            title = { Text("Pilih Cadangan", color = Ink) },
            text = {
                if (list.isEmpty()) {
                    Text("Belum ada cadangan untuk akun ini. Ketuk \"Backup sekarang\" dulu.", color = Dim, fontSize = 13.sp)
                } else {
                    Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        list.forEachIndexed { i, b ->
                            Column(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                    .background(Hairline.copy(alpha = 0.08f))
                                    .clickable(enabled = busy == null) { backups = null; sendOtp(b) }
                                    .padding(12.dp)
                                    .testTag("cloud_backup_$i")
                            ) {
                                Text(backupTime(b.createdAt) + if (i == 0) "  · terbaru" else "", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    listOf("${b.txCount} transaksi", "${b.accountCount} rekening", sizeLabel(b.sizeBytes), b.device)
                                        .filter { it.isNotBlank() }.joinToString(" · "),
                                    color = Dim, fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { backups = null }) { Text("Tutup", color = Sky) } }
        )
    }

    // Konfirmasi OTP sebelum memulihkan
    otpFor?.let { b ->
        AlertDialog(
            onDismissRequest = { if (busy == null) otpFor = null },
            containerColor = DialogSurface,
            title = { Text("Konfirmasi dengan kode OTP", color = Ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Kode 6 digit sudah dikirim ke ${otpSentTo ?: signedInEmail}. Data dari cadangan ${backupTime(b.createdAt)} " +
                            "akan digabung ke data saat ini (data dengan ID sama ditimpa), lalu ikut tersinkron ke akun Anda.",
                        color = Dim, fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = otpCode,
                        onValueChange = { v -> otpCode = v.filter { it.isDigit() }.take(EmailOtpService.OTP_LENGTH); otpError = null },
                        singleLine = true,
                        placeholder = { Text("••••••", color = Dim) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontSize = 22.sp, letterSpacing = 8.sp, textAlign = TextAlign.Center),
                        modifier = Modifier.fillMaxWidth().testTag("input_restore_otp")
                    )
                    otpError?.let { Text(it, color = Coral, fontSize = 12.sp) }
                    Text(
                        if (resendIn > 0) "Kirim ulang kode dalam $resendIn dtk" else "Kirim ulang kode",
                        color = if (resendIn > 0 || busy != null) Dim else Sky, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = resendIn == 0 && busy == null) { sendOtp(b) }
                            .padding(vertical = 4.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { confirmRestore() }, enabled = busy == null, modifier = Modifier.testTag("btn_confirm_restore_cloud")) {
                    Text("Pulihkan", color = Mint, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { otpFor = null }, enabled = busy == null) { Text("Batal", color = Dim) } }
        )
    }
}
