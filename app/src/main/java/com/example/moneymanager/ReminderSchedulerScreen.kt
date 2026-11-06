package com.example.moneymanager

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderSchedulerScreen(
    s: UiState,
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val reminders by vm.reminders.collectAsState()
    val suggestedRecurring by vm.suggestedRecurring.collectAsState()

    var showCreateSheet by remember { mutableStateOf(false) }
    var selectedPreset by remember { mutableStateOf<SuggestedRecurringExpense?>(null) }
    var showTxPickerSheet by remember { mutableStateOf(false) }

    // Check notification permission state (Android 13+)
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
        if (isGranted) {
            vm.testReminderNotification(context)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("reminder_scheduler_screen"),
        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Navigation Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassIconButton("←") { onBack() }
                    Column {
                        Text(
                            text = "Pengingat Pembayaran",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Jadwal harian & mingguan dari transaksi",
                            color = Dim,
                            fontSize = 12.sp
                        )
                    }
                }

                // Quick Test Notification Button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Sky.copy(alpha = 0.15f))
                        .border(1.dp, Sky.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .clickable {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                vm.testReminderNotification(context)
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("btn_test_notification"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("🔔", fontSize = 12.sp)
                        Text(
                            text = "Uji Coba",
                            color = Sky,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Notification Permission Warning Banner (if permission not yet granted on Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFFBBF24).copy(alpha = 0.12f))
                        .border(1.dp, Color(0xFFFBBF24).copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("⚠️", fontSize = 24.sp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Izin Notifikasi Belum Aktif",
                                color = Color(0xFFFBBF24),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "Izinkan notifikasi agar sistem dapat mengirimkan alarm jadwal pembayaran tepat waktu.",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 11.sp
                            )
                        }
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFBBF24)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Izinkan", color = Color(0xFF1E293B), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Section 1: Suggestions from Stored Transactions (Leveraging Transaction Data)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("✨", fontSize = 14.sp)
                        Text(
                            text = "Rekomendasi dari Riwayat Transaksi",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Text(
                    text = "Dideteksi otomatis dari pengeluaran yang sering Anda bayar:",
                    color = Dim,
                    fontSize = 12.sp
                )
            }
        }

        item {
            if (suggestedRecurring.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .padding(14.dp)
                ) {
                    Text(
                        text = "Belum ada transaksi pengeluaran. Catat transaksi terlebih dahulu untuk mendeteksi pengeluaran rutin otomatis.",
                        color = Dim,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    suggestedRecurring.forEach { sug ->
                        val cat = categoryOf(sug.categoryId)
                        Box(
                            modifier = Modifier
                                .width(220.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(18.dp))
                                .padding(14.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(cat.color.copy(alpha = 0.25f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = cat.name.take(1),
                                            color = cat.color,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Sky.copy(alpha = 0.15f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "${sug.occurrenceCount}x tercatat",
                                            color = Sky,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                Text(
                                    text = sug.title,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Text(
                                    text = sug.estimatedAmount.rp(),
                                    color = Mint,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Spacer(Modifier.height(4.dp))

                                Button(
                                    onClick = {
                                        selectedPreset = sug
                                        showCreateSheet = true
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(34.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Sky.copy(alpha = 0.2f),
                                        contentColor = Sky
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("+ Jadwalkan", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 2: Active Scheduled Reminders
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Daftar Pengingat Aktif (${reminders.size})",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Sky)
                        .clickable {
                            selectedPreset = null
                            showCreateSheet = true
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("btn_create_reminder"),
                    contentAlignment = Alignment.Center
                ) {
                    Text("+ Buat Baru", color = Color(0xFF04213B), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (reminders.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text("⏰", fontSize = 36.sp)
                        Text(
                            text = "Belum Ada Pengingat Pembayaran",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Atur pengingat harian atau mingguan untuk tagihan rutin seperti listrik, wifi, atau sewa.",
                            color = Dim,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(reminders, key = { it.id }) { reminder ->
                ReminderItemCard(
                    reminder = reminder,
                    onToggle = { vm.toggleReminder(context, reminder) },
                    onDelete = { vm.deleteReminder(context, reminder) },
                    onTest = { vm.testReminderNotification(context, reminder) }
                )
            }
        }
    }

    // Modal Bottom Sheet: Create or Configure Reminder
    if (showCreateSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                showCreateSheet = false
                selectedPreset = null
            },
            containerColor = Color(0xFF131D33)
        ) {
            ReminderFormSheet(
                preset = selectedPreset,
                storedTransactions = s.monthTx,
                onSave = { newReminder ->
                    vm.addReminder(context, newReminder)
                    showCreateSheet = false
                    selectedPreset = null
                },
                onPickFromTx = {
                    showTxPickerSheet = true
                },
                onDismiss = {
                    showCreateSheet = false
                    selectedPreset = null
                }
            )
        }
    }

    // Transaction Picker Sheet (Select any stored transaction from history)
    if (showTxPickerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTxPickerSheet = false },
            containerColor = Color(0xFF131D33)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .heightIn(max = 480.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Pilih dari Riwayat Transaksi",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Ketuk transaksi untuk mengisi judul dan nominal otomatis:",
                    color = Dim,
                    fontSize = 12.sp
                )

                val expenses = remember(s.monthTx) {
                    s.monthTx.filter { it.type == TxType.OUT && !it.isTransfer }
                }

                if (expenses.isEmpty()) {
                    Text("Belum ada transaksi pengeluaran di bulan ini.", color = Dim, modifier = Modifier.padding(16.dp))
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(expenses, key = { it.id }) { tx ->
                            val cat = categoryOf(tx.categoryId)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.07f))
                                    .clickable {
                                        selectedPreset = SuggestedRecurringExpense(
                                            title = tx.note.ifBlank { cat.name },
                                            estimatedAmount = tx.amount,
                                            categoryId = tx.categoryId,
                                            occurrenceCount = 1,
                                            sourceTxId = tx.id
                                        )
                                        showTxPickerSheet = false
                                    }
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(cat.color.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(cat.name.take(1), color = cat.color, fontWeight = FontWeight.Bold)
                                        }
                                        Column {
                                            Text(
                                                text = tx.note.ifBlank { cat.name },
                                                color = Color.White,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp
                                            )
                                            Text(
                                                text = cat.name + " · " + tx.date.fmtDate(),
                                                color = Dim,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                    Text(
                                        text = tx.amount.rp(),
                                        color = Coral,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Card for an individual active payment reminder
 */
@Composable
fun ReminderItemCard(
    reminder: PaymentReminderEntity,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onTest: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val cat = categoryOf(reminder.categoryId)

    val frequencyText = when (reminder.frequency.uppercase()) {
        "DAILY" -> "Setiap Hari pukul ${String.format("%02d:%02d", reminder.timeHour, reminder.timeMinute)}"
        "WEEKLY" -> {
            val dayName = when (reminder.dayOfWeek) {
                1 -> "Senin"
                2 -> "Selasa"
                3 -> "Rabu"
                4 -> "Kamis"
                5 -> "Jumat"
                6 -> "Sabtu"
                7 -> "Minggu"
                else -> "Senin"
            }
            "Setiap $dayName pukul ${String.format("%02d:%02d", reminder.timeHour, reminder.timeMinute)}"
        }
        "MONTHLY" -> "Tgl ${reminder.dayOfMonth} tiap bulan pukul ${String.format("%02d:%02d", reminder.timeHour, reminder.timeMinute)}"
        else -> "Pengingat Rutin"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (reminder.isEnabled) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.03f))
            .border(
                1.dp,
                if (reminder.isEnabled) Sky.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.08f),
                shape
            )
            .padding(14.dp)
            .testTag("reminder_item_${reminder.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Category Icon
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(cat.color.copy(alpha = if (reminder.isEnabled) 0.25f else 0.10f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = cat.name.take(1),
                        color = if (reminder.isEnabled) cat.color else Dim,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = reminder.title,
                        color = if (reminder.isEnabled) Color.White else Dim,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = reminder.amount.rp(),
                        color = if (reminder.isEnabled) Mint else Dim,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }

                // Switch Toggle
                Switch(
                    checked = reminder.isEnabled,
                    onCheckedChange = { onToggle() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF04213B),
                        checkedTrackColor = Sky,
                        uncheckedThumbColor = Dim,
                        uncheckedTrackColor = Color.White.copy(alpha = 0.1f)
                    )
                )
            }

            // Frequency and schedule details
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("⏰", fontSize = 12.sp)
                    Text(
                        text = frequencyText,
                        color = if (reminder.isEnabled) Sky else Dim,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Tes",
                        color = Sky,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onTest() }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    Text(
                        text = "Hapus",
                        color = Coral,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onDelete() }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

/**
 * Creation Form Bottom Sheet
 */
@Composable
fun ReminderFormSheet(
    preset: SuggestedRecurringExpense?,
    storedTransactions: List<TxEntity>,
    onSave: (PaymentReminderEntity) -> Unit,
    onPickFromTx: () -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(preset) { mutableStateOf(preset?.title ?: "") }
    var amountText by remember(preset) { mutableStateOf(preset?.estimatedAmount?.toString() ?: "") }
    var selectedCategory by remember(preset) { mutableStateOf(preset?.categoryId ?: "bill") }
    // Frequency: "MONTHLY", "WEEKLY", "DAILY"
    var frequency by remember { mutableStateOf("MONTHLY") }
    // 1..31: Tanggal jatuh tempo tagihan tiap bulan
    var selectedDayOfMonth by remember { mutableIntStateOf(10) }
    // 1: Senin .. 7: Minggu
    var selectedDayOfWeek by remember { mutableIntStateOf(1) }
    var selectedHour by remember { mutableIntStateOf(9) }
    var selectedMinute by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(18.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Jadwalkan Pengingat Pembayaran",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Tutup",
                color = Dim,
                fontSize = 13.sp,
                modifier = Modifier.clickable { onDismiss() }
            )
        }

        // Button to pick directly from stored transactions
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Sky.copy(alpha = 0.12f))
                .border(1.dp, Sky.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                .clickable { onPickFromTx() }
                .padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("📋", fontSize = 16.sp)
                Column {
                    Text(
                        text = "Pilih dari Riwayat Transaksi Tersimpan",
                        color = Sky,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Isi judul & nominal langsung dari catatan transaksi Anda",
                        color = Dim,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Title Input
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Nama Pengeluaran / Tagihan") },
            placeholder = { Text("Contoh: Listrik PLN, WiFi Indihome, Sewa Kost") },
            modifier = Modifier.fillMaxWidth().testTag("input_reminder_title"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Sky,
                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            shape = RoundedCornerShape(14.dp)
        )

        // Amount Input
        OutlinedTextField(
            value = amountText,
            onValueChange = { input ->
                amountText = input.filter { it.isDigit() }
            },
            label = { Text("Estimasi Nominal (Rp)") },
            placeholder = { Text("Contoh: 350000") },
            modifier = Modifier.fillMaxWidth().testTag("input_reminder_amount"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Sky,
                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            shape = RoundedCornerShape(14.dp)
        )

        // Frequency Selector (MONTHLY vs WEEKLY vs DAILY)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Frekuensi Pengingat", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "MONTHLY" to "Bulanan (Tgl Tagihan)",
                    "WEEKLY" to "Mingguan",
                    "DAILY" to "Harian"
                ).forEach { (freqKey, freqLabel) ->
                    val isSelected = frequency == freqKey
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) Sky.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f))
                            .border(
                                1.dp,
                                if (isSelected) Sky else Color.White.copy(alpha = 0.12f),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { frequency = freqKey }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = freqLabel,
                            color = if (isSelected) Sky else Dim,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // If Monthly, Day of Month Picker
        val context = androidx.compose.ui.platform.LocalContext.current
        var selectedSpecificDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

        AnimatedVisibility(visible = frequency == "MONTHLY") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Pilih Tanggal Tagihan (Tiap Bulan)", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("Tanggal $selectedDayOfMonth", color = Sky, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }

                // Direct Calendar Date Picker Trigger
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Sky.copy(alpha = 0.15f))
                        .border(1.dp, Sky.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .clickable {
                            val c = java.util.Calendar.getInstance()
                            c.timeInMillis = selectedSpecificDateMillis
                            android.app.DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    selectedDayOfMonth = d
                                    val cal = java.util.Calendar.getInstance()
                                    cal.set(y, m, d)
                                    selectedSpecificDateMillis = cal.timeInMillis
                                },
                                c.get(java.util.Calendar.YEAR),
                                c.get(java.util.Calendar.MONTH),
                                c.get(java.util.Calendar.DAY_OF_MONTH)
                            ).show()
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("📅", fontSize = 16.sp)
                            Column {
                                val localDt = java.time.Instant.ofEpochMilli(selectedSpecificDateMillis)
                                    .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                                val formatted = localDt.format(java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy", java.util.Locale("id", "ID")))
                                Text("Pilih Tanggal dari Kalender", color = Sky, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("Jatuh tempo: $formatted (Tiap tgl $selectedDayOfMonth)", color = Color.White, fontSize = 11.sp)
                            }
                        }
                        Text("Ubah ›", color = Sky, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Quick presets
                Text("Preset Tanggal Populer:", color = Dim, fontSize = 11.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        1 to "Tgl 1 (Awal Bln)",
                        5 to "Tgl 5",
                        10 to "Tgl 10 (Gaji/PLN)",
                        15 to "Tgl 15",
                        20 to "Tgl 20 (BPJS/WiFi)",
                        25 to "Tgl 25 (Payroll)",
                        28 to "Tgl 28",
                        30 to "Tgl 30 (Akhir Bln)"
                    ).forEach { (day, label) ->
                        val isDaySelected = selectedDayOfMonth == day
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isDaySelected) Sky.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f))
                                .border(1.dp, if (isDaySelected) Sky else Color.Transparent, RoundedCornerShape(8.dp))
                                .clickable { selectedDayOfMonth = day }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (isDaySelected) Sky else Color.White,
                                fontSize = 11.sp,
                                fontWeight = if (isDaySelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                // Horizontal scrollable days 1 to 31
                Text("Semua Tanggal (1 s/d 31):", color = Dim, fontSize = 11.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..31).forEach { day ->
                        val isDaySelected = selectedDayOfMonth == day
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (isDaySelected) Sky else Color.White.copy(alpha = 0.08f))
                                .clickable { selectedDayOfMonth = day },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$day",
                                color = if (isDaySelected) Color(0xFF04213B) else Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // If Weekly, Day of Week Picker
        AnimatedVisibility(visible = frequency == "WEEKLY") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Pilih Hari Pengingat", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                val days = listOf(
                    1 to "Sen", 2 to "Sel", 3 to "Rab", 4 to "Kam",
                    5 to "Jum", 6 to "Sab", 7 to "Min"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    days.forEach { (dInt, dName) ->
                        val isDaySelected = selectedDayOfWeek == dInt
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (isDaySelected) Sky else Color.White.copy(alpha = 0.08f))
                                .clickable { selectedDayOfWeek = dInt },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dName,
                                color = if (isDaySelected) Color(0xFF04213B) else Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // Time Picker (Hour presets)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Waktu Alarm: ${String.format("%02d:%02d", selectedHour, selectedMinute)}",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            val timePresets = listOf(
                Pair(8, 0), Pair(9, 0), Pair(12, 0), Pair(18, 0), Pair(20, 0)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                timePresets.forEach { (h, m) ->
                    val isTimeSelected = selectedHour == h && selectedMinute == m
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isTimeSelected) Sky.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f))
                            .border(1.dp, if (isTimeSelected) Sky else Color.White.copy(alpha = 0.1f), RoundedCornerShape(10.dp))
                            .clickable {
                                selectedHour = h
                                selectedMinute = m
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = String.format("%02d:%02d", h, m),
                            color = if (isTimeSelected) Sky else Color.White,
                            fontWeight = if (isTimeSelected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Category Chips
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Kategori Pengeluaran", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CATEGORIES.filter { !it.income }.forEach { cat ->
                    val isCatSelected = selectedCategory == cat.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isCatSelected) cat.color.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f))
                            .border(1.dp, if (isCatSelected) cat.color else Color.White.copy(alpha = 0.1f), RoundedCornerShape(10.dp))
                            .clickable { selectedCategory = cat.id }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = cat.name,
                            color = if (isCatSelected) cat.color else Dim,
                            fontWeight = if (isCatSelected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Save Button
        val isValid = title.isNotBlank() && (amountText.toLongOrNull() ?: 0L) > 0L
        Button(
            onClick = {
                val amt = amountText.toLongOrNull() ?: 0L
                onSave(
                    PaymentReminderEntity(
                        title = title.trim(),
                        amount = amt,
                        categoryId = selectedCategory,
                        frequency = frequency,
                        dayOfWeek = selectedDayOfWeek,
                        dayOfMonth = selectedDayOfMonth,
                        timeHour = selectedHour,
                        timeMinute = selectedMinute,
                        isEnabled = true,
                        linkedTxId = preset?.sourceTxId
                    )
                )
            },
            enabled = isValid,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("btn_save_reminder"),
            colors = ButtonDefaults.buttonColors(
                containerColor = Sky,
                contentColor = Color(0xFF04213B),
                disabledContainerColor = Color.White.copy(alpha = 0.08f),
                disabledContentColor = Dim
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(
                text = "Simpan Jadwal Pengingat",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }
    }
}
