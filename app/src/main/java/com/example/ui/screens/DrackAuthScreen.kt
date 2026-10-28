package com.example.ui.screens

import android.app.Activity
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.ui.theme.DrackObsidianGradient
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GlassmorphicBackgroundOrbs
import com.example.ui.theme.GlassmorphicCard
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun DrackAuthScreen(
    onSignedIn: (FirebaseUser) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Fast / Google, 1 = Email & Password
    var isSigningIn by remember { mutableStateOf(false) }

    // Email & Password states
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    // Help Dialog
    var showGoogleHelpDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070B14))
    ) {
        // Atmospheric Ambient Glow Orbs
        GlassmorphicBackgroundOrbs(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Spacer(modifier = Modifier.height(24.dp))

            // Premium Drack Wallet Logo / Crest
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF10B981).copy(alpha = 0.35f), Color.Transparent)
                        )
                    )
                    .border(2.dp, Brush.linearGradient(listOf(Color(0xFF10B981), Color(0xFF047857))), CircleShape)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_drack_wallet_asset),
                    contentDescription = "Drack Wallet Logo",
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Drack Wallet",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                color = Color.White,
                letterSpacing = 1.sp
            )

            Text(
                text = "Financial Precision & Ruang Berdua Eksklusif",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF94A3B8),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Trust & Security Badges
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("🔒 Enkripsi Penuh", "👫 Ruang Berdua", "💎 Nol Saldo Awal").forEach { badge ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF1E293B).copy(alpha = 0.8f),
                        border = BorderStroke(1.dp, Color(0xFF334155))
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE2E8F0),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Auth Card in Glassmorphic Container
            GlassmorphicCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                borderWidth = 1.dp,
                glowColor = Color(0xFF10B981)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    // Tab Selector: Cepat / Google vs Email & Sandi
                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = Color(0xFF0F172A),
                        contentColor = Color(0xFF10B981),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = {
                                Text(
                                    "⚡ Cepat & Google",
                                    fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selectedTab == 0) Color(0xFF10B981) else Color(0xFF94A3B8),
                                    fontSize = 13.sp
                                )
                            }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = {
                                Text(
                                    "📧 Email & Sandi",
                                    fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selectedTab == 1) Color(0xFF10B981) else Color(0xFF94A3B8),
                                    fontSize = 13.sp
                                )
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    if (selectedTab == 0) {
                        // TAB 0: FAST LOGIN & GOOGLE SIGN IN
                        // 1. Google Sign In Button
                        Button(
                            onClick = {
                                isSigningIn = true
                                coroutineScope.launch {
                                    try {
                                        val clientId = try {
                                            context.getString(R.string.default_web_client_id)
                                        } catch (_: Exception) {
                                            "975570707817-d8jb21jlvteo5s2i6k6ojcrt7li3uofi.apps.googleusercontent.com"
                                        }

                                        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
                                        val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()

                                        val result = credentialManager.getCredential(context as Activity, request)
                                        val credential = result.credential
                                        if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                                            val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                                            val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                                            val authResult = Firebase.auth.signInWithCredential(authCredential).await()
                                            isSigningIn = false
                                            val user = authResult.user
                                            if (user != null) onSignedIn(user)
                                        } else {
                                            isSigningIn = false
                                            Toast.makeText(context, "Kredensial tidak valid", Toast.LENGTH_SHORT).show()
                                        }
                                    } catch (e: GetCredentialCancellationException) {
                                        isSigningIn = false
                                    } catch (e: Exception) {
                                        isSigningIn = false
                                        showGoogleHelpDialog = true
                                    }
                                }
                            },
                            enabled = !isSigningIn,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("btn_google_signin_drack")
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.Black)
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFF4285F4),
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text("G", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Lanjutkan dengan Google",
                                        color = Color.Black,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1f).height(1.dp).background(Color(0xFF334155)))
                            Text(
                                text = " ATAU MASUK CEPAT (UJI BERDUA) ",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF64748B),
                                fontWeight = FontWeight.Bold
                            )
                            Box(modifier = Modifier.weight(1f).height(1.dp).background(Color(0xFF334155)))
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Fast Demo Account 1 (Suami)
                        Button(
                            onClick = {
                                isSigningIn = true
                                coroutineScope.launch {
                                    try {
                                        val email = "suami.drack@wallet.com"
                                        val pass = "DrackWallet123!"
                                        val result = try {
                                            Firebase.auth.signInWithEmailAndPassword(email, pass).await()
                                        } catch (_: Exception) {
                                            Firebase.auth.createUserWithEmailAndPassword(email, pass).await()
                                        }
                                        val user = result.user
                                        user?.updateProfile(
                                            UserProfileChangeRequest.Builder()
                                                .setDisplayName("Suami (Budi)")
                                                .build()
                                        )?.await()
                                        isSigningIn = false
                                        Toast.makeText(context, "Masuk sebagai Akun Suami!", Toast.LENGTH_SHORT).show()
                                        if (user != null) onSignedIn(user)
                                    } catch (e: Exception) {
                                        isSigningIn = false
                                        Toast.makeText(context, "Gagal: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            enabled = !isSigningIn,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E3A8A)),
                            border = BorderStroke(1.dp, Color(0xFF3B82F6)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_fast_login_suami")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Person, contentDescription = null, tint = Color(0xFF93C5FD), modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Masuk Cepat: Akun Suami (Budi)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Fast Demo Account 2 (Istri)
                        Button(
                            onClick = {
                                isSigningIn = true
                                coroutineScope.launch {
                                    try {
                                        val email = "istri.drack@wallet.com"
                                        val pass = "DrackWallet123!"
                                        val result = try {
                                            Firebase.auth.signInWithEmailAndPassword(email, pass).await()
                                        } catch (_: Exception) {
                                            Firebase.auth.createUserWithEmailAndPassword(email, pass).await()
                                        }
                                        val user = result.user
                                        user?.updateProfile(
                                            UserProfileChangeRequest.Builder()
                                                .setDisplayName("Istri (Siti)")
                                                .build()
                                        )?.await()
                                        isSigningIn = false
                                        Toast.makeText(context, "Masuk sebagai Akun Istri!", Toast.LENGTH_SHORT).show()
                                        if (user != null) onSignedIn(user)
                                    } catch (e: Exception) {
                                        isSigningIn = false
                                        Toast.makeText(context, "Gagal: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            enabled = !isSigningIn,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF831843)),
                            border = BorderStroke(1.dp, Color(0xFFEC4899)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_fast_login_istri")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.PersonOutline, contentDescription = null, tint = Color(0xFFF9A8D4), modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Masuk Cepat: Akun Istri (Siti)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "💡 Masuk sebagai Akun Suami untuk buat Ruang Berdua, lalu logout dan masuk sebagai Istri untuk koneksikan tautan!",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        // TAB 1: EMAIL & PASSWORD SIGN IN
                        OutlinedTextField(
                            value = emailInput,
                            onValueChange = { emailInput = it },
                            label = { Text("Email") },
                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = Color(0xFF10B981)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_email_drack")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = { passwordInput = it },
                            label = { Text("Kata Sandi") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFF10B981)) },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = "Toggle password",
                                        tint = Color(0xFF94A3B8)
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_password_drack")
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (emailInput.isBlank() || passwordInput.length < 6) {
                                        Toast.makeText(context, "Email valid dan sandi minimal 6 karakter dibutuhkan", Toast.LENGTH_SHORT).show()
                                        return@OutlinedButton
                                    }
                                    isSigningIn = true
                                    coroutineScope.launch {
                                        try {
                                            val result = Firebase.auth.createUserWithEmailAndPassword(emailInput.trim(), passwordInput).await()
                                            isSigningIn = false
                                            Toast.makeText(context, "Pendaftaran berhasil!", Toast.LENGTH_SHORT).show()
                                            result.user?.let { onSignedIn(it) }
                                        } catch (e: Exception) {
                                            isSigningIn = false
                                            Toast.makeText(context, "Daftar gagal: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                enabled = !isSigningIn,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("btn_register_drack")
                            ) {
                                Text("Daftar Baru", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }

                            Button(
                                onClick = {
                                    if (emailInput.isBlank() || passwordInput.isBlank()) {
                                        Toast.makeText(context, "Isi email dan kata sandi", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    isSigningIn = true
                                    coroutineScope.launch {
                                        try {
                                            val result = Firebase.auth.signInWithEmailAndPassword(emailInput.trim(), passwordInput).await()
                                            isSigningIn = false
                                            Toast.makeText(context, "Selamat datang!", Toast.LENGTH_SHORT).show()
                                            result.user?.let { onSignedIn(it) }
                                        } catch (e: Exception) {
                                            isSigningIn = false
                                            Toast.makeText(context, "Masuk gagal: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                enabled = !isSigningIn,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("btn_login_drack")
                            ) {
                                if (isSigningIn) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                                } else {
                                    Text("Masuk", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

    if (showGoogleHelpDialog) {
        AlertDialog(
            onDismissRequest = { showGoogleHelpDialog = false },
            title = { Text("Akun Google di Perangkat", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Di lingkungan Android Emulator / browser, akun Google belum tersimpan di setelan perangkat.\n\n" +
                            "Silakan gunakan tombol 'Masuk Cepat: Akun Suami' atau 'Masuk Cepat: Akun Istri', atau gunakan tab 'Email & Sandi' untuk masuk secara instan tanpa hambatan!"
                )
            },
            confirmButton = {
                Button(
                    onClick = { showGoogleHelpDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Mengerti, Gunakan Masuk Cepat")
                }
            }
        )
    }
}
