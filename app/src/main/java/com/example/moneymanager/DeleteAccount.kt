package com.example.moneymanager

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Kata yang harus diketik pengguna sebelum akun dihapus (harus sama dengan CONFIRM_WORD di otp-worker/src/account.js). */
const val DELETE_ACCOUNT_CONFIRM = "HAPUS"

/** Isi dialog Hapus akun, dipisah dari dialognya supaya bisa dites dan ditangkap layarnya. */
@Composable
fun DeleteAccountContent(email: String?, confirmText: String, onConfirmText: (String) -> Unit, error: String?, busy: Boolean) {
    Column(Modifier.fillMaxWidth()) {
    Column(Modifier.fillMaxWidth().heightIn(max = 330.dp).verticalScroll(rememberScrollState())) {
        Text(
            tr("Akun dan semua datanya di cloud DRACK dihapus permanen, dan tidak bisa dikembalikan: rekening, transaksi, anggaran, tagihan, utang, dan semua Cadangan Cloud."),
            color = Dim, fontSize = 13.sp, lineHeight = 18.sp
        )
        Spacer(Modifier.height(8.dp))
        Text(
            tr("Data di HP ini juga dibersihkan. Simpan dulu cadangan file (.drack) atau ekspor bila masih perlu."),
            color = Dim, fontSize = 13.sp, lineHeight = 18.sp
        )
        Spacer(Modifier.height(8.dp))
        Text(
            tr("Ruang Pasangan: bila Anda punya pasangan di ruang itu, ruang dan data bersamanya tetap ada untuk pasangan Anda. Bila Anda sendirian di ruang itu, ruangnya ikut terhapus."),
            color = Dim, fontSize = 13.sp, lineHeight = 18.sp
        )
        Spacer(Modifier.height(8.dp))
        Text(
            tr("Dompet kripto tidak terpengaruh, tetapi frasa pemulihannya hanya ada di HP ini. Catat dulu di kertas."),
            color = Dim, fontSize = 13.sp, lineHeight = 18.sp
        )
        if (!email.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(tr("Akun: {0}", email), color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
        Spacer(Modifier.height(12.dp))
        Text(tr("Ketik {0} untuk melanjutkan", DELETE_ACCOUNT_CONFIRM), color = Dim, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(4.dp))
        OutlinedTextField(
            value = confirmText, onValueChange = onConfirmText, singleLine = true, enabled = !busy,
            modifier = Modifier.fillMaxWidth().testTag("input_delete_confirm"),
            colors = appFieldColors(), shape = AppFieldShape
        )
        if (error != null) {
            Spacer(Modifier.height(6.dp))
            Text(error, color = appExpenseColor(), fontSize = 12.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
fun DeleteAccountDialog(email: String?, vm: MainViewModel, onDismiss: () -> Unit, onDeleted: () -> Unit) {
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = DialogSurface,
        title = { DialogTitle(tr("Hapus akun?"), color = appExpenseColor()) },
        text = { DeleteAccountContent(email, text, { text = it; error = null }, error, busy) },
        confirmButton = {
            Button(
                enabled = text.trim() == DELETE_ACCOUNT_CONFIRM && !busy,
                onClick = {
                    busy = true; error = null
                    vm.deleteCloudAccount { err -> busy = false; if (err == null) onDeleted() else error = err }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Coral, contentColor = Color(0xFF2A0A0A)),
                shape = AppButtonShape,
                modifier = Modifier.testTag("btn_confirm_delete_cloud_account")
            ) { Text(if (busy) tr("Menghapus…") else tr("Hapus akun"), fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text(tr("Batal"), color = Dim) } }
    )
}
