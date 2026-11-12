package com.example.ui.screens


import com.example.moneymanager.tr
import com.example.moneymanager.GooseyCenter
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.data.model.CoupleSpace
import com.example.ui.theme.AppTheme
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LuxuryCardGradient
import com.example.ui.theme.SerumaRose
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.example.moneymanager.Supa
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.IDToken
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.launch

import android.util.Log
import androidx.credentials.exceptions.NoCredentialException

@Composable
fun CoupleAuthAndPairingScreen(
    coupleSpace: CoupleSpace?,
    onSignedIn: () -> Unit,
    onCreateSpace: (partnerName: String, partnerRole: String, coupleName: String) -> Unit,
    onJoinSpace: (inviteInput: String, partnerName: String, partnerRole: String) -> Unit,
    activity: Activity? = null
) {
    val context = LocalContext.current
    val hostActivity = activity ?: (context as? Activity)
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isSigningIn by remember { mutableStateOf(false) }

    val currentUserState = remember { Supa.user }.collectAsState(initial = Supa.currentUser())
    val currentUser = currentUserState.value

    // 1. Google Sign-In Gate (Masing-masing dari akun berbeda)
    if (currentUser == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = SerumaRose.copy(alpha = 0.12f),
                modifier = Modifier.size(90.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = tr("Love Seruma"),
                        tint = SerumaRose,
                        modifier = Modifier.size(46.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = tr("DrackWallet: Ruang Berdua"),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = tr("Hubungkan akun Google kamu dan pasangan untuk mengelola keuangan rumah tangga, split bill otomatis, tabungan impian, dan checklist belanja bersama."),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
            )

            // Features Pill Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(tr("🔒 2 Akun Berbeda"), tr("🔗 Tautan Undangan"), tr("👛 Multi-Kantong")).forEach { feat ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = feat,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(vertical = 8.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Google Sign-In Button
            Button(
                onClick = {
                    if (isSigningIn) return@Button
                    isSigningIn = true
                    coroutineScope.launch {
                        try {
                            val targetActivity = hostActivity
                            if (targetActivity == null) {
                                GooseyCenter.toast(tr("Sistem Activity tidak tersedia untuk login"))
                                return@launch
                            }
                            val clientId = context.getString(R.string.google_web_client_id)
                            if (clientId.isBlank()) {
                                GooseyCenter.toast(tr("Masuk dengan Google belum dikonfigurasi. Gunakan email dan kata sandi."))
                                return@launch
                            }
                            // Nonce: Supabase memeriksa bahwa token Google dibuat untuk permintaan ini
                            val rawNonce = java.util.UUID.randomUUID().toString()
                            val hashedNonce = java.security.MessageDigest.getInstance("SHA-256").digest(rawNonce.toByteArray()).joinToString("") { "%02x".format(it) }
                            val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).setNonce(hashedNonce).build()
                            val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()

                            val result = credentialManager.getCredential(targetActivity, request)
                            val credential = result.credential
                            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                                val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                                Supa.client.auth.signInWith(IDToken) {
                                    idToken = googleIdToken
                                    provider = Google
                                    nonce = rawNonce
                                }
                                onSignedIn()
                            } else {
                                GooseyCenter.toast(tr("Tipe kredensial tidak valid"))
                            }
                        } catch (e: GetCredentialCancellationException) {
                            // User cancelled account chooser dialog
                            Log.d("CoupleAuth", tr("User cancelled Google sign in dialog"))
                        } catch (e: NoCredentialException) {
                            Log.e("CoupleAuth", tr("No credential available"), e)
                            GooseyCenter.toast(tr("Tidak ada akun Google yang tersambung di perangkat ini. Silakan tambahkan akun Google di Pengaturan Android / Google Play Store."))
                        } catch (e: Exception) {
                            Log.e("CoupleAuth", tr("Login error"), e)
                            val message = e.localizedMessage ?: tr("Terjadi kesalahan saat masuk")
                            if (message.contains("No credentials", ignoreCase = true) || message.contains("16", ignoreCase = true)) {
                                GooseyCenter.toast(tr("Akun Google belum terpasang di perangkat. Tambahkan akun Google di pengaturan Android untuk melanjutkan."))
                            } else {
                                GooseyCenter.toast(tr("Login gagal: {0}", message))
                            }
                        } finally {
                            isSigningIn = false
                        }
                    }
                },
                enabled = !isSigningIn,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("btn_google_signin_couple")
            ) {
                if (isSigningIn) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = EmeraldPrimary)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = AppTheme.colors.primary,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("G", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Black, fontSize = 15.sp)
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = tr("Lanjutkan dengan Google"),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = tr("Koneksi aman terenkripsi. Hanya akun Anda dan akun pasangan yang dapat mengakses ruang bersama."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
        return
    }

    // 2. User Logged in - Checking Room State
    // Scenario A: Room already created, waiting for partner 2
    if (coupleSpace != null && !coupleSpace.isPaired) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = AppTheme.colors.warningContainer,
                modifier = Modifier.size(76.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(imageVector = Icons.Default.HourglassTop, contentDescription = null, tint = AppTheme.colors.warning, modifier = Modifier.size(38.dp))
                }
            }

            Text(
                text = tr("Menunggu Pasangan Bergabung"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = tr("Ruang '{0}' berhasil dibuat! Bagikan tautan undangan berikut agar pasanganmu langsung terhubung dari akun Google miliknya.", coupleSpace.coupleName),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            // Active Account Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.AccountCircle, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(32.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(tr("Akun Kamu (Pembuat Ruang):"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${coupleSpace.partner1Name} (${coupleSpace.partner1Role})", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(currentUser.email ?: "", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Shareable Invite Code & Link Card
            ElevatedCard(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(tr("Kode Undangan Khusus"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, SerumaRose.copy(alpha = 0.4f)),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = coupleSpace.inviteCode,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 4.sp,
                            color = SerumaRose,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                        )
                    }

                    // Direct Link Preview
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Default.Link, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = coupleSpace.inviteLink,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }

                    // Share to WhatsApp / Message
                    Button(
                        onClick = {
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    tr("Hai sayang ❤️ Yuk kelola keuangan dan tabungan impian berdua di DrackWallet! Klik tautan ini untuk langsung terhubung: {0} atau masukkan kode kita: {1}", coupleSpace.inviteLink, coupleSpace.inviteCode)
                                )
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, tr("Bagikan Tautan ke Pasangan")))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SerumaRose),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("Bagikan Tautan ke Pasangan (WhatsApp/SMS)"), fontWeight = FontWeight.Bold)
                    }

                    // Copy Link Button
                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText(tr("Tautan DrackWallet"), coupleSpace.inviteLink)
                            clipboard.setPrimaryClip(clip)
                            GooseyCenter.toast(tr("Tautan undangan berhasil disalin!"))
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("Salin Tautan Undangan"), fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = EmeraldPrimary.copy(alpha = 0.1f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.Sync, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = tr("Aplikasi akan otomatis terbuka ke ruang bersama begitu pasangan kamu memasukkan kode / membuka tautan."),
                        fontSize = 12.sp,
                        color = EmeraldPrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
        return
    }

    // Scenario B: No Room Joined Yet -> Choose Create or Join
    var selectedMode by remember { mutableIntStateOf(0) } // 0 = Buat Ruang, 1 = Gabung Pasangan
    var householdName by remember { mutableStateOf(tr("Keluarga Bahagia")) }
    var partnerName by remember { mutableStateOf(currentUser.displayName ?: "") }
    var partnerRole by remember { mutableStateOf("Suami") }
    var inputInviteInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // User Info Header
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = EmeraldPrimary.copy(alpha = 0.2f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(imageVector = Icons.Default.Person, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(tr("Masuk sebagai:"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(currentUser.email ?: "", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        Surface(
            shape = CircleShape,
            color = SerumaRose.copy(alpha = 0.12f),
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(imageVector = Icons.Default.Group, contentDescription = null, tint = SerumaRose, modifier = Modifier.size(36.dp))
            }
        }

        Text(
            text = tr("Koneksi Khusus Berdua"),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold
        )

        Text(
            text = tr("Tautkan akun Google kamu dengan pasangan. Satu ruang privat hanya dapat diakses oleh tepat 2 orang."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        // Mode Selector Pill (Buat Ruang vs Gabung)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                .padding(4.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selectedMode == 0) SerumaRose else Color.Transparent)
                    .clickable { selectedMode = 0 }
                    .padding(vertical = 10.dp)
            ) {
                Text(
                    text = tr("Buat Ruang Baru"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (selectedMode == 0) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selectedMode == 1) SerumaRose else Color.Transparent)
                    .clickable { selectedMode = 1 }
                    .padding(vertical = 10.dp)
            ) {
                Text(
                    text = tr("Gabung Pasangan"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (selectedMode == 1) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Mode 0: Buat Ruang Baru
        if (selectedMode == 0) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(tr("Detail Rumah Tangga"), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)

                    OutlinedTextField(
                        value = householdName,
                        onValueChange = { householdName = it },
                        label = { Text(tr("Nama Ruang Bersama")) },
                        placeholder = { Text(tr("cth: Rumah Tangga Kita")) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = partnerName,
                        onValueChange = { partnerName = it },
                        label = { Text(tr("Nama Panggilan Kamu")) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true
                    )

                    Text(tr("Peran Kamu:"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Suami", "Istri", "Pasangan").forEach { role ->
                            val isSelected = partnerRole == role
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) SerumaRose else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { partnerRole = role }
                            ) {
                                Text(
                                    text = tr(role),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = {
                            if (householdName.isNotBlank() && partnerName.isNotBlank()) {
                                onCreateSpace(partnerName, partnerRole, householdName)
                            } else {
                                GooseyCenter.toast(tr("Lengkapi nama ruang dan nama panggilan"))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SerumaRose),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_create_couple_space")
                    ) {
                        Text(tr("Buat Ruang & Dapatkan Tautan"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            // Mode 1: Gabung Pasangan dengan Kode atau Tautan
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(tr("Hubungkan Akun dengan Pasangan"), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)

                    Text(
                        text = tr("Tempel tautan undangan yang dikirimkan pasanganmu, atau masukkan kode 6-karakternya langsung."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = inputInviteInput,
                        onValueChange = { inputInviteInput = it },
                        label = { Text(tr("Tautan Undangan atau Kode (cth: DW-8291)")) },
                        placeholder = { Text("https://drack.site/join?code=DW-XXXXXXXX") },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val text = clipboard.primaryClip?.getItemAt(0)?.text?.toString() ?: ""
                                    if (text.isNotBlank()) {
                                        inputInviteInput = text.trim()
                                        GooseyCenter.toast(tr("Ditempel dari clipboard!"))
                                    }
                                }
                            ) {
                                Icon(imageVector = Icons.Default.ContentPaste, contentDescription = "Tempel")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = partnerName,
                        onValueChange = { partnerName = it },
                        label = { Text(tr("Nama Panggilan Kamu")) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true
                    )

                    Text(tr("Peran Kamu:"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Istri", "Suami", "Pasangan").forEach { role ->
                            val isSelected = partnerRole == role
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) SerumaRose else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { partnerRole = role }
                            ) {
                                Text(
                                    text = tr(role),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (inputInviteInput.isNotBlank()) {
                                onJoinSpace(inputInviteInput, partnerName, partnerRole)
                            } else {
                                GooseyCenter.toast(tr("Masukkan tautan atau kode undangan pasangan"))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SerumaRose),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_join_couple_space")
                    ) {
                        Text(tr("Tautkan Akun & Masuk"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Top Status Bar showing live couple pairing status (e.g. "Andi (andi@contoh.com) ❤️ Sari (sari@contoh.com)")
 */
@Composable
fun CoupleStatusBar(
    coupleSpace: CoupleSpace?,
    myUid: String,
    onInvitePartnerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (coupleSpace == null) return
    val context = LocalContext.current

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = SerumaRose.copy(alpha = 0.15f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(imageVector = Icons.Default.Favorite, contentDescription = null, tint = SerumaRose, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Text(
                        text = coupleSpace.coupleName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (coupleSpace.isPaired) {
                            "${coupleSpace.partner1Name} (${coupleSpace.partner1Role}) ❤️ ${coupleSpace.partner2Name} (${coupleSpace.partner2Role})"
                        } else {
                            tr("Menunggu Pasangan Bergabung...")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (coupleSpace.isPaired) AppTheme.colors.income else AppTheme.colors.warning,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (!coupleSpace.isPaired) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SerumaRose,
                    modifier = Modifier.clickable { onInvitePartnerClick() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(tr("Tautan"), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = EmeraldPrimary.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = tr("2 Akun Terhubung"),
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}
