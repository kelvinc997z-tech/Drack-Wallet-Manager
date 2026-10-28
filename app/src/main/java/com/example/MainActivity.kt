package com.example

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.fragment.app.FragmentActivity
import com.example.notification.BillNotificationHelper
import com.example.security.BiometricAuthManager
import com.example.ui.components.AddTransactionDialog
import com.example.ui.components.BiometricLockScreen
import com.example.ui.components.BiometricSettingsDialog
import com.example.data.local.CategoryEntity
import com.example.ui.screens.BillsScreen
import com.example.ui.screens.BudgetScreen
import com.example.ui.screens.CoupleAuthAndPairingScreen
import com.example.ui.screens.CoupleCollaborationScreen
import com.example.ui.screens.DrackAuthScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.ColorExpense
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.KasPintarTheme
import com.example.ui.theme.SerumaRose
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ThemeState
import com.example.ui.viewmodel.CoupleViewModel
import com.example.ui.viewmodel.FinanceViewModel
import com.example.ui.voice.VoiceInputDialog
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

enum class AppTab(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TRANSACTIONS("Transaksi", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
    BUDGET("Anggaran", Icons.Filled.PieChart, Icons.Outlined.PieChart),
    BILLS("Tagihan", Icons.Filled.NotificationsActive, Icons.Outlined.Notifications),
    REPORTS("Laporan PDF", Icons.Filled.Assessment, Icons.Outlined.Assessment),
    COUPLE("Berdua", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder)
}

class MainActivity : FragmentActivity() {

    private val viewModel: FinanceViewModel by viewModels()
    private val coupleViewModel: CoupleViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Create Bill Notification Channel on App Startup
        BillNotificationHelper.createNotificationChannel(this)

        val deepLinkCode = intent?.data?.getQueryParameter("code")

        setContent {
            KasPintarTheme(themeMode = ThemeState.currentMode) {
                KasPintarApp(
                    activity = this@MainActivity,
                    viewModel = viewModel,
                    coupleViewModel = coupleViewModel,
                    initialDeepLinkCode = deepLinkCode
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KasPintarApp(
    activity: FragmentActivity,
    viewModel: FinanceViewModel,
    coupleViewModel: CoupleViewModel,
    initialDeepLinkCode: String? = null
) {
    val context = LocalContext.current
    var currentTab by remember { mutableStateOf(if (initialDeepLinkCode != null) AppTab.COUPLE else AppTab.TRANSACTIONS) }

    // Biometric Security States
    var isBiometricEnabled by remember {
        mutableStateOf(BiometricAuthManager.isBiometricLockEnabled(context))
    }
    var isAppUnlocked by remember {
        mutableStateOf(!isBiometricEnabled)
    }
    var showBiometricSettingsDialog by remember { mutableStateOf(false) }

    // Dialog sheets
    var showVoiceDialog by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }

    // State flows from Personal Finance ViewModel
    val currentFilter by viewModel.currentFilter.collectAsStateWithLifecycle()
    val transactions by viewModel.monthlyTransactions.collectAsStateWithLifecycle()
    val budgets by viewModel.monthlyBudgets.collectAsStateWithLifecycle()
    val bills by viewModel.recurringBills.collectAsStateWithLifecycle()
    val summary by viewModel.financialSummary.collectAsStateWithLifecycle()
    val isGeneratingPdf by viewModel.isGeneratingPdf.collectAsStateWithLifecycle()
    val lastGeneratedPdf by viewModel.lastGeneratedPdf.collectAsStateWithLifecycle()

    // Dynamic Categories
    val allCategories by viewModel.allCategories.collectAsStateWithLifecycle()
    val expenseCategories by viewModel.expenseCategories.collectAsStateWithLifecycle()
    val incomeCategories by viewModel.incomeCategories.collectAsStateWithLifecycle()

    // State flows from Couple ViewModel (Seruma Cloud)
    val coupleUser by coupleViewModel.currentUser.collectAsStateWithLifecycle()
    val coupleSpace by coupleViewModel.coupleSpace.collectAsStateWithLifecycle()
    val userProfile by coupleViewModel.userProfile.collectAsStateWithLifecycle()
    val sharedTransactions by coupleViewModel.sharedTransactions.collectAsStateWithLifecycle()
    val familyGoals by coupleViewModel.familyGoals.collectAsStateWithLifecycle()
    val groceries by coupleViewModel.groceries.collectAsStateWithLifecycle()
    val conversationCards by coupleViewModel.conversationCards.collectAsStateWithLifecycle()
    val financialHealth by coupleViewModel.financialHealth.collectAsStateWithLifecycle()

    // Auto join if deep link code is provided and user is logged in
    LaunchedEffect(initialDeepLinkCode, coupleUser) {
        if (!initialDeepLinkCode.isNullOrBlank() && coupleUser != null && (coupleSpace == null || !coupleSpace!!.isPaired)) {
            val name = coupleUser?.displayName ?: "Pasangan"
            coupleViewModel.joinCoupleSpace(
                inviteInput = initialDeepLinkCode,
                partnerName = name,
                partnerRole = "Pasangan",
                onSuccess = {
                    Toast.makeText(context, "Terhubung melalui tautan pasangan!", Toast.LENGTH_LONG).show()
                },
                onError = { err ->
                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    // Voice Input Sheet (Indonesian Natural Language Parsing)
    if (showVoiceDialog) {
        VoiceInputDialog(
            onDismiss = { showVoiceDialog = false },
            onSaveTransaction = { title, amount, type, category, paymentMethod ->
                viewModel.addTransaction(
                    title = title,
                    amount = amount,
                    type = type,
                    category = category,
                    paymentMethod = paymentMethod
                )
            }
        )
    }

    // Manual Input Sheet
    if (showManualDialog) {
        AddTransactionDialog(
            onDismiss = { showManualDialog = false },
            allCategories = allCategories,
            expenseCategories = expenseCategories,
            incomeCategories = incomeCategories,
            onAddCustomCategory = { name, type, colorHex, iconName ->
                viewModel.addCustomCategory(name, type, colorHex, iconName)
            },
            onDeleteCustomCategory = { id ->
                viewModel.deleteCustomCategory(id)
            },
            onSave = { title, amount, type, category, paymentMethod, notes ->
                viewModel.addTransaction(
                    title = title,
                    amount = amount,
                    type = type,
                    category = category,
                    paymentMethod = paymentMethod,
                    notes = notes
                )
            }
        )
    }

    // 0. Initial Screen Gate: DrackAuthScreen (Tampilan awal halaman utama sign-in)
    if (coupleUser == null) {
        DrackAuthScreen(
            onSignedIn = { user ->
                coupleViewModel.onUserSignedIn(user)
            }
        )
        return
    }

    // Biometric Security Lock Overlay: Secures all personal and couple financial records
    if (isBiometricEnabled && !isAppUnlocked) {
        BiometricLockScreen(
            activity = activity,
            onUnlocked = { isAppUnlocked = true }
        )
        return
    }

    // Biometric Settings Dialog
    if (showBiometricSettingsDialog) {
        BiometricSettingsDialog(
            activity = activity,
            isBiometricEnabled = isBiometricEnabled,
            onBiometricToggled = { enabled ->
                isBiometricEnabled = enabled
                if (!enabled) {
                    isAppUnlocked = true
                }
            },
            onLockNow = {
                isAppUnlocked = false
            },
            onDismiss = { showBiometricSettingsDialog = false }
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (currentTab == AppTab.COUPLE) SerumaRose else EmeraldPrimary,
                            shadowElevation = 2.dp,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (currentTab == AppTab.COUPLE) {
                                    Icon(
                                        imageVector = Icons.Default.Favorite,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Text(
                                        text = "Rp",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (currentTab == AppTab.COUPLE) {
                                    coupleSpace?.coupleName ?: "Seruma Berdua"
                                } else {
                                    "Drack Wallet"
                                },
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (currentTab == AppTab.COUPLE) {
                                    if (coupleSpace?.isPaired == true) "2 Akun Terhubung ❤️" else "Koneksi Hanya Berdua"
                                } else {
                                    "Financial Precision & Ruang Berdua"
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    // Logout / Switch Account Button
                    IconButton(
                        onClick = {
                            coupleViewModel.onUserSignedOut()
                            Toast.makeText(context, "Keluar dari akun. Masuk sebagai pasangan untuk uji koneksi.", Toast.LENGTH_LONG).show()
                        },
                        modifier = Modifier.testTag("btn_switch_logout_account")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Logout,
                            contentDescription = "Ganti / Keluar Akun",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Biometric Security Lock Button
                    IconButton(
                        onClick = { showBiometricSettingsDialog = true },
                        modifier = Modifier.testTag("security_settings_button")
                    ) {
                        Icon(
                            imageVector = if (isBiometricEnabled) Icons.Default.Lock else Icons.Default.Fingerprint,
                            contentDescription = "Keamanan Biometrik",
                            tint = if (isBiometricEnabled) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Dark / Light / System Mode Toggle Button
                    IconButton(
                        onClick = {
                            ThemeState.currentMode = when (ThemeState.currentMode) {
                                ThemeMode.LIGHT -> ThemeMode.DARK
                                ThemeMode.DARK -> ThemeMode.SYSTEM
                                ThemeMode.SYSTEM -> ThemeMode.LIGHT
                            }
                            val modeLabel = when (ThemeState.currentMode) {
                                ThemeMode.LIGHT -> "Mode Terang Aktif"
                                ThemeMode.DARK -> "Mode Gelap Aktif"
                                ThemeMode.SYSTEM -> "Mengikuti Tema Sistem"
                            }
                            Toast.makeText(context, modeLabel, Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("theme_mode_toggle")
                    ) {
                        val icon = when (ThemeState.currentMode) {
                            ThemeMode.LIGHT -> Icons.Default.LightMode
                            ThemeMode.DARK -> Icons.Default.DarkMode
                            ThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = "Ganti Tema",
                            tint = if (ThemeState.currentMode == ThemeMode.LIGHT) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (currentTab == AppTab.COUPLE) {
                        if (coupleUser != null) {
                            IconButton(
                                onClick = {
                                    coupleViewModel.onUserSignedOut()
                                    Toast.makeText(context, "Berhasil keluar dari akun", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.testTag("couple_signout_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Logout,
                                    contentDescription = "Keluar Akun",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        // Quick Voice Assistant Button in TopBar for Personal Finance
                        Surface(
                            shape = CircleShape,
                            color = EmeraldPrimary.copy(alpha = 0.12f),
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            IconButton(
                                onClick = { showVoiceDialog = true },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("top_bar_mic_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = "Bicara Transaksi",
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                modifier = Modifier.testTag("main_bottom_nav")
            ) {
                AppTab.values().forEach { tab ->
                    val isSelected = currentTab == tab
                    val unpaidCount = summary.unpaidBillsCount

                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { currentTab = tab },
                        icon = {
                            if (tab == AppTab.BILLS && unpaidCount > 0) {
                                BadgedBox(
                                    badge = {
                                        Badge(containerColor = ColorExpense) {
                                            Text("$unpaidCount")
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.title
                                    )
                                }
                            } else if (tab == AppTab.COUPLE && coupleSpace?.isPaired == true) {
                                BadgedBox(
                                    badge = {
                                        Badge(containerColor = SerumaRose) {
                                            Text("2")
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.title,
                                        tint = if (isSelected) SerumaRose else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.title,
                                    tint = if (isSelected && tab == AppTab.COUPLE) SerumaRose else if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        label = {
                            Text(
                                text = tab.title,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 10.sp
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = if (tab == AppTab.COUPLE) SerumaRose else EmeraldPrimary,
                            selectedTextColor = if (tab == AppTab.COUPLE) SerumaRose else EmeraldPrimary,
                            indicatorColor = if (tab == AppTab.COUPLE) SerumaRose.copy(alpha = 0.15f) else EmeraldPrimary.copy(alpha = 0.15f)
                        ),
                        modifier = Modifier.testTag("nav_item_${tab.name.lowercase()}")
                    )
                }
            }
        },
        floatingActionButton = {
            if (currentTab == AppTab.TRANSACTIONS) {
                FloatingActionButton(
                    onClick = { showVoiceDialog = true },
                    containerColor = EmeraldPrimary,
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(60.dp)
                        .testTag("fab_voice_input")
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Catat Transaksi Suara",
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                AppTab.TRANSACTIONS -> {
                    TransactionsScreen(
                        currentFilter = currentFilter,
                        summary = summary,
                        transactions = transactions,
                        onPreviousMonth = { viewModel.previousMonth() },
                        onNextMonth = { viewModel.nextMonth() },
                        onResetCurrentMonth = { viewModel.resetToCurrentMonth() },
                        onOpenVoiceInput = { showVoiceDialog = true },
                        onOpenManualInput = { showManualDialog = true },
                        onExportPdf = {
                            viewModel.generatePdfReport(context) {}
                            currentTab = AppTab.REPORTS
                        },
                        onDeleteTransaction = { tx -> viewModel.deleteTransaction(tx) }
                    )
                }
                AppTab.BUDGET -> {
                    BudgetScreen(
                        currentFilter = currentFilter,
                        summary = summary,
                        budgets = budgets,
                        transactions = transactions,
                        allCategories = allCategories,
                        expenseCategories = expenseCategories,
                        onAddCustomCategory = { name, type, colorHex, iconName ->
                            viewModel.addCustomCategory(name, type, colorHex, iconName)
                        },
                        onDeleteCustomCategory = { id ->
                            viewModel.deleteCustomCategory(id)
                        },
                        onSaveBudget = { category, limit -> viewModel.saveBudget(category, limit) },
                        onDeleteBudget = { budget -> viewModel.deleteBudget(budget) }
                    )
                }
                AppTab.BILLS -> {
                    BillsScreen(
                        currentFilter = currentFilter,
                        bills = bills,
                        onAddBill = { title, amount, dueDay, category, reminderDays, notes ->
                            viewModel.addRecurringBill(title, amount, dueDay, category, reminderDays, notes)
                        },
                        onDeleteBill = { bill -> viewModel.deleteRecurringBill(bill) },
                        onPayBill = { bill, recordAsExpense -> viewModel.payRecurringBill(bill, recordAsExpense) },
                        onTestNotification = { bill -> viewModel.testBillNotification(context, bill) }
                    )
                }
                AppTab.REPORTS -> {
                    ReportsScreen(
                        currentFilter = currentFilter,
                        summary = summary,
                        transactions = transactions,
                        isGeneratingPdf = isGeneratingPdf,
                        lastGeneratedPdf = lastGeneratedPdf,
                        onGeneratePdf = { viewModel.generatePdfReport(context) {} },
                        onDismissPdfDialog = { viewModel.clearLastPdf() }
                    )
                }
                AppTab.COUPLE -> {
                    // Seruma Couple & Household Space (Koneksi Hanya Berdua dari 2 Akun Berbeda)
                    if (coupleUser == null || coupleSpace == null || !coupleSpace!!.isPaired) {
                        CoupleAuthAndPairingScreen(
                            coupleSpace = coupleSpace,
                            onSignedIn = {
                                val user = Firebase.auth.currentUser
                                if (user != null) {
                                    coupleViewModel.onUserSignedIn(user)
                                }
                            },
                            onCreateSpace = { partnerName, partnerRole, coupleName ->
                                coupleViewModel.createCoupleSpace(
                                    partnerName = partnerName,
                                    partnerRole = partnerRole,
                                    coupleName = coupleName,
                                    onSuccess = {
                                        Toast.makeText(
                                            context,
                                            "Ruang berdua berhasil dibuat! Bagikan tautan undangan ke pasangan.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    },
                                    onError = { err ->
                                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                    }
                                )
                            },
                            onJoinSpace = { inviteInput, partnerName, partnerRole ->
                                coupleViewModel.joinCoupleSpace(
                                    inviteInput = inviteInput,
                                    partnerName = partnerName,
                                    partnerRole = partnerRole,
                                    onSuccess = {
                                        Toast.makeText(
                                            context,
                                            "Berhasil terhubung dengan pasangan! Selamat bergabung.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    },
                                    onError = { err ->
                                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                    }
                                )
                            },
                            onSignOut = {
                                coupleViewModel.onUserSignedOut()
                            }
                        )
                    } else {
                        CoupleCollaborationScreen(
                            coupleSpace = coupleSpace!!,
                            myUid = coupleUser!!.uid,
                            sharedTransactions = sharedTransactions,
                            familyGoals = familyGoals,
                            groceries = groceries,
                            conversationCards = conversationCards,
                            financialHealth = financialHealth,
                            onAddSharedTransaction = { title, amount, type, category, wallet, splitType, notes ->
                                coupleViewModel.addSharedTransaction(
                                    title = title,
                                    amount = amount,
                                    type = type,
                                    category = category,
                                    wallet = wallet,
                                    splitType = splitType,
                                    notes = notes
                                )
                            },
                            onDeleteSharedTransaction = { id ->
                                coupleViewModel.deleteSharedTransaction(id)
                            },
                            onAddReaction = { txId, emoji ->
                                coupleViewModel.addTransactionReaction(txId, emoji)
                            },
                            onUpdateIncomes = { p1, p2 ->
                                coupleViewModel.updatePartnerIncomes(p1, p2)
                            },
                            onAddGoal = { title, target, cat ->
                                coupleViewModel.addFamilyGoal(title, target, cat)
                            },
                            onDepositGoal = { id, amount ->
                                coupleViewModel.depositToGoal(id, amount)
                            },
                            onAddGrocery = { name ->
                                coupleViewModel.addGroceryItem(name)
                            },
                            onToggleGrocery = { id, checked ->
                                coupleViewModel.toggleGrocery(id, checked)
                            },
                            onDeleteGrocery = { id ->
                                coupleViewModel.deleteGrocery(id)
                            },
                            onAnswerCard = { id ->
                                coupleViewModel.answerCard(id)
                            },
                            onInvitePartnerClick = {
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Hai sayang ❤️ Yuk kelola keuangan dan tabungan impian berdua di KasPintar Seruma! Buka tautan ini untuk langsung terhubung: ${coupleSpace?.inviteLink} atau gunakan kode kita: ${coupleSpace?.inviteCode}"
                                    )
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Bagikan Tautan ke Pasangan"))
                            }
                        )
                    }
                }
            }
        }
    }
}
