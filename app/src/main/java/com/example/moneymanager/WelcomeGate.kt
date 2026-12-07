package com.example.moneymanager

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Pengguna yang belum punya akun (belum masuk) melihat perkenalan dan layar masuk lebih dulu; aplikasi baru terbuka
 * setelah masuk atau daftar. Satu sakelar supaya mudah dimatikan.
 */
/** Layar sambutan + masuk akun sebelum aplikasi. Bisa dimatikan (mis. di tes) lewat AccountGate.required. */
object AccountGate { @Volatile var required = true }

private val GateGreen = Color(0xFF1F7FD0)
private val GateGreenDeep = Color(0xFF1666B0)

/** Perkenalan (3 halaman) lalu layar masuk. */
@Composable
fun WelcomeGate(vm: MainViewModel, onSignUp: () -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    if (step == 0) WelcomeScreen(onGetStarted = { step = 1 }, onSkip = { step = 1 })
    else SignInScreen(vm = vm, onBack = { step = 0 }, onSignUp = onSignUp)
}

private data class Slide(val title: String, val body: String)

@Composable
fun WelcomeScreen(onGetStarted: () -> Unit, onSkip: () -> Unit, startPage: Int = 0) {
    val slides = listOf(
        Slide(tr("Uangmu.\\nLebih cerdas berdua."), tr("Catat pemasukan dan pengeluaran, atur anggaran, dan kelola uang bersama pasangan dalam satu aplikasi.")),
        Slide(tr("Catat lebih cepat."), tr("Tawaran catat dari notifikasi m-banking dan e-wallet, pindai struk, dan input suara. Tidak ada yang tersimpan sebelum Anda setuju.")),
        Slide(tr("Obrolan yang privat."), tr("Pesan di Ruang Pasangan dienkripsi ujung ke ujung. Hanya kalian berdua yang bisa membacanya."))
    ).map { it.copy(title = it.title.replace("\\n", "\n")) }
    val pager = rememberPagerState(initialPage = startPage) { slides.size }
    val uri = LocalUriHandler.current
    Column(Modifier.fillMaxSize().background(Color.White).statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp).testTag("welcome_screen")) {
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End) {
            Text(
                tr("Lewati"), color = GateGreen, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onSkip).padding(horizontal = 10.dp, vertical = 10.dp).testTag("welcome_skip")
            )
        }
        HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.Start) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { WelcomeCard(page) }
                Text(slides[page].title, color = Color(0xFF0F1B2D), fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(14.dp))
                Text(slides[page].body, color = Color(0xFF5B6575), fontSize = 16.sp, lineHeight = 24.sp)
                Spacer(Modifier.height(20.dp))
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalArrangement = Arrangement.Center) {
            repeat(slides.size) { i ->
                Box(
                    Modifier.padding(horizontal = 4.dp).size(if (i == pager.currentPage) 10.dp else 8.dp)
                        .clip(CircleShape).background(if (i == pager.currentPage) GateGreen else Color(0xFFD9DEE3))
                )
            }
        }
        GateButton(tr("Mulai"), onGetStarted, Modifier.testTag("welcome_start"))
        Text(
            tr("Pelajari lebih lanjut"), color = GateGreen, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { runCatching { uri.openUri("https://drack.site") } }
                .padding(vertical = 16.dp).testTag("welcome_learn_more")
        )
    }
}

/** Kartu hijau miring dengan cip dan logo, di atas lingkaran lembut dan bayangan. */
@Composable
private fun WelcomeCard(page: Int) {
    Box(Modifier.fillMaxWidth().height(250.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(220.dp).offset(x = 50.dp, y = (-10).dp).clip(CircleShape).background(Color(0xFFEAF3FC)))
        Box(
            Modifier.size(width = 260.dp, height = 164.dp)
                .graphicsLayer { rotationZ = if (page == 1) 8f else if (page == 2) -4f else -14f }
                .shadow(22.dp, RoundedCornerShape(22.dp), ambientColor = GateGreen.copy(alpha = 0.35f), spotColor = GateGreen.copy(alpha = 0.45f))
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF6E8BFF), Color(0xFF2E9BEA), Color(0xFF5BE6A8))))
                .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.05f))), RoundedCornerShape(22.dp))
                .padding(18.dp)
        ) {
            Box(Modifier.size(width = 42.dp, height = 32.dp).clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = 0.88f)))
            Text("))", color = Color.White.copy(alpha = 0.85f), fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopEnd))
            Text("DRACK", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp, modifier = Modifier.align(Alignment.BottomStart))
        }
    }
}

