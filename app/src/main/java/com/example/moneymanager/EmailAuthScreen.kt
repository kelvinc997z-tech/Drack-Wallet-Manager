package com.example.moneymanager

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import com.example.report.TransactionExportHelper
import com.example.security.BiometricAuthManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun EmailAuthScreen(
    vm: MainViewModel,
    onBack: (() -> Unit)? = null,
    onSuccessLogin: (() -> Unit)? = null,
    isDark: Boolean = true,
    onToggleTheme: ((Boolean) -> Unit)? = null,
    onNavigateToSignUp: (() -> Unit)? = null,
    onGooseyNotify: ((GooseyNotification) -> Unit)? = null
) {
    val coroutineScope = rememberCoroutineScope()
    val currentUser by vm.user.collectAsState()
    val authLoading by vm.authLoading.collectAsState()
    val authError by vm.authError.collectAsState()

    // 0: Masuk (Sign in), 1: Daftar (Sign up)
    var isSignUpMode by remember { mutableStateOf(false) }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var localNotice by remember { mutableStateOf<String?>(null) }
    var isSuccessNotice by remember { mutableStateOf(false) }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var resetEmailInput by remember { mutableStateOf("") }

    val emailValid = remember(email) {
        email.isNotBlank() && android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
    }
    val passwordValid = remember(password) {
        password.length >= 6
    }
    val confirmPasswordValid = remember(password, confirmPassword, isSignUpMode) {
        !isSignUpMode || password == confirmPassword
    }

    val canSubmit = emailValid && passwordValid && confirmPasswordValid && !authLoading

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .padding(bottom = 80.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top navigation bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = Color.White
                    )
                }
            } else {
                Spacer(Modifier.size(40.dp))
            }

            Text(
                text = if (currentUser != null) "Profil Akun" else "Autentikasi",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )

            // Right spacer
            Spacer(Modifier.size(40.dp))
        }

        // If User is already signed in
        val user = currentUser
        if (user != null) {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Sky.copy(alpha = 0.20f))
                            .border(2.dp, Sky, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "Avatar",
                            tint = Sky,
                            modifier = Modifier.size(54.dp)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = user.email ?: "Pengguna Terautentikasi",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Mint)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Akun Email Terhubung",
                                color = Mint,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    // Info items
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Penyimpanan Lokal", color = Dim, fontSize = 13.sp)
                        Text("Tersimpan Aman di Perangkat", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Status Autentikasi", color = Dim, fontSize = 13.sp)
                        Text("Firebase Auth Aktif", color = Mint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(Modifier.height(8.dp))

                    Button(
                        onClick = {
                            vm.signOut()
                            localNotice = "Berhasil keluar dari akun"
                            isSuccessNotice = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Coral.copy(alpha = 0.20f),
                            contentColor = Coral
                        ),
                        border = BorderStroke(1.dp, Coral.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Default.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Keluar dari Akun (Sign Out)", fontWeight = FontWeight.Bold)
                    }

                    if (onBack != null) {
                        OutlinedButton(
                            onClick = onBack,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) {
                            Text("Kembali ke Beranda")
                        }
                    }
                }
            }
        } else {
            // Header Branding
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Sky.copy(alpha = 0.15f))
                    .border(1.5.dp, Sky.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = Sky,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "DRACK Wallet Manager",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (isSignUpMode) "Daftar akun baru dengan email" else "Masuk dengan email untuk sinkronisasi",
                color = Dim,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }

        // Mode Switcher: Masuk vs Daftar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val tabs = listOf(false to "Masuk", true to "Daftar Akun Baru")
            tabs.forEach { (mode, label) ->
                val selected = isSignUpMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) Sky.copy(alpha = 0.25f) else Color.Transparent)
                        .border(
                            width = if (selected) 1.dp else 0.dp,
                            color = if (selected) Sky else Color.Transparent,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            if (mode && onNavigateToSignUp != null) {
                                onNavigateToSignUp()
                            } else {
                                isSignUpMode = mode
                                vm.clearAuthError()
                                localNotice = null
                            }
                        }
                        .padding(vertical = 10.dp)
                        .testTag(if (mode) "signup_tab" else "signin_tab"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (selected) Sky else Dim,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        // Error / Notice Display
        val currentError = authError ?: (if (!isSuccessNotice) localNotice else null)
        if (!currentError.isNullOrBlank()) {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_error_box")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Peringatan",
                        tint = Coral,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = currentError,
                        color = Coral,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        if (isSuccessNotice && localNotice != null) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Sukses",
                        tint = Mint,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = localNotice.orEmpty(),
                        color = Mint,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Form Fields in GlassCard
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            // Email Field
            Text("Alamat Email", color = Dim, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    vm.clearAuthError()
                },
                placeholder = { Text("nama@email.com", color = Dim) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("email_input"),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                leadingIcon = {
                    Icon(Icons.Default.Email, contentDescription = "Email", tint = if (emailValid) Sky else Dim)
                },
                isError = email.isNotBlank() && !emailValid,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Sky,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(Modifier.height(12.dp))

            // Password Field
            Text("Kata Sandi", color = Dim, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    vm.clearAuthError()
                },
                placeholder = { Text("Minimal 6 karakter", color = Dim) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("password_input"),
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                leadingIcon = {
                    Icon(Icons.Default.Lock, contentDescription = "Password", tint = if (passwordValid) Sky else Dim)
                },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (passwordVisible) "Sembunyikan" else "Tampilkan",
                            tint = Dim
                        )
                    }
                },
                isError = password.isNotEmpty() && !passwordValid,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Sky,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp)
            )

            // Confirm Password Field (Sign Up only)
            if (isSignUpMode) {
                Spacer(Modifier.height(12.dp))
                Text("Konfirmasi Kata Sandi", color = Dim, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    placeholder = { Text("Ulangi kata sandi", color = Dim) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_password_input"),
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    leadingIcon = {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = if (confirmPassword.isNotEmpty() && confirmPasswordValid) Mint else Dim
                        )
                    },
                    isError = confirmPassword.isNotEmpty() && !confirmPasswordValid,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Sky,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            // Forgot password button (Sign in only)
            if (!isSignUpMode) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "Lupa kata sandi?",
                        color = Sky,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clickable {
                                resetEmailInput = email
                                showForgotPasswordDialog = true
                            }
                            .padding(vertical = 4.dp)
                    )
                }
            }
        }

        // Primary Submit Button
        Button(
            onClick = {
                if (canSubmit) {
                    if (isSignUpMode) {
                        vm.signUpWithEmail(
                            email = email.trim(),
                            password = password,
                            onSuccess = {
                                localNotice = "Akun berhasil dibuat dan Anda telah masuk!"
                                isSuccessNotice = true
                                onSuccessLogin?.invoke()
                            }
                        )
                    } else {
                        vm.signInWithEmail(
                            email = email.trim(),
                            password = password,
                            onSuccess = {
                                localNotice = "Berhasil masuk ke DRACK Wallet!"
                                isSuccessNotice = true
                                onSuccessLogin?.invoke()
                            }
                        )
                    }
                }
            },
            enabled = canSubmit,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(14.dp))
                .testTag("submit_auth_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = Sky,
                contentColor = Color(0xFF04213B),
                disabledContainerColor = Color.White.copy(alpha = 0.12f),
                disabledContentColor = Dim
            )
        ) {
            if (authLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color(0xFF04213B),
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(10.dp))
                Text("Memproses...", fontWeight = FontWeight.Bold)
            } else {
                Text(
                    text = if (isSignUpMode) "Daftar Akun Baru" else "Masuk dengan Email",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }

        // Divider
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = Color.White.copy(alpha = 0.15f))
            Text(" ATAU ", color = Dim, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp))
            HorizontalDivider(modifier = Modifier.weight(1f), color = Color.White.copy(alpha = 0.15f))
        }

        // Guest / Offline Mode Button
        OutlinedButton(
            onClick = {
                onBack?.invoke() ?: onSuccessLogin?.invoke()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
        ) {
            Icon(Icons.Default.Storage, contentDescription = null, tint = Mint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Lanjutkan Mode Offline")
        }

        Text(
            text = "Semua transaksi Anda secara otomatis disimpan secara aman di penyimpanan lokal perangkat, bahkan tanpa koneksi internet.",
            color = Dim,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            lineHeight = 15.sp,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        } // End of unauthenticated else block

        val context = LocalContext.current
        var isBioEnabled by remember {
            mutableStateOf(BiometricAuthManager.isBiometricLockEnabled(context))
        }

        // --- 0. Tema Tampilan (Day / Night Mode Toggle) ---
        if (onToggleTheme != null) {
            GlassCard(modifier = Modifier.fillMaxWidth().testTag("theme_settings_card")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(if (isDark) BankBlue.copy(alpha = 0.20f) else Color(0xFFFBBF24).copy(alpha = 0.20f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (isDark) "🌙" else "☀️", fontSize = 18.sp)
                        }
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Tema Tampilan", color = appTextPrimary(), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isDark) Sky.copy(alpha = 0.2f) else Color(0xFFF59E0B).copy(alpha = 0.2f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(if (isDark) "Night Mode" else "Day Mode", color = if (isDark) Sky else Color(0xFFD97706), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text(
                                text = if (isDark) "Mode malam gelap navy untuk kenyamanan mata" else "Mode siang terang bersih kontras tinggi",
                                color = appTextDim(),
                                fontSize = 11.sp
                            )
                        }
                    }

                    FlipKnopDayNight(
                        isDark = isDark,
                        onToggle = onToggleTheme
                    )
                }
            }
        }

        // --- Google Drive Cloud Backup & Restore ---
        GoogleDriveBackupSection(
            isDark = isDark,
            onNotify = { onGooseyNotify?.invoke(it) }
        )

        // --- 1. Keamanan Biometrik / Sidik Jari (Pindah ke Account) ---
        GlassCard(modifier = Modifier.fillMaxWidth().testTag("biometric_security_card")) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(if (isBioEnabled) Mint.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (isBioEnabled) "🔒" else "🔓", fontSize = 18.sp)
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Kunci Biometrik & Sidik Jari", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            if (isBioEnabled) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Mint.copy(alpha = 0.2f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("Aktif", color = Mint, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Text(
                            text = if (isBioEnabled) "Aplikasi diamankan dengan sensor sidik jari atau PIN perangkat"
                                   else "Aktifkan untuk mengunci akses ke DRACK Wallet",
                            color = Dim,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }

                Switch(
                    checked = isBioEnabled,
                    onCheckedChange = { newState ->
                        isBioEnabled = newState
                        BiometricAuthManager.setBiometricLockEnabled(context, newState)
                        Toast.makeText(
                            context,
                            if (newState) "Kunci biometrik berhasil diaktifkan" else "Kunci biometrik dinonaktifkan",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier.testTag("biometric_toggle_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF04213B),
                        checkedTrackColor = Mint,
                        uncheckedThumbColor = Dim,
                        uncheckedTrackColor = Color.White.copy(alpha = 0.1f)
                    )
                )
            }
        }

        // --- 2. Ekspor Data Transaksi (XLS, CSV, PDF) Berdasarkan Filter ---
        AccountTransactionExportCard(vm = vm)
    }

    // Forgot Password Dialog
    if (showForgotPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showForgotPasswordDialog = false },
            containerColor = Color(0xFF16213A),
            title = {
                Text("Reset Kata Sandi", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Masukkan email yang terdaftar untuk menerima tautan pemulihan kata sandi:",
                        color = Dim,
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = resetEmailInput,
                        onValueChange = { resetEmailInput = it },
                        placeholder = { Text("nama@email.com", color = Dim) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Sky,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (resetEmailInput.isNotBlank()) {
                            vm.sendPasswordReset(
                                email = resetEmailInput.trim(),
                                onSuccess = {
                                    showForgotPasswordDialog = false
                                    localNotice = "Tautan reset telah dikirim ke ${resetEmailInput.trim()}"
                                    isSuccessNotice = true
                                }
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Sky, contentColor = Color(0xFF04213B))
                ) {
                    Text("Kirim Tautan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotPasswordDialog = false }) {
                    Text("Batal", color = Dim)
                }
            }
        )
    }
}

