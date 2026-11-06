package com.example.moneymanager

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.room.withTransaction
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupStats(
    val accountCount: Int,
    val pocketCount: Int,
    val categoryCount: Int,
    val txCount: Int,
    val timestamp: Long
)

object GoogleDriveBackupManager {

    suspend fun createBackupPayload(context: Context): String = withContext(Dispatchers.IO) {
        val db = AppDb.build(context)
        val dao = db.dao()

        val accounts = dao.accountsOnce()
        val pockets = dao.pocketsOnce()
        val categories = dao.categoriesOnce()
        val txs = dao.txsOnce()
        val spendLimits = dao.spendLimitsOnce()
        val subcategories = dao.subcategoriesOnce()

        val root = JSONObject().apply {
            put("app", "DRACK_WALLET")
            put("schema_version", 2)
            put("exported_at", System.currentTimeMillis())
            put("date_formatted", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))

            // Accounts
            val accountsArr = JSONArray()
            accounts.forEach { a ->
                accountsArr.put(JSONObject().apply {
                    put("id", a.id)
                    put("name", a.name)
                    put("initialBalance", a.initialBalance)
                    put("isArchived", a.isArchived)
                    put("type", a.type)
                })
            }
            put("accounts", accountsArr)

            // Pockets
            val pocketsArr = JSONArray()
            pockets.forEach { p ->
                pocketsArr.put(JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("goal", p.goal)
                    put("color", p.color)
                })
            }
            put("pockets", pocketsArr)