@Composable
private fun GateButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, loading: Boolean = false) {
    Box(
        modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(50))
            .background(if (enabled) GateGreen else GateGreen.copy(alpha = 0.45f))
            .clickable(enabled = enabled && !loading, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (loading) CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.5.dp)
        else Text(text, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SignInScreen(vm: MainViewModel, onBack: () -> Unit, onSignUp: () -> Unit) {
    val loading by vm.authLoading.collectAsState()
    val error by vm.authError.collectAsState()
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    val canSubmit = email.isNotBlank() && password.isNotEmpty()
    val submit = { vm.signInWithEmail(email, password) }
    Column(Modifier.fillMaxSize().background(Color.White).statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 24.dp).testTag("signin_screen")) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.padding(top = 12.dp).size(44.dp).clip(CircleShape).background(Color(0xFFF1F3F5)).testTag("signin_back")
        ) { Icon(Icons.Default.ArrowBack, contentDescription = tr("Kembali"), tint = Color(0xFF0F1B2D)) }
        Spacer(Modifier.height(36.dp))
        Text(tr("Selamat datang kembali"), color = Color(0xFF0F1B2D), fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(8.dp))
        Text(tr("Masuk untuk melanjutkan"), color = Color(0xFF5B6575), fontSize = 18.sp)
        Spacer(Modifier.height(32.dp))
        GateField(email, { email = it; notice = null }, tr("Email"), Icons.Default.Person, KeyboardType.Email, Modifier.testTag("signin_email"))
        Spacer(Modifier.height(14.dp))
        GateField(
            password, { password = it }, tr("Kata sandi"), Icons.Default.Lock, KeyboardType.Password, Modifier.testTag("signin_password"),
            visual = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            trailing = {
                IconButton(onClick = { visible = !visible }) {
                    Icon(if (visible) Icons.Default.Visibility else Icons.Default.VisibilityOff, contentDescription = if (visible) tr("Sembunyikan kata sandi") else tr("Tampilkan kata sandi"), tint = Color(0xFF0F1B2D))
                }
            }
        )
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.End) {
            Text(
                tr("Lupa kata sandi?"), color = GateGreen, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(enabled = email.isNotBlank()) {
                    vm.sendPasswordReset(email) { notice = tr("Tautan ganti kata sandi dikirim ke email Anda.") }
                }.padding(horizontal = 8.dp, vertical = 10.dp).testTag("signin_forgot")
            )
        }
        val msg = notice ?: error
        if (msg != null) Text(msg, color = if (notice != null) GateGreen else Color(0xFFC0392B), fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp).testTag("signin_message"))
        GateButton(tr("Masuk"), { submit() }, Modifier.testTag("signin_submit"), enabled = canSubmit, loading = loading)
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth().padding(bottom = 18.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Belum punya akun?") + " ", color = Color(0xFF3B4658), fontSize = 15.sp)
            Text(
                tr("Daftar"), color = GateGreen, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onSignUp).padding(horizontal = 4.dp, vertical = 12.dp).testTag("signin_signup")
            )
        }
    }
}

@Composable
private fun GateField(
    value: String, onChange: (String) -> Unit, placeholder: String, icon: androidx.compose.ui.graphics.vector.ImageVector,
    keyboard: KeyboardType, modifier: Modifier = Modifier, visual: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null
) {
    OutlinedTextField(
        value = value, onValueChange = onChange, singleLine = true, visualTransformation = visual,
        placeholder = { Text(placeholder, color = Color(0xFF8A94A3)) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = Color(0xFF0F1B2D)) },
        trailingIcon = trailing,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        shape = RoundedCornerShape(50),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
            focusedIndicatorColor = GateGreen, unfocusedIndicatorColor = Color(0xFFE3E7EB),
            focusedTextColor = Color(0xFF0F1B2D), unfocusedTextColor = Color(0xFF0F1B2D), cursorColor = GateGreen
        ),
        modifier = modifier.fillMaxWidth().heightIn(min = 58.dp)
    )
}