@Composable
private fun AccountTransactionExportCard(vm: MainViewModel) {
    val context = LocalContext.current
    val allTxs by vm.allTransactions.collectAsState()
    val state by vm.state.collectAsState()
    val allCategories = CategoryRegistry.all

    var selectedFormat by remember { mutableStateOf(TransactionExportHelper.ExportFormat.XLS) }
    var selectedType by remember { mutableStateOf(TransactionExportHelper.FilterType.ALL) }
    var selectedCategoryId by remember { mutableStateOf("ALL") }
    var startDateMillis by remember { mutableStateOf<Long?>(null) }
    var endDateMillis by remember { mutableStateOf<Long?>(null) }
    var datePreset by remember { mutableStateOf("Semua") }

    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy", Locale("id", "ID")) }

    fun pickDate(initialMillis: Long?, onDatePicked: (Long) -> Unit) {
        val cal = Calendar.getInstance().apply {
            if (initialMillis != null) timeInMillis = initialMillis
        }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val pickedCal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                onDatePicked(pickedCal.timeInMillis)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    val currentFilter = remember(selectedType, selectedCategoryId, startDateMillis, endDateMillis) {
        TransactionExportHelper.ExportFilter(
            type = selectedType,
            categoryId = selectedCategoryId,
            startMillis = startDateMillis,
            endMillis = endDateMillis
        )
    }

    val filteredList = remember(allTxs, currentFilter) {
        TransactionExportHelper.filterTransactions(allTxs, currentFilter)
    }

    GlassCard(modifier = Modifier.fillMaxWidth().testTag("transaction_export_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Sky.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("📊", fontSize = 18.sp)
                }
                Column {
                    Text("Ekspor Data Transaksi", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("Unduh laporan dalam format XLS, CSV, atau PDF", color = Dim, fontSize = 11.sp)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // 1. Format File Selector
        Text("Pilih Format Berkas:", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TransactionExportHelper.ExportFormat.entries.forEach { fmt ->
                val isSel = selectedFormat == fmt
                val badgeColor = when (fmt) {
                    TransactionExportHelper.ExportFormat.XLS -> Mint
                    TransactionExportHelper.ExportFormat.CSV -> Sky
                    TransactionExportHelper.ExportFormat.PDF -> Coral
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSel) badgeColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, if (isSel) badgeColor else Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectedFormat = fmt }
                        .testTag("export_format_${fmt.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = when (fmt) {
                                TransactionExportHelper.ExportFormat.XLS -> "📗 Excel"
                                TransactionExportHelper.ExportFormat.CSV -> "📄 CSV"
                                TransactionExportHelper.ExportFormat.PDF -> "📕 PDF"
                            },
                            color = if (isSel) badgeColor else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = ".${fmt.extension}",
                            color = Dim,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // 2. Filter Tipe Transaksi
        Text("Filter Tipe Transaksi:", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TransactionExportHelper.FilterType.entries.forEach { fType ->
                FilterChip(
                    selected = selectedType == fType,
                    onClick = { selectedType = fType },
                    label = { Text(fType.label, fontSize = 11.sp) },
                    modifier = Modifier.testTag("export_type_${fType.name.lowercase()}")
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // 3. Filter Kategori
        Text("Filter Kategori:", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedCategoryId == "ALL",
                onClick = { selectedCategoryId = "ALL" },
                label = { Text("Semua Kategori", fontSize = 11.sp) }
            )
            allCategories.forEach { cat ->
                val labelText = if (cat.icon.isNotBlank()) "${cat.icon} ${cat.name}" else cat.name
                FilterChip(
                    selected = selectedCategoryId == cat.id,
                    onClick = { selectedCategoryId = cat.id },
                    label = { Text(labelText, fontSize = 11.sp) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // 4. Rentang Tanggal (Start & End Date)
        Text("Rentang Tanggal (Mulai & Selesai):", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Semua", "Bulan Ini", "30 Hari Terakhir").forEach { preset ->
                val isP = datePreset == preset
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isP) Sky.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f))
                        .border(1.dp, if (isP) Sky else Color.Transparent, RoundedCornerShape(8.dp))
                        .clickable {
                            datePreset = preset
                            when (preset) {
                                "Semua" -> {
                                    startDateMillis = null
                                    endDateMillis = null
                                }
                                "Bulan Ini" -> {
                                    val now = Calendar.getInstance()
                                    now.set(Calendar.DAY_OF_MONTH, 1)
                                    now.set(Calendar.HOUR_OF_DAY, 0)
                                    now.set(Calendar.MINUTE, 0)
                                    now.set(Calendar.SECOND, 0)
                                    now.set(Calendar.MILLISECOND, 0)
                                    startDateMillis = now.timeInMillis
                                    endDateMillis = System.currentTimeMillis()
                                }
                                "30 Hari Terakhir" -> {
                                    startDateMillis = System.currentTimeMillis() - 30L * 86400000L
                                    endDateMillis = System.currentTimeMillis()
                                }
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(preset, color = if (isP) Sky else Color.White, fontSize = 11.sp, fontWeight = if (isP) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Custom Start and End Pickers
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    pickDate(startDateMillis) { picked ->
                        startDateMillis = picked
                        datePreset = "Kustom"
                    }
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Text("Mulai:", color = Dim, fontSize = 10.sp)
                    Text(
                        text = if (startDateMillis != null) dateFormat.format(Date(startDateMillis!!)) else "Semua",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    pickDate(endDateMillis) { picked ->
                        endDateMillis = picked
                        datePreset = "Kustom"
                    }
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Text("Selesai:", color = Dim, fontSize = 10.sp)
                    Text(
                        text = if (endDateMillis != null) dateFormat.format(Date(endDateMillis!!)) else "Sekarang",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Summary Match Info
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Jumlah Transaksi Cocok:", color = Dim, fontSize = 11.sp)
            Text(
                text = "${filteredList.size} data",
                color = if (filteredList.isNotEmpty()) Mint else Coral,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(10.dp))

        // Action Buttons: Ekspor & Bagikan
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    if (filteredList.isEmpty()) {
                        Toast.makeText(context, "Tidak ada data transaksi yang cocok dengan filter", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val result = TransactionExportHelper.exportTransactions(
                        context = context,
                        txs = allTxs,
                        accounts = state.accounts.map { it.first },
                        format = selectedFormat,
                        filter = currentFilter
                    )
                    Toast.makeText(
                        context,
                        "Berhasil disimpan ke Unduhan: ${result.fileName}",
                        Toast.LENGTH_LONG
                    ).show()
                },
                enabled = filteredList.isNotEmpty(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Sky, contentColor = Color(0xFF04213B)),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .testTag("btn_export_download")
            ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Ekspor (${selectedFormat.name})", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = {
                    if (filteredList.isEmpty()) {
                        Toast.makeText(context, "Tidak ada data transaksi yang cocok untuk dibagikan", Toast.LENGTH_SHORT).show()
                        return@OutlinedButton
                    }
                    val result = TransactionExportHelper.exportTransactions(
                        context = context,
                        txs = allTxs,
                        accounts = state.accounts.map { it.first },
                        format = selectedFormat,
                        filter = currentFilter
                    )
                    TransactionExportHelper.shareExportFile(context, result)
                },
                enabled = filteredList.isNotEmpty(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .testTag("btn_export_share")
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp), tint = Mint)
                Spacer(Modifier.width(6.dp))
                Text("Bagikan", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
