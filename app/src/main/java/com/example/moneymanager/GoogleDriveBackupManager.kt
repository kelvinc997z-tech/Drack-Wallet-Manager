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
        val debts = dao.debtsOnce()
        val debtEntries = dao.debtEntriesOnce()
        val creditCards = dao.creditCardsOnce()
        val installments = dao.installmentsOnce()
        val contacts = dao.contactsOnce()
        val holdings = dao.holdingsOnce()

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
                    put("icon", a.icon)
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
                    put("icon", p.icon)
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
                    put("icon", s.icon)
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

            // Utang & Piutang
            val debtsArr = JSONArray()
            debts.forEach { d ->
                debtsArr.put(JSONObject().apply {
                    put("id", d.id)
                    put("type", d.type)
                    put("personName", d.personName)
                    put("amount", d.amount)
                    d.accountId?.let { put("accountId", it) }
                    put("date", d.date)
                    d.dueDate?.let { put("dueDate", it) }
                    put("note", d.note)
                    put("isSettled", d.isSettled)
                    d.settledAt?.let { put("settledAt", it) }
                    put("recordToBalance", d.recordToBalance)
                    d.linkedTxId?.let { put("linkedTxId", it) }
                    d.settleTxId?.let { put("settleTxId", it) }
                })
            }
            put("debts", debtsArr)

            // Kontak utang-piutang & aset yang dilacak
            put("contacts", JSONArray().apply {
                contacts.forEach { c -> put(JSONObject().apply { put("id", c.id); put("name", c.name); put("note", c.note) }) }
            })
            put("holdings", JSONArray().apply {
                holdings.forEach { h ->
                    put(JSONObject().apply {
                        put("id", h.id); put("kind", h.kind); put("symbol", h.symbol); put("name", h.name)
                        put("qty", h.qty); put("avgCost", h.avgCost); put("note", h.note)
                    })
                }
            })

            // Kartu kredit & cicilan
            put("credit_cards", JSONArray().apply {
                creditCards.forEach { c ->
                    put(JSONObject().apply { put("accountId", c.accountId); put("creditLimit", c.creditLimit); put("dueDay", c.dueDay) })
                }
            })
            put("installments", JSONArray().apply {
                installments.forEach { i ->
                    put(JSONObject().apply {
                        put("id", i.id); put("accountId", i.accountId); put("name", i.name); put("monthlyAmount", i.monthlyAmount)
                        put("months", i.months); put("startDate", i.startDate); put("note", i.note)
                    })
                }
            })

            // Riwayat cicilan & penambahan utang-piutang
            val debtEntriesArr = JSONArray()
            debtEntries.forEach { e ->
                debtEntriesArr.put(JSONObject().apply {
                    put("id", e.id)
                    put("debtId", e.debtId)
                    put("kind", e.kind)
                    put("amount", e.amount)
                    e.accountId?.let { put("accountId", it) }
                    put("date", e.date)
                    put("note", e.note)
                    e.txId?.let { put("txId", it) }
                })
            }
            put("debt_entries", debtEntriesArr)
        }

        root.toString(2)
    }

    suspend fun restoreFromInputStream(context: Context, inputStream: InputStream): Result<BackupStats> = withContext(Dispatchers.IO) {
        try {
            val content = inputStream.use { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText() }
            val root = JSONObject(content)
            val appSig = root.optString("app", "")
            if (appSig != "DRACK_WALLET" && appSig != "FINEASE") {
                return@withContext Result.failure(IllegalArgumentException(tr("File cadangan bukan format DRACK Wallet yang valid.")))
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
                        name = o.optString("name", tr("Rekening")),
                        initialBalance = o.optLong("initialBalance", 0),
                        isArchived = o.optBoolean("isArchived", false),
                        type = o.optString("type", "BANK"),
                        icon = o.optString("icon", "")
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
                        name = o.optString("name", tr("Kantong")),
                        goal = o.optLong("goal", 0),
                        color = o.optLong("color", 0xFF2E9BEAL),
                        icon = o.optString("icon", "")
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
                        sortOrder = o.optInt("sortOrder", i),
                        icon = o.optString("icon", "")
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

            // Parse Utang & Piutang (cadangan lama tidak memilikinya)
            val debtsArr = root.optJSONArray("debts") ?: JSONArray()
            val debts = mutableListOf<DebtEntity>()
            fun JSONObject.longOrNull(key: String): Long? = if (has(key) && !isNull(key)) optLong(key) else null
            for (i in 0 until debtsArr.length()) {
                val o = debtsArr.getJSONObject(i)
                debts.add(
                    DebtEntity(
                        id = o.optLong("id", LocalIds.next()),
                        type = if (o.optString("type", DEBT_TYPE_DEBT).equals(DEBT_TYPE_LEND, ignoreCase = true)) DEBT_TYPE_LEND else DEBT_TYPE_DEBT,
                        personName = o.optString("personName", tr("Tanpa nama")),
                        amount = o.optLong("amount", 0),
                        accountId = o.longOrNull("accountId"),
                        date = o.optLong("date", System.currentTimeMillis()),
                        dueDate = o.longOrNull("dueDate"),
                        note = o.optString("note", ""),
                        isSettled = o.optBoolean("isSettled", false),
                        settledAt = o.longOrNull("settledAt"),
                        recordToBalance = o.optBoolean("recordToBalance", false),
                        linkedTxId = o.longOrNull("linkedTxId"),
                        settleTxId = o.longOrNull("settleTxId")
                    )
                )
            }

            val debtEntriesArr = root.optJSONArray("debt_entries") ?: JSONArray()
            val debtEntries = mutableListOf<DebtEntryEntity>()
            for (i in 0 until debtEntriesArr.length()) {
                val o = debtEntriesArr.getJSONObject(i)
                debtEntries.add(
                    DebtEntryEntity(
                        id = o.optLong("id", LocalIds.next()),
                        debtId = o.optLong("debtId", 0),
                        kind = if (o.optString("kind", DEBT_ENTRY_PAY).equals(DEBT_ENTRY_ADD, ignoreCase = true)) DEBT_ENTRY_ADD else DEBT_ENTRY_PAY,
                        amount = o.optLong("amount", 0),
                        accountId = o.longOrNull("accountId"),
                        date = o.optLong("date", System.currentTimeMillis()),
                        note = o.optString("note", ""),
                        txId = o.longOrNull("txId")
                    )
                )
            }

            // Kontak & aset (cadangan lama tidak memilikinya)
            val contacts = (root.optJSONArray("contacts") ?: JSONArray()).let { arr ->
                (0 until arr.length()).map { arr.getJSONObject(it) }.map { o ->
                    ContactEntity(id = o.optLong("id", LocalIds.next()), name = o.optString("name", ""), note = o.optString("note", ""))
                }
            }
            val holdings = (root.optJSONArray("holdings") ?: JSONArray()).let { arr ->
                (0 until arr.length()).map { arr.getJSONObject(it) }.map { o ->
                    HoldingEntity(
                        id = o.optLong("id", LocalIds.next()), kind = o.optString("kind", ""), symbol = o.optString("symbol", ""),
                        name = o.optString("name", ""), qty = o.optString("qty", "0"), avgCost = o.optLong("avgCost", 0), note = o.optString("note", "")
                    )
                }
            }

            // Kartu kredit & cicilan (cadangan lama tidak memilikinya)
            val creditCards = (root.optJSONArray("credit_cards") ?: JSONArray()).let { arr ->
                (0 until arr.length()).map { arr.getJSONObject(it) }.map { o ->
                    CreditCardEntity(accountId = o.getLong("accountId"), creditLimit = o.optLong("creditLimit", 0), dueDay = o.optInt("dueDay", 0))
                }
            }
            val installments = (root.optJSONArray("installments") ?: JSONArray()).let { arr ->
                (0 until arr.length()).map { arr.getJSONObject(it) }.map { o ->
                    InstallmentEntity(
                        id = o.optLong("id", LocalIds.next()), accountId = o.getLong("accountId"), name = o.optString("name", ""),
                        monthlyAmount = o.optLong("monthlyAmount", 0), months = o.optInt("months", 0),
                        startDate = o.optLong("startDate", System.currentTimeMillis()), note = o.optString("note", "")
                    )
                }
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
                if (debts.isNotEmpty()) dao.insertDebts(debts)
                if (debtEntries.isNotEmpty()) dao.insertDebtEntries(debtEntries)
                if (contacts.isNotEmpty()) dao.insertContacts(contacts)
                if (holdings.isNotEmpty()) dao.insertHoldings(holdings)
                creditCards.forEach { dao.upsertCreditCard(it) }
                installments.forEach { dao.upsertInstallment(it) }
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

