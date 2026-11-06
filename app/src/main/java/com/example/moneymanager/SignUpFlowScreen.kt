package com.example.moneymanager

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Full Sign Up Screen with 7 Choreographed Animation Flows:
 * 1. Floating Label (Floating animated input headers)
 * 2. Zigzag (Dynamic pulsing zigzag progress path between steps)
 * 3. Flow Fill (Organic sinusoidal liquid wave filling container as inputs validate)
 * 4. Load & Success (Morphing bouncy spinner into success checkmark)
 * 5. Push Slide (Fluid horizontal push transition between Steps)
 * 6. Box Bounce (Tactile spring overshoot on each OTP 6-box digit entry)
 * 7. Check Draw (Dynamic vector path drawing of checkmark upon verification)
 * With realistic Email OTP verification flow sent to registered email!
 */
@Composable
fun SignUpFlowScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
    onSuccessSignUp: () -> Unit,
    onGooseyNotify: (GooseyNotification) -> Unit,
    isDark: Boolean = true,
    onToggleTheme: ((Boolean) -> Unit)? = null
) {
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    // Current Step: 1 = Registration Info, 2 = Email OTP Verification, 3 = Check Draw Celebration
    var currentStep by remember { mutableIntStateOf(1) }

    // Form inputs
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    // OTP state
    var generatedOtp by remember { mutableStateOf("") }
    var otpDigits by remember { mutableStateOf(List(6) { "" }) }
    var otpError by remember { mutableStateOf(false) }
    var resendCooldown by remember { mutableIntStateOf(60) }
    var isSubmittingInfo by remember { mutableStateOf(false) }
    var isVerifyingOtp by remember { mutableStateOf(false) }

    // Calculate validation fill fraction for Flow Fill (0.0f to 1.0f)
    val nameValid = fullName.trim().length >= 2
    val emailValid = android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
    val passwordValid = password.length >= 6
    val formProgress by remember(nameValid, emailValid, passwordValid) {
        derivedStateOf {
            var p = 0f
            if (nameValid) p += 0.33f
            if (emailValid) p += 0.33f
            if (passwordValid) p += 0.34f
            p
        }
    }

    // Function to generate and dispatch OTP
    fun dispatchEmailOtp() {
        val code = (100000..999999).random().toString()
        generatedOtp = code
        resendCooldown = 60
        onGooseyNotify(
            GooseyNotification(
                title = "Verifikasi Email DRACK",
                message = "Kode OTP Anda: $code (Kirim ke ${email.trim()})",
                iconEmoji = "✉️",
                accentColor = Mint,
                actionLabel = "Salin",
                onAction = {
                    otpDigits = code.map { it.toString() }
                }
            )
        )
    }

    // Timer for OTP cooldown
    LaunchedEffect(currentStep, resendCooldown) {
        if (currentStep == 2 && resendCooldown > 0) {
            delay(1000)
            resendCooldown--
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .background(if (isDark) BankBg else Color(0xFFF1F5F9))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .padding(bottom = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        if (currentStep > 1) currentStep-- else onBack()
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFFE2E8F0))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = if (isDark) Color.White else Color(0xFF0F172A)
                    )
                }

                Text(
                    text = "Daftar Akun Baru",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color.White else Color(0xFF0F172A)
                )

                if (onToggleTheme != null) {
                    FlipKnopDayNight(
                        isDark = isDark,
                        onToggle = onToggleTheme
                    )
                } else {
                    Spacer(Modifier.size(40.dp))
                }
            }

            Spacer(Modifier.height(8.dp))

            // 2. EFFECT: ZIGZAG Progress Indicator
            ZigzagStepIndicator(
                currentStep = currentStep,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            )

            Spacer(Modifier.height(16.dp))

            // 5. EFFECT: PUSH SLIDE Content Transitions
            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally(tween(340)) { it } + fadeIn(tween(280)))
                            .togetherWith(slideOutHorizontally(tween(300)) { -it } + fadeOut(tween(200)))
                    } else {
                        (slideInHorizontally(tween(340)) { -it } + fadeIn(tween(280)))
                            .togetherWith(slideOutHorizontally(tween(300)) { it } + fadeOut(tween(200)))
                    }
                },
                label = "stepPushSlideTransition"
            ) { step ->
                when (step) {
                    1 -> {
                        // ==========================================
                        // STEP 1: Registration Form with Flow Fill
                        // ==========================================
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(
                                    14.dp,
                                    RoundedCornerShape(28.dp),
                                    spotColor = BankBlue.copy(alpha = 0.35f)
                                )
                                .clip(RoundedCornerShape(28.dp))
                                .background(if (isDark) BankSurface.copy(alpha = 0.90f) else Color.White)
                                .border(
                                    1.dp,
                                    if (isDark) Color.White.copy(alpha = 0.16f) else Color(0xFFE2E8F0),
                                    RoundedCornerShape(28.dp)
                                )
                        ) {
                            // 3. EFFECT: FLOW FILL Liquid Wave Background
                            FlowFillWaveCanvas(
                                fillProgress = formProgress,
                                isDark = isDark,
                                modifier = Modifier.matchParentSize()
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    text = "Lengkapi Data Diri",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) Color.White else Color(0xFF0F172A)
                                )
                                Text(
                                    text = "Kami akan mengirimkan 6 digit OTP verifikasi ke email aktif Anda.",
                                    fontSize = 12.sp,
                                    color = if (isDark) Dim else Color(0xFF64748B),
                                    textAlign = TextAlign.Center
                                )

                                Spacer(Modifier.height(4.dp))

                                // 1. EFFECT: FLOATING LABEL Inputs
                                FloatingLabelInput(
                                    label = "Nama Lengkap",
                                    value = fullName,
                                    onValueChange = { fullName = it },
                                    icon = "👤",
                                    isDark = isDark,
                                    testTag = "input_signup_fullname"
                                )

                                FloatingLabelInput(
                                    label = "Alamat Email",
                                    value = email,
                                    onValueChange = { email = it },
                                    icon = "✉️",
                                    keyboardType = KeyboardType.Email,
                                    isDark = isDark,
                                    testTag = "input_signup_email"
                                )

                                FloatingLabelInput(
                                    label = "Kata Sandi",
                                    value = password,
                                    onValueChange = { password = it },
                                    icon = "🔒",
                                    isPassword = true,
                                    passwordVisible = passwordVisible,
                                    onTogglePasswordVisibility = { passwordVisible = !passwordVisible },
                                    isDark = isDark,
                                    testTag = "input_signup_password"
                                )

                                Spacer(Modifier.height(8.dp))

                                // 4. EFFECT: LOAD & SUCCESS Button
                                val canProceed = nameValid && emailValid && passwordValid
                                LoadAndSuccessButton(
                                    text = "Daftar & Kirim OTP ➔",
                                    enabled = canProceed,
                                    isLoading = isSubmittingInfo,
                                    onClick = {
                                        focusManager.clearFocus()
                                        isSubmittingInfo = true
                                        coroutineScope.launch {
                                            delay(700) // Simulated load
                                            isSubmittingInfo = false
                                            dispatchEmailOtp()
                                            currentStep = 2 // Push slide to OTP step
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    2 -> {
                        // ==========================================
                        // STEP 2: Email OTP Verification Screen
                        // ==========================================
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(
                                    14.dp,
                                    RoundedCornerShape(28.dp),
                                    spotColor = Mint.copy(alpha = 0.35f)
                                )
                                .clip(RoundedCornerShape(28.dp))
                                .background(if (isDark) BankSurface.copy(alpha = 0.90f) else Color.White)
                                .border(
                                    1.dp,
                                    if (isDark) Color.White.copy(alpha = 0.16f) else Color(0xFFE2E8F0),
                                    RoundedCornerShape(28.dp)
                                )
                                .padding(24.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(Mint.copy(alpha = 0.20f))
                                        .border(1.5.dp, Mint, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("📬", fontSize = 30.sp)
                                }

                                Text(
                                    text = "Verifikasi Kode OTP",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) Color.White else Color(0xFF0F172A)
                                )

                                Text(
                                    text = "Masukkan 6 digit kode yang telah dikirimkan ke:\n${email.trim()}",
                                    fontSize = 13.sp,
                                    color = if (isDark) Dim else Color(0xFF64748B),
                                    textAlign = TextAlign.Center
                                )

                                Spacer(Modifier.height(8.dp))

                                // 6. EFFECT: BOX BOUNCE 6-Digit OTP Inputs
                                BoxBounceOtpGroup(
                                    digits = otpDigits,
                                    onDigitsChange = { newDigits ->
                                        otpDigits = newDigits
                                        otpError = false
                                        // Auto-submit when all 6 filled
                                        if (newDigits.none { it.isEmpty() }) {
                                            val entered = newDigits.joinToString("")
                                            if (entered == generatedOtp) {
                                                isVerifyingOtp = true
                                                coroutineScope.launch {
                                                    delay(600)
                                                    isVerifyingOtp = false
                                                    currentStep = 3 // Check draw celebration!
                                                }
                                            } else {
                                                otpError = true
                                                onGooseyNotify(
                                                    GooseyNotification(
                                                        title = "Kode OTP Salah",
                                                        message = "Kode yang Anda masukkan tidak cocok, silakan periksa kembali.",
                                                        iconEmoji = "⚠️",
                                                        accentColor = Coral
                                                    )
                                                )
                                            }
                                        }
                                    },
                                    isError = otpError,
                                    isDark = isDark
                                )

                                if (otpError) {
                                    Text(
                                        text = "Kode OTP tidak valid! Silakan periksa kembali.",
                                        color = Coral,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(Modifier.height(10.dp))

                                // Resend OTP timer
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    if (resendCooldown > 0) {
                                        Text(
                                            text = "Kirim ulang kode dalam $resendCooldown detik",
                                            fontSize = 12.sp,
                                            color = if (isDark) Dim else Color(0xFF64748B)
                                        )
                                    } else {
                                        Text(
                                            text = "Tidak menerima kode? ",
                                            fontSize = 12.sp,
                                            color = if (isDark) Dim else Color(0xFF64748B)
                                        )
                                        Text(
                                            text = "Kirim Ulang",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Mint,
                                            modifier = Modifier
                                                .clickable { dispatchEmailOtp() }
                                                .testTag("btn_resend_otp")
                                        )
                                    }
                                }

                                Spacer(Modifier.height(6.dp))

                                // Manual verification button
                                val otpFilled = otpDigits.none { it.isEmpty() }
                                LoadAndSuccessButton(
                                    text = "Verifikasi Sekarang ✓",
                                    enabled = otpFilled,
                                    isLoading = isVerifyingOtp,
                                    onClick = {
                                        val entered = otpDigits.joinToString("")
                                        if (entered == generatedOtp) {
                                            isVerifyingOtp = true
                                            coroutineScope.launch {
                                                delay(500)
                                                isVerifyingOtp = false
                                                currentStep = 3
                                            }
                                        } else {
                                            otpError = true
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    3 -> {
                        // ==========================================
                        // STEP 3: 7. EFFECT: CHECK DRAW Celebration
                        // ==========================================
                        CheckDrawCelebrationCard(
                            fullName = fullName,
                            email = email,
                            isDark = isDark,
                            onFinish = {
                                // Register in ViewModel and enter app
                                vm.signUpWithEmail(email.trim(), password)
                                onGooseyNotify(
                                    GooseyNotification(
                                        title = "Akun Berhasil Dibuat",
                                        message = "Selamat datang di DRACK Wallet, $fullName!",
                                        iconEmoji = "🎉",
                                        accentColor = Mint
                                    )
                                )
                                onSuccessSignUp()
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * 1. EFFECT: Floating Label Input Field
 */
@Composable
fun FloatingLabelInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    icon: String,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePasswordVisibility: (() -> Unit)? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    isDark: Boolean = true,
    testTag: String = ""
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isFloating = isFocused || value.isNotEmpty()

    val labelOffsetY by animateDpAsState(
        targetValue = if (isFloating) (-20).dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "labelOffsetY"
    )

    val labelFontSize by animateFloatAsState(
        targetValue = if (isFloating) 10f else 13.5f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "labelFontSize"
    )

    val labelColor by animateColorAsState(
        targetValue = if (isFocused) (if (isDark) Sky else Color(0xFF0284C7)) else (if (isDark) Dim else Color(0xFF64748B)),
        label = "labelColor"
    )

    val borderColor by animateColorAsState(
        targetValue = if (isFocused) (if (isDark) Sky else Color(0xFF0284C7)) else (if (isDark) Color.White.copy(alpha = 0.20f) else Color(0xFFCBD5E1)),
        label = "borderColor"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (isDark) Color(0xFF081A33).copy(alpha = 0.7f) else Color(0xFFF8FAFC))
            .border(1.5.dp, borderColor, RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(icon, fontSize = 16.sp, modifier = Modifier.padding(end = 12.dp))

            Box(modifier = Modifier.weight(1f)) {
                // Floating Label Text
                Text(
                    text = label,
                    fontSize = labelFontSize.sp,
                    color = labelColor,
                    fontWeight = if (isFloating) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.offset(y = labelOffsetY)
                )

                // Actual Text Input
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (isFloating) 14.dp else 0.dp)
                        .testTag(testTag),
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDark) Color.White else Color(0xFF0F172A)
                    ),
                    visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = keyboardType,
                        imeAction = ImeAction.Next
                    ),
                    interactionSource = interactionSource,
                    cursorBrush = SolidColor(if (isDark) Sky else Color(0xFF0284C7))
                )
            }

            if (isPassword && onTogglePasswordVisibility != null) {
                IconButton(
                    onClick = onTogglePasswordVisibility,
                    modifier = Modifier.size(36.dp)
                ) {
                    Text(if (passwordVisible) "👁️" else "🙈", fontSize = 15.sp)
                }
            }
        }
    }
}

/**
 * 2. EFFECT: Zigzag Step Indicator
 */
@Composable
fun ZigzagStepIndicator(
    currentStep: Int,
    modifier: Modifier = Modifier
) {
    val steps = listOf("Data Diri", "Verifikasi OTP", "Selesai")
    val isDark = LocalIsDark.current

    // Infinite pulsing wave animation for zigzag
    val infiniteTransition = rememberInfiniteTransition(label = "zigzagTransition")
    val waveOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "zigzagPulse"
    )

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            contentAlignment = Alignment.Center
        ) {
            // Draw Zigzag line between the step circles
            Canvas(modifier = Modifier.fillMaxWidth().height(24.dp)) {
                val totalWidth = size.width
                val startX = totalWidth * 0.18f
                val endX = totalWidth * 0.82f
                val midY = size.height / 2f
                val segments = 16
                val stepX = (endX - startX) / segments

                val path = Path().apply {
                    moveTo(startX, midY)
                    for (i in 1..segments) {
                        val x = startX + i * stepX
                        val y = if (i % 2 == 1) midY - 6.dp.toPx() else midY + 6.dp.toPx()
                        lineTo(x, y)
                    }
                }

                // Background track
                drawPath(
                    path = path,
                    color = if (isDark) Color.White.copy(alpha = 0.15f) else Color(0xFFCBD5E1),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )

                // Active glowing pulse line
                val activeRatio = when (currentStep) {
                    1 -> 0.45f
                    2 -> 0.85f
                    else -> 1.0f
                }

                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(
                        colors = listOf(BankBlue, Mint, Sky),
                        startX = startX,
                        endX = startX + (endX - startX) * activeRatio
                    ),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Step Nodes (1, 2, 3)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                steps.forEachIndexed { index, _ ->
                    val stepNum = index + 1
                    val isPassed = currentStep > stepNum
                    val isCurrent = currentStep == stepNum

                    val nodeScale by animateFloatAsState(
                        targetValue = if (isCurrent) 1.18f else 1.0f,
                        animationSpec = spring(dampingRatio = 0.55f),
                        label = "nodeScale"
                    )

                    Box(
                        modifier = Modifier
                            .scale(nodeScale)
                            .size(34.dp)
                            .shadow(
                                if (isCurrent) 8.dp else 2.dp,
                                CircleShape,
                                spotColor = if (isPassed || isCurrent) Mint else Color.Transparent
                            )
                            .clip(CircleShape)
                            .background(
                                when {
                                    isPassed -> Mint
                                    isCurrent -> BankBlue
                                    else -> if (isDark) Color(0xFF102747) else Color(0xFFE2E8F0)
                                }
                            )
                            .border(
                                1.5.dp,
                                if (isCurrent) Color.White else Color.Transparent,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isPassed) {
                            Text("✓", color = Color(0xFF041B36), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        } else {
                            Text(
                                text = "$stepNum",
                                color = if (isCurrent) Color.White else (if (isDark) Dim else Color(0xFF64748B)),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }

        // Labels
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            steps.forEachIndexed { index, title ->
                val isCurrent = currentStep == index + 1
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                    color = if (isCurrent) (if (isDark) Sky else BankBlue) else (if (isDark) Dim else Color(0xFF64748B)),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * 3. EFFECT: Flow Fill Liquid Wave Canvas
 */
@Composable
fun FlowFillWaveCanvas(
    fillProgress: Float,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val animatedFill by animateFloatAsState(
        targetValue = fillProgress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMediumLow),
        label = "animatedFlowFill"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "flowWaveTransition")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    Canvas(modifier = modifier) {
        if (animatedFill <= 0.02f) return@Canvas

        val w = size.width
        val h = size.height
        val waterLevel = h * (1f - animatedFill * 0.28f) // Fills subtly up to 28% from bottom
        val waveAmplitude = 8.dp.toPx()

        val wavePath = Path().apply {
            moveTo(0f, h)
            lineTo(0f, waterLevel)

            var x = 0f
            while (x <= w) {
                val y = waterLevel + sin((x / w * 2.5f * PI + wavePhase).toDouble()).toFloat() * waveAmplitude
                lineTo(x, y)
                x += 10f
            }

            lineTo(w, h)
            close()
        }

        drawPath(
            path = wavePath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    (if (isDark) BankBlue else Color(0xFF38BDF8)).copy(alpha = 0.16f),
                    (if (isDark) Mint else Color(0xFF10B981)).copy(alpha = 0.24f)
                ),
                startY = waterLevel,
                endY = h
            )
        )
    }
}

/**
 * 4. EFFECT: Load & Success Button
 */
@Composable
fun LoadAndSuccessButton(
    text: String,
    enabled: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "loadSpin")
    val spinnerAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing)
        ),
        label = "spinAngle"
    )

    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier
            .height(52.dp)
            .shadow(
                if (enabled) 10.dp else 0.dp,
                RoundedCornerShape(18.dp),
                spotColor = BankBlue
            ),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = BankBlue,
            contentColor = BankOnPrimary,
            disabledContainerColor = BankBlue.copy(alpha = 0.35f),
            disabledContentColor = Color.White.copy(alpha = 0.5f)
        )
    ) {
        if (isLoading) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Canvas(modifier = Modifier.size(20.dp)) {
                    drawArc(
                        color = Color.White,
                        startAngle = spinnerAngle,
                        sweepAngle = 260f,
                        useCenter = false,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Text("Memproses...", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        } else {
            Text(
                text = text,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}

/**
 * 6. EFFECT: Box Bounce 6-Box OTP Input Group
 */
@Composable
fun BoxBounceOtpGroup(
    digits: List<String>,
    onDigitsChange: (List<String>) -> Unit,
    isError: Boolean,
    isDark: Boolean
) {
    val focusRequesters = remember { List(6) { FocusRequester() } }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        digits.forEachIndexed { index, digit ->
            val hasValue = digit.isNotEmpty()

            // Bounce scale overshoot on digit entry
            val boxScale by animateFloatAsState(
                targetValue = if (hasValue) 1.0f else 0.96f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
                label = "boxBounce_$index"
            )

            Box(
                modifier = Modifier
                    .scale(boxScale)
                    .size(46.dp)
                    .shadow(
                        if (hasValue) 6.dp else 2.dp,
                        RoundedCornerShape(14.dp),
                        spotColor = if (isError) Coral else Mint
                    )
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        when {
                            isError -> Coral.copy(alpha = 0.15f)
                            hasValue -> Mint.copy(alpha = 0.18f)
                            else -> if (isDark) Color(0xFF091C36) else Color(0xFFF1F5F9)
                        }
                    )
                    .border(
                        width = if (hasValue) 2.dp else 1.dp,
                        color = when {
                            isError -> Coral
                            hasValue -> Mint
                            else -> if (isDark) Color.White.copy(alpha = 0.25f) else Color(0xFFCBD5E1)
                        },
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                BasicTextField(
                    value = digit,
                    onValueChange = { input ->
                        if (input.length <= 1 && input.all { it.isDigit() }) {
                            val newList = digits.toMutableList()
                            newList[index] = input
                            onDigitsChange(newList)

                            if (input.isNotEmpty() && index < 5) {
                                focusRequesters[index + 1].requestFocus()
                            }
                        } else if (input.isEmpty()) {
                            val newList = digits.toMutableList()
                            newList[index] = ""
                            onDigitsChange(newList)
                        }
                    },
                    modifier = Modifier
                        .focusRequester(focusRequesters[index])
                        .testTag("otp_box_$index"),
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isDark) Color.White else Color(0xFF0F172A),
                        textAlign = TextAlign.Center
                    ),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = if (index == 5) ImeAction.Done else ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = {
                            if (index < 5) focusRequesters[index + 1].requestFocus()
                        }
                    )
                )
            }
        }
    }
}

/**
 * 7. EFFECT: Check Draw Animated Celebration Card
 */
@Composable
fun CheckDrawCelebrationCard(
    fullName: String,
    email: String,
    isDark: Boolean,
    onFinish: () -> Unit
) {
    // Checkmark draw animation fraction (0f to 1f)
    val checkProgress = remember { Animatable(0f) }
    val cardScale = remember { Animatable(0.85f) }

    LaunchedEffect(Unit) {
        cardScale.animateTo(1.0f, spring(dampingRatio = 0.60f, stiffness = Spring.StiffnessMediumLow))
        delay(150)
        checkProgress.animateTo(1.0f, tween(durationMillis = 650, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .scale(cardScale.value)
            .shadow(16.dp, RoundedCornerShape(28.dp), spotColor = Mint)
            .clip(RoundedCornerShape(28.dp))
            .background(if (isDark) BankSurface else Color.White)
            .border(2.dp, Mint.copy(alpha = 0.8f), RoundedCornerShape(28.dp))
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Dynamic Drawn Checkmark Circle
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(Mint.copy(alpha = 0.20f))
                    .border(2.dp, Mint, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(54.dp)) {
                    val p = checkProgress.value
                    if (p > 0f) {
                        val path = Path().apply {
                            val startX = size.width * 0.20f
                            val startY = size.height * 0.52f
                            val midX = size.width * 0.44f
                            val midY = size.height * 0.74f
                            val endX = size.width * 0.82f
                            val endY = size.height * 0.28f

                            moveTo(startX, startY)
                            if (p <= 0.45f) {
                                val t = p / 0.45f
                                lineTo(startX + (midX - startX) * t, startY + (midY - startY) * t)
                            } else {
                                lineTo(midX, midY)
                                val t = (p - 0.45f) / 0.55f
                                lineTo(midX + (endX - midX) * t, midY + (endY - midY) * t)
                            }
                        }

                        drawPath(
                            path = path,
                            color = Mint,
                            style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
            }

            Text(
                text = "Verifikasi Berhasil! 🎉",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDark) Color.White else Color(0xFF0F172A)
            )

            Text(
                text = "Email $email telah berhasil diverifikasi.\nAkun DRACK Wallet Anda sudah aktif dan siap digunakan!",
                fontSize = 13.sp,
                color = if (isDark) Dim else Color(0xFF64748B),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = onFinish,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Mint,
                    contentColor = Color(0xFF041B36)
                )
            ) {
                Text("Mulai Kelola Keuangan ➔", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}