            // Categories
            val categoriesArr = JSONArray()
            categories.forEach { c ->
                categoriesArr.put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("color", c.color)
                    put("isIncome", c.isIncome)
                    put("isArchived", c.isArchived)
                    put("sortOrder", c.sortOrder)
                    put("icon", c.icon)
                })
            }
            put("categories", categoriesArr)

            // Subcategories
            val subcategoriesArr = JSONArray()
            subcategories.forEach { s ->
                subcategoriesArr.put(JSONObject().apply {
                    put("id", s.id)
                    put("parentCategoryId", s.parentCategoryId)
                    put("name", s.name)
                    put("isArchived", s.isArchived)
                    put("sortOrder", s.sortOrder)
                })
            }
            put("subcategories", subcategoriesArr)

            // Transactions
            val txArr = JSONArray()
            txs.forEach { t ->
                txArr.put(JSONObject().apply {
                    put("id", t.id)
                    put("accountId", t.accountId)
                    put("categoryId", t.categoryId)
                    put("amount", t.amount)
                    put("type", t.type.name)
                    put("note", t.note)
                    put("date", t.date)
                    t.pocketId?.let { put("pocketId", it) }
                    put("isTransfer", t.isTransfer)
                    t.transferId?.let { put("transferId", it) }
                    put("isRecurring", t.isRecurring)
                    t.recurringFrequency?.let { put("recurringFrequency", it) }
                    t.nextRecurringDate?.let { put("nextRecurringDate", it) }
                    put("isUnlimitedRecurring", t.isUnlimitedRecurring)
                })
            }
            put("transactions", txArr)

            // Spend Limits
            val limitsArr = JSONArray()
            spendLimits.forEach { l ->
                limitsArr.put(JSONObject().apply {
                    put("id", l.id)
                    l.categoryId?.let { put("categoryId", it) }
                    put("monthlyLimit", l.monthlyLimit)
                    put("periodMonth", l.periodMonth)
                })
            }
            put("spend_limits", limitsArr)
        }

        root.toString(2)
    }

    suspend fun restoreFromInputStream(context: Context, inputStream: InputStream): Result<BackupStats> = withContext(Dispatchers.IO) {
        try {
            val content = inputStream.use { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText() }
            val root = JSONObject(content)
            val appSig = root.optString("app", "")
            if (appSig != "DRACK_WALLET" && appSig != "FINEASE") {
                return@withContext Result.failure(IllegalArgumentException("File cadangan bukan format DRACK Wallet yang valid."))
            }

            val db = AppDb.build(context)
            val dao = db.dao()

            // Parse Accounts
            val accountsArr = root.optJSONArray("accounts") ?: JSONArray()
            val accounts = mutableListOf<AccountEntity>()
            for (i in 0 until accountsArr.length()) {
                val o = accountsArr.getJSONObject(i)
                accounts.add(
                    AccountEntity(
                        id = o.optLong("id", 0),
                        name = o.optString("name", "Rekening"),
                        initialBalance = o.optLong("initialBalance", 0),
                        isArchived = o.optBoolean("isArchived", false),
                        type = o.optString("type", "BANK")
                    )
                )
            }

            // Parse Pockets
            val pocketsArr = root.optJSONArray("pockets") ?: JSONArray()
            val pockets = mutableListOf<PocketEntity>()
            for (i in 0 until pocketsArr.length()) {
                val o = pocketsArr.getJSONObject(i)
                pockets.add(
                    PocketEntity(
                        id = o.optLong("id", 0),
                        name = o.optString("name", "Kantong"),
                        goal = o.optLong("goal", 0),
                        color = o.optLong("color", 0xFF2E9BEAL)
                    )
                )
            }

            // Parse Categories
            val categoriesArr = root.optJSONArray("categories") ?: JSONArray()
            val categories = mutableListOf<CategoryEntity>()
            for (i in 0 until categoriesArr.length()) {
                val o = categoriesArr.getJSONObject(i)
                categories.add(
                    CategoryEntity(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        color = o.getLong("color"),
                        isIncome = o.getBoolean("isIncome"),
                        isArchived = o.optBoolean("isArchived", false),
                        sortOrder = o.optInt("sortOrder", i),
                        icon = o.optString("icon", "")
                    )
                )
            }

            // Parse Subcategories
            val subcategoriesArr = root.optJSONArray("subcategories") ?: JSONArray()
            val subcategories = mutableListOf<SubcategoryEntity>()
            for (i in 0 until subcategoriesArr.length()) {
                val o = subcategoriesArr.getJSONObject(i)
                subcategories.add(
                    SubcategoryEntity(
                        id = o.getString("id"),
                        parentCategoryId = o.getString("parentCategoryId"),
                        name = o.getString("name"),
                        isArchived = o.optBoolean("isArchived", false),
                        sortOrder = o.optInt("sortOrder", i)
                    )
                )
            }

            // Parse Transactions
            val txArr = root.optJSONArray("transactions") ?: JSONArray()
            val txs = mutableListOf<TxEntity>()
            for (i in 0 until txArr.length()) {
                val o = txArr.getJSONObject(i)
                val typeStr = o.optString("type", "OUT")
                val txType = if (typeStr.equals("IN", ignoreCase = true)) TxType.IN else TxType.OUT
                txs.add(
                    TxEntity(
                        id = o.optLong("id", 0),
                        accountId = o.optLong("accountId", 1),
                        categoryId = o.optString("categoryId", "other_exp"),
                        amount = o.optLong("amount", 0),
                        type = txType,
                        note = o.optString("note", ""),
                        date = o.optLong("date", System.currentTimeMillis()),
                        pocketId = if (o.has("pocketId")) o.getLong("pocketId") else null,
                        isTransfer = o.optBoolean("isTransfer", false),
                        transferId = if (o.has("transferId")) o.getString("transferId") else null,
                        isRecurring = o.optBoolean("isRecurring", false),
                        recurringFrequency = if (o.has("recurringFrequency")) o.getString("recurringFrequency") else null,
                        nextRecurringDate = if (o.has("nextRecurringDate")) o.getLong("nextRecurringDate") else null,
                        isUnlimitedRecurring = o.optBoolean("isUnlimitedRecurring", true)
                    )
                )
            }

            // Parse Spend Limits (sebelumnya ikut diekspor tetapi tidak pernah dipulihkan)
            val limitsArr = root.optJSONArray("spend_limits") ?: JSONArray()
            val limits = mutableListOf<SpendLimitEntity>()
            for (i in 0 until limitsArr.length()) {
                val o = limitsArr.getJSONObject(i)
                limits.add(
                    SpendLimitEntity(
                        id = o.optLong("id", 0),
                        categoryId = if (o.has("categoryId") && !o.isNull("categoryId")) o.getString("categoryId") else null,
                        monthlyLimit = o.optLong("monthlyLimit", 0),
                        periodMonth = o.optString("periodMonth", "")
                    )
                )
            }

            // Tulis ke database dalam satu transaksi (semua masuk, atau tidak sama sekali).
            // Memakai instance database yang sama dengan ViewModel, jadi layar langsung diperbarui.
            db.withTransaction {
                if (accounts.isNotEmpty()) dao.insertAccounts(accounts)
                if (pockets.isNotEmpty()) dao.insertPockets(pockets)
                // Timpa kategori sesuai backup (nama, warna, ikon), termasuk kategori bawaan dengan ID sama
                categories.forEach { dao.upsertCategory(it) }
                if (subcategories.isNotEmpty()) dao.insertSubcategories(subcategories)
                if (txs.isNotEmpty()) dao.insertTxs(txs)
                limits.forEach { dao.upsertSpendLimit(it) }
            }

            val stats = BackupStats(
                accountCount = accounts.size,
                pocketCount = pockets.size,
                categoryCount = categories.size,
                txCount = txs.size,
                timestamp = root.optLong("exported_at", System.currentTimeMillis())
            )

            Result.success(stats)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

/**
 * UI Component for Google Drive Cloud Backup & Restore.
 */
@Composable
fun GoogleDriveBackupSection(
    isDark: Boolean,
    onNotify: (GooseyNotification) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isOperating by remember { mutableStateOf(false) }
    var pendingJsonData by remember { mutableStateOf<String?>(null) }

    // Launcher for creating/saving document to Google Drive / Cloud
    val createDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null && pendingJsonData != null) {
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { os: OutputStream ->
                        os.write(pendingJsonData!!.toByteArray(Charsets.UTF_8))
                        os.flush()
                    }
                    withContext(Dispatchers.Main) {
                        onNotify(
                            GooseyNotification(
                                title = "Backup Berhasil! ☁️",
                                message = "Data transaksi berhasil disimpan ke Google Drive.",
                                iconEmoji = "💾",
                                accentColor = Mint
                            )
                        )
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        onNotify(
                            GooseyNotification(
                                title = "Gagal Menyimpan",
                                message = "Terjadi kesalahan: ${e.localizedMessage}",
                                iconEmoji = "⚠️",
                                accentColor = Coral
                            )
                        )
                    }
                } finally {
                    pendingJsonData = null
                    isOperating = false
                }
            }
        } else {
            isOperating = false
            pendingJsonData = null
        }
    }

    // Launcher for opening/restoring document from Google Drive / Cloud
    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            isOperating = true
            coroutineScope.launch {
                try {
                    val stream = context.contentResolver.openInputStream(uri)
                    if (stream != null) {
                        val result = GoogleDriveBackupManager.restoreFromInputStream(context, stream)
                        if (result.isSuccess) {
                            val stats = result.getOrThrow()
                            onNotify(
                                GooseyNotification(
                                    title = "Restore Berhasil! ☁️",
                                    message = "Dipulihkan: ${stats.txCount} transaksi, ${stats.accountCount} rekening, ${stats.pocketCount} kantong dari Google Drive.",
                                    iconEmoji = "🎉",
                                    accentColor = Mint
                                )
                            )
                        } else {
                            onNotify(
                                GooseyNotification(
                                    title = "Gagal Memulihkan",
                                    message = result.exceptionOrNull()?.message ?: "Format file tidak cocok.",
                                    iconEmoji = "⚠️",
                                    accentColor = Coral
                                )
                            )
                        }
                    }
                } catch (e: Exception) {
                    onNotify(
                        GooseyNotification(
                            title = "Kesalahan Restore",
                            message = e.localizedMessage ?: "Gagal membaca berkas.",
                            iconEmoji = "⚠️",
                            accentColor = Coral
                        )
                    )
                } finally {
                    isOperating = false
                }
            }
        }
    }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("section_google_drive_backup")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF4285F4).copy(alpha = 0.20f))
                        .border(1.dp, Color(0xFF4285F4).copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    AppIcon("☁️", size = 21.dp)
                }

                Column {
                    Text(
                        text = "Google Drive Cloud Backup",
                        color = appTextPrimary(),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Simpan dan pulihkan transaksi Anda dengan aman",
                        color = appTextDim(),
                        fontSize = 11.sp
                    )
                }
            }

            Text(
                text = "Cadangkan semua riwayat mutasi, kantong, rekening, dan kategori langsung ke akun Google Drive Anda.",
                color = appTextDim(),
                fontSize = 12.sp,
                lineHeight = 17.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Button 1: Backup ke Google Drive
                Button(
                    onClick = {
                        isOperating = true
                        coroutineScope.launch {
                            val json = GoogleDriveBackupManager.createBackupPayload(context)
                            pendingJsonData = json
                            val filename = "drack_wallet_backup_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())}.json"
                            createDocLauncher.launch(filename)
                        }
                    },
                    enabled = !isOperating,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_backup_gdrive"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BankBlue,
                        contentColor = BankOnPrimary
                    )
                ) {
                    Text("☁️ Backup Drive", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                // Button 2: Restore dari Google Drive
                Button(
                    onClick = {
                        openDocLauncher.launch(arrayOf("application/json", "*/*"))
                    },
                    enabled = !isOperating,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_restore_gdrive"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDark) Color(0xFF232A36) else Color(0xFFE2E8F0),
                        contentColor = if (isDark) Sky else Color(0xFF0369A1)
                    )
                ) {
                    Text("📥 Restore Drive", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}
