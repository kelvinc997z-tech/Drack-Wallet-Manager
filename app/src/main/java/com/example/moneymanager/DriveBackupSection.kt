package com.example.moneymanager

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun driveTime(ms: Long): String =
    if (ms <= 0) "-" else SimpleDateFormat("d MMM yyyy, HH:mm", Locale("id", "ID")).format(Date(ms))

private fun sizeLabel(bytes: Long): String = when {
    bytes >= 1_048_576 -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1024 -> "${bytes / 1024} KB"
    else -> "$bytes B"
}

/**
 * Profil → Data → Cadangan & Pulihkan.
 * Utama: Google Drive sungguhan (folder aplikasi tersembunyi, izin drive.appdata).
 * Cadangan: simpan/buka file .json manual.
 */
@Composable
fun GoogleDriveBackupSection(
    isDark: Boolean,
    onNotify: (GooseyNotification) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf<String?>(null) }
    var connected by remember { mutableStateOf(DriveBackup.isConnected(context)) }
    var auto by remember { mutableStateOf(DriveBackup.autoEnabled(context)) }
    var lastAt by remember { mutableStateOf(DriveBackup.lastBackupAt(context)) }
    var backups by remember { mutableStateOf<List<DriveBackup.BackupFile>?>(null) }
    var confirmRestore by remember { mutableStateOf<DriveBackup.BackupFile?>(null) }
    var confirmDisconnect by remember { mutableStateOf(false) }
    var pendingJsonData by remember { mutableStateOf<String?>(null) }
    // Aksi yang menunggu persetujuan akun Google
    var pendingAction by remember { mutableStateOf<(suspend (String) -> Unit)?>(null) }

    fun ok(title: String, msg: String, emoji: String = "☁️") =
        onNotify(GooseyNotification(title = title, message = msg, iconEmoji = emoji, accentColor = Mint))
    fun fail(title: String, e: Throwable?) =
        onNotify(GooseyNotification(title = title, message = e?.message ?: "Terjadi kesalahan.", iconEmoji = "⚠️", accentColor = Coral))

    val consentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { res ->
        val action = pendingAction
        pendingAction = null
        if (res.resultCode != Activity.RESULT_OK || action == null) {
            busy = null
            if (action != null) onNotify(GooseyNotification(
                title = "Izin Google Drive tidak diberikan",
                message = "Bila muncul \"Akses diblokir… belum menyelesaikan proses verifikasi Google\" (403), developer perlu " +
                    "menambahkan email Anda sebagai penguji atau memublikasikan aplikasi di Google Cloud Console.",
                iconEmoji = "🔒", accentColor = Amber
            ))
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            try {
                val token = DriveBackup.tokenFromConsent(context, res.data)
                connected = true
                action(token)
            } catch (e: Exception) {
                fail("Google Drive", e)
            } finally { busy = null }
        }
    }

    /** Minta token (dengan layar persetujuan bila perlu), lalu jalankan [action]; ulangi sekali bila token kedaluwarsa. */
    fun withDrive(label: String, action: suspend (String) -> Unit) {
        if (busy != null) return
        busy = label
        scope.launch {
            var handedOff = false
            try {
                when (val auth = DriveBackup.authorize(context)) {
                    is DriveBackup.Auth.Token -> {
                        connected = true
                        try { action(auth.value) } catch (e: DriveBackup.DriveException) {
                            if (!e.unauthorized) throw e
                            val again = DriveBackup.authorize(context)
                            if (again is DriveBackup.Auth.Token) action(again.value) else throw e
                        }
                    }
                    is DriveBackup.Auth.NeedsConsent -> {
                        pendingAction = action
                        handedOff = true
                        consentLauncher.launch(IntentSenderRequest.Builder(auth.pendingIntent.intentSender).build())
                    }
                }
            } catch (e: Exception) {
                fail("Google Drive", e)
            } finally { if (!handedOff) busy = null }
        }
    }

    val backupAction: suspend (String) -> Unit = { token ->
        val f = DriveBackup.backupNow(context, token)
        lastAt = DriveBackup.lastBackupAt(context)
        ok("Backup Berhasil! ☁️", "Tersimpan di Google Drive (${sizeLabel(f.sizeBytes)}). ${DriveBackup.KEEP} cadangan terbaru disimpan.", "💾")
    }
    val listAction: suspend (String) -> Unit = { token ->
        backups = DriveBackup.list(token)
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
        busy = "file"
        scope.launch {
            try {
                val stream = withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri) }
                    ?: throw IllegalStateException("Gagal membaca berkas.")
                val r = GoogleDriveBackupManager.restoreFromInputStream(context, stream)
                r.onSuccess { ok("Restore Berhasil!", "Dipulihkan: ${it.txCount} transaksi, ${it.accountCount} rekening, ${it.pocketCount} kantong.", "🎉") }
                r.onFailure { fail("Gagal Memulihkan", it) }
            } catch (e: Exception) { fail("Kesalahan Restore", e) } finally { busy = null }
        }
    }

    GlassCard(modifier = modifier.fillMaxWidth().testTag("section_google_drive_backup")) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.size(38.dp).clip(CircleShape)
                        .background(Color(0xFF4285F4).copy(alpha = 0.20f))
                        .border(1.dp, Color(0xFF4285F4).copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) { AppIcon("☁️", size = 21.dp) }
                Column(Modifier.weight(1f)) {
                    Text("Google Drive", color = appTextPrimary(), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (connected) "Terhubung · cadangan terakhir ${driveTime(lastAt)}" else "Belum terhubung",
                        color = if (connected) Mint else appTextDim(), fontSize = 11.sp
                    )
                }
                if (busy != null) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Sky)
            }

            Text(
                "Cadangan disimpan di folder aplikasi tersembunyi di Google Drive Anda. DRACK hanya bisa " +
                    "mengakses folder itu, tidak bisa melihat file lain di Drive.",
                color = appTextDim(), fontSize = 12.sp, lineHeight = 17.sp
            )

            if (!connected) {
                Button(
                    onClick = { withDrive("connect", backupAction) },
                    enabled = busy == null,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_connect_gdrive"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BankBlue, contentColor = BankOnPrimary)
                ) { Text("Hubungkan Google Drive & Backup", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { withDrive("backup", backupAction) },
                        enabled = busy == null,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("btn_backup_gdrive"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BankBlue, contentColor = BankOnPrimary)
                    ) { Text("Backup sekarang", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                    Button(
                        onClick = { withDrive("list", listAction) },
                        enabled = busy == null,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("btn_restore_gdrive"),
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
                        onCheckedChange = { auto = it; DriveBackup.setAutoEnabled(context, it) },
                        modifier = Modifier.testTag("switch_auto_gdrive"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF04213B), checkedTrackColor = Mint,
                            uncheckedThumbColor = Dim, uncheckedTrackColor = Hairline.copy(alpha = 0.1f)
                        )
                    )
                }
                Text(
                    "Putuskan Google Drive",
                    color = Coral, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(enabled = busy == null) { confirmDisconnect = true }
                        .padding(vertical = 4.dp)
                )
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

    // Daftar cadangan di Drive
    backups?.let { list ->
        AlertDialog(
            onDismissRequest = { backups = null },
            containerColor = DialogSurface,
            title = { Text("Pilih Cadangan", color = Ink) },
            text = {
                if (list.isEmpty()) {
                    Text("Belum ada cadangan di Google Drive. Ketuk \"Backup sekarang\" dulu.", color = Dim, fontSize = 13.sp)
                } else {
                    Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        list.forEachIndexed { i, f ->
                            Column(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                    .background(Hairline.copy(alpha = 0.08f))
                                    .clickable { confirmRestore = f }
                                    .padding(12.dp)
                                    .testTag("gdrive_backup_$i")
                            ) {
                                Text(driveTime(f.createdAt) + if (i == 0) "  · terbaru" else "", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(listOfNotNull(sizeLabel(f.sizeBytes), f.owner).joinToString(" · "), color = Dim, fontSize = 11.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { backups = null }) { Text("Tutup", color = Sky) } }
        )
    }

    confirmRestore?.let { f ->
        AlertDialog(
            onDismissRequest = { confirmRestore = null },
            containerColor = DialogSurface,
            title = { Text("Pulihkan cadangan?", color = Ink) },
            text = {
                Text(
                    "Data dari cadangan ${driveTime(f.createdAt)} akan digabung ke data saat ini (data dengan ID sama ditimpa), " +
                        "lalu ikut tersinkron ke akun Anda.",
                    color = Dim, fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmRestore = null
                    backups = null
                    withDrive("restore") { token ->
                        DriveBackup.restore(context, token, f.id)
                            .onSuccess { ok("Restore Berhasil! ☁️", "Dipulihkan: ${it.txCount} transaksi, ${it.accountCount} rekening, ${it.pocketCount} kantong.", "🎉") }
                            .onFailure { fail("Gagal Memulihkan", it) }
                    }
                }, modifier = Modifier.testTag("btn_confirm_restore_gdrive")) { Text("Pulihkan", color = Mint, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { confirmRestore = null }) { Text("Batal", color = Dim) } }
        )
    }

    if (confirmDisconnect) {
        AlertDialog(
            onDismissRequest = { confirmDisconnect = false },
            containerColor = DialogSurface,
            title = { Text("Putuskan Google Drive?", color = Ink) },
            text = {
                Text(
                    "Backup otomatis berhenti di HP ini. Cadangan yang sudah ada tetap tersimpan di Drive. " +
                        "Untuk mencabut izin sepenuhnya: myaccount.google.com → Keamanan → Aplikasi pihak ketiga.",
                    color = Dim, fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDisconnect = false
                    DriveBackup.disconnect(context)
                    connected = false; lastAt = 0L; auto = true
                }) { Text("Putuskan", color = Coral, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { confirmDisconnect = false }) { Text("Batal", color = Dim) } }
        )
    }
}
