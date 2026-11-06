package com.example.moneymanager

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.CoupleAuthAndPairingScreen
import com.example.ui.screens.CoupleCollaborationScreen
import com.example.ui.theme.SerumaRose
import com.example.ui.viewmodel.CoupleViewModel

@Composable
fun CoupleSpaceRootScreen(
    coupleVm: CoupleViewModel = viewModel(),
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val hostActivity = context as? Activity
    val currentUser by coupleVm.currentUser.collectAsState()
    val coupleSpace by coupleVm.coupleSpace.collectAsState()
    val sharedTxs by coupleVm.sharedTransactions.collectAsState()
    val familyGoals by coupleVm.familyGoals.collectAsState()
    val groceries by coupleVm.groceries.collectAsState()
    val conversationCards by coupleVm.conversationCards.collectAsState()
    val financialHealth by coupleVm.financialHealth.collectAsState()

    BackHandler {
        onBack()
    }

    fun shareInvite(inviteCode: String, inviteLink: String) {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(
                Intent.EXTRA_TEXT,
                "Hai sayang ❤️ Yuk kelola keuangan dan tabungan impian berdua di DrackWallet! Buka tautan ini untuk langsung terhubung: $inviteLink atau masukkan kode kita: $inviteCode"
            )
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "Bagikan Tautan ke Pasangan"))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BankBg)
            .statusBarsPadding()
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("btn_back_couple_space")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = Color.White
                    )
                }
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Ruang Suami - Istri",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (coupleSpace?.isPaired == true) Mint else SerumaRose)
                        )
                    }
                    Text(
                        text = if (coupleSpace?.isPaired == true) {
                            "${coupleSpace?.partner1Name} ❤️ ${coupleSpace?.partner2Name} (Terhubung)"
                        } else if (coupleSpace != null) {
                            "Kode Undangan: ${coupleSpace?.inviteCode} (Menunggu Pasangan)"
                        } else {
                            "Koneksi 2 Akun Berbeda via Undangan"
                        },
                        color = Dim,
                        fontSize = 11.sp
                    )
                }
            }

            if (coupleSpace != null) {
                IconButton(
                    onClick = {
                        val space = coupleSpace
                        if (space != null) {
                            shareInvite(space.inviteCode, space.inviteLink)
                        }
                    },
                    modifier = Modifier.testTag("btn_share_invite_top")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Bagikan Tautan Undangan",
                        tint = SerumaRose
                    )
                }
            }
        }

        // Main Content Area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val space = coupleSpace
            val user = currentUser

            if (user == null || space == null || !space.isPaired) {
                CoupleAuthAndPairingScreen(
                    coupleSpace = space,
                    onSignedIn = {
                        Toast.makeText(context, "Berhasil masuk dengan akun Google!", Toast.LENGTH_SHORT).show()
                    },
                    onCreateSpace = { partnerName, partnerRole, coupleName ->
                        coupleVm.createCoupleSpace(
                            partnerName = partnerName,
                            partnerRole = partnerRole,
                            coupleName = coupleName,
                            onSuccess = { created ->
                                Toast.makeText(context, "Ruang dibuat! Kode: ${created.inviteCode}", Toast.LENGTH_LONG).show()
                            },
                            onError = { err ->
                                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                            }
                        )
                    },
                    onJoinSpace = { inviteInput, partnerName, partnerRole ->
                        coupleVm.joinCoupleSpace(
                            inviteInput = inviteInput,
                            partnerName = partnerName,
                            partnerRole = partnerRole,
                            onSuccess = { joined ->
                                Toast.makeText(context, "Selamat! Terhubung dengan ${joined.partner1Name}", Toast.LENGTH_LONG).show()
                            },
                            onError = { err ->
                                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                            }
                        )
                    },
                    activity = hostActivity
                )
            } else {
                CoupleCollaborationScreen(
                    coupleSpace = space,
                    myUid = user.uid,
                    sharedTransactions = sharedTxs,
                    familyGoals = familyGoals,
                    groceries = groceries,
                    conversationCards = conversationCards,
                    financialHealth = financialHealth,
                    onAddSharedTransaction = { title, amount, type, category, wallet, splitType, notes ->
                        coupleVm.addSharedTransaction(title, amount, type, category, wallet, splitType, notes)
                    },
                    onDeleteSharedTransaction = { txId ->
                        coupleVm.deleteSharedTransaction(txId)
                    },
                    onAddReaction = { txId, emoji ->
                        coupleVm.addTransactionReaction(txId, emoji)
                    },
                    onUpdateIncomes = { p1, p2 ->
                        coupleVm.updatePartnerIncomes(p1, p2)
                    },
                    onAddGoal = { title, target, category ->
                        coupleVm.addFamilyGoal(title, target, category)
                    },
                    onDepositGoal = { goalId, amount ->
                        coupleVm.depositToGoal(goalId, amount)
                    },
                    onAddGrocery = { title ->
                        coupleVm.addGroceryItem(title)
                    },
                    onToggleGrocery = { id, comp ->
                        coupleVm.toggleGrocery(id, comp)
                    },
                    onDeleteGrocery = { id ->
                        coupleVm.deleteGrocery(id)
                    },
                    onAnswerCard = { id ->
                        coupleVm.answerCard(id)
                    },
                    onInvitePartnerClick = {
                        shareInvite(space.inviteCode, space.inviteLink)
                    }
                )
            }
        }
    }
}
