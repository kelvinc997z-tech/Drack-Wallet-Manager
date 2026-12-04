package com.example.moneymanager

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Kemiringan HP dari sensor gravitasi (atau akselerometer bila tidak ada), dinormalisasi ke
 * rentang -1..1 relatif terhadap posisi awal saat layar dibuka. Sensor hanya terdaftar selama
 * layar dalam keadaan RESUMED (hemat baterai) dan tidak dipakai bila [enabled] false.
 */
@Composable
fun rememberDeviceTilt(enabled: Boolean): State<Offset> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val tilt = remember { mutableStateOf(Offset.Zero) }

    DisposableEffect(enabled, lifecycleOwner) {
        if (!enabled) {
            tilt.value = Offset.Zero
            return@DisposableEffect onDispose { }
        }
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sm == null || sensor == null) return@DisposableEffect onDispose { }

        var baseX = Float.NaN
        var baseY = Float.NaN
        var fx = 0f
        var fy = 0f
        fun safeRegister(l: SensorEventListener) {
            try { sm.registerListener(l, sensor, SensorManager.SENSOR_DELAY_UI) } catch (_: Throwable) { }
        }
        fun safeUnregister(l: SensorEventListener) {
            try { sm.unregisterListener(l) } catch (_: Throwable) { }
        }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                if (e.values.size < 2) return
                val gx = e.values[0] / SensorManager.GRAVITY_EARTH
                val gy = e.values[1] / SensorManager.GRAVITY_EARTH
                if (baseX.isNaN()) { baseX = gx; baseY = gy }
                // Patokan perlahan mengikuti posisi pegangan baru (kartu kembali datar bila HP diam lama)
                baseX += (gx - baseX) * 0.004f
                baseY += (gy - baseY) * 0.004f
                // Low-pass agar gerakan halus, lalu batasi
                fx += ((-(gx - baseX) / 0.35f).coerceIn(-1f, 1f) - fx) * 0.18f
                fy += (((gy - baseY) / 0.35f).coerceIn(-1f, 1f) - fy) * 0.18f
                tilt.value = Offset(fx, fy)
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) = Unit
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    baseX = Float.NaN
                    safeRegister(listener)
                }
                Lifecycle.Event.ON_PAUSE -> safeUnregister(listener)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            safeRegister(listener)
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            safeUnregister(listener)
        }
    }
    return tilt
}

/** Kemiringan kartu Tilt & Parallax terdekat (-1..1), dipakai oleh [parallax]. */
val LocalTilt = staticCompositionLocalOf<State<Offset>> { mutableStateOf(Offset.Zero) }

/**
 * Menggeser elemen sesuai kemiringan kartu induknya. [depth] positif = terasa lebih dekat ke mata
 * (bergerak searah kemiringan), negatif = lebih jauh. Dibaca di fase gambar → tanpa recomposition.
 */
fun Modifier.parallax(depth: Dp): Modifier = composed {
    val tilt = LocalTilt.current
    graphicsLayer {
        val px = depth.toPx()
        translationX = tilt.value.x * px
        translationY = tilt.value.y * px
    }
}

/**
 * Kartu 3D "Tilt & Parallax":
 * - Miring mengikuti kemiringan HP ([gyro]) dan titik sentuh jari.
 * - Kilau cahaya bergerak berlawanan arah kemiringan, seperti pantulan pada kartu fisik.
 * - Isi kartu bisa diberi kedalaman dengan [parallax].
 * Sentuhan hanya diamati (tidak dikonsumsi), jadi tombol di dalam kartu tetap bisa diketuk.
 */
@Composable
fun TiltParallaxCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    background: Brush,
    glowColor: Color = BankBlue,
    maxTiltDegrees: Float = 10f,
    gyro: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val reduceMotion = rememberReduceMotion() || SafeMode.enabled
    val deviceState = rememberDeviceTilt(enabled = gyro && !reduceMotion)
    var touch by remember { mutableStateOf<Offset?>(null) }
    val anim = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            anim.snapTo(Offset.Zero)
            return@LaunchedEffect
        }
        // Satu coroutine yang mengikuti target terbaru (sentuhan > kemiringan HP)
        snapshotFlow { touch ?: deviceState.value }.collectLatest { target ->
            anim.animateTo(target, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow))
        }
    }
    val tiltState = remember { derivedStateOf { anim.value } }

    CompositionLocalProvider(LocalTilt provides tiltState) {
        Box(
            modifier = modifier
                .graphicsLayer {
                    val t = tiltState.value
                    rotationY = t.x * maxTiltDegrees
                    rotationX = -t.y * maxTiltDegrees
                    cameraDistance = 14f * density
                }
                .shadow(18.dp, shape, ambientColor = glowColor.copy(alpha = 0.35f), spotColor = glowColor.copy(alpha = 0.55f))
                .clip(shape)
                .background(background)
                // Liquid Glass & Thumbelina: tepi berkilau, terang di kiri atas dan redup di kanan bawah
                .then(if (ThemeState.theme?.fx == "liquid" || ThemeState.theme?.fx == "flowers") Modifier.border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.6f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.28f))), shape) else Modifier)
                .pointerInput(reduceMotion) {
                    if (reduceMotion) return@pointerInput
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Final)
                            val change = event.changes.firstOrNull() ?: continue
                            touch = if (change.pressed) {
                                Offset(
                                    ((change.position.x / size.width) - 0.5f) * 2f,
                                    ((change.position.y / size.height) - 0.5f) * 2f
                                ).let { Offset(it.x.coerceIn(-1f, 1f), it.y.coerceIn(-1f, 1f)) }
                            } else null
                        }
                    }
                }
                .drawWithContent {
                    drawContent()
                    // RadialGradient dengan jari-jari 0 membuat Android crash — lewati bila belum berukuran
                    if (size.minDimension < 1f) return@drawWithContent
                    // Kilau cahaya yang bergerak
                    val t = tiltState.value
                    val center = Offset(size.width * (0.5f - t.x * 0.45f), size.height * (0.3f - t.y * 0.45f))
                    drawRect(
                        Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                            center = center,
                            radius = size.maxDimension * 0.55f
                        )
                    )
                }
                .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
                .testTag("tilt_parallax_card"),
            content = content
        )
    }
}

/**
 * Efek miring halus ke arah titik sentuh untuk kartu biasa.
 * Batal otomatis begitu jari bergerak melewati batas geser (scroll), dan tidak mengonsumsi
 * sentuhan, sehingga klik dan scroll di dalam kartu tetap normal.
 */
fun Modifier.touchTilt(maxDegrees: Float = 4f): Modifier = composed {
    val reduceMotion = rememberReduceMotion() || SafeMode.enabled
    if (reduceMotion) return@composed this
    val scope = rememberCoroutineScope()
    val slop = LocalViewConfiguration.current.touchSlop
    val anim = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val springSpec = remember { spring<Offset>(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium) }

    this
        .pointerInput(Unit) {
            awaitPointerEventScope {
                var down: Offset? = null
                var cancelled = false
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Final)
                    val change = event.changes.firstOrNull() ?: continue
                    if (change.pressed) {
                        val pos = change.position
                        if (down == null) { down = pos; cancelled = false }
                        if (!cancelled && hypot(pos.x - down!!.x, pos.y - down!!.y) > slop) cancelled = true
                        val target = if (cancelled) Offset.Zero else Offset(
                            ((pos.x / size.width) - 0.5f).coerceIn(-0.5f, 0.5f) * 2f,
                            ((pos.y / size.height) - 0.5f).coerceIn(-0.5f, 0.5f) * 2f
                        )
                        scope.launch { anim.animateTo(target, springSpec) }
                    } else {
                        down = null
                        scope.launch { anim.animateTo(Offset.Zero, springSpec) }
                    }
                }
            }
        }
        .graphicsLayer {
            val t = anim.value
            // Bagian yang ditekan sedikit "tenggelam": sisi yang disentuh menjauh dari mata
            rotationY = -t.x * maxDegrees
            rotationX = t.y * maxDegrees
            cameraDistance = 16f * density
            val press = (abs(t.x) + abs(t.y)).coerceAtMost(1f)
            val s = 1f - 0.012f * press
            scaleX = s
            scaleY = s
        }
}

/** Tombol aksi bergaya kaca untuk dipakai di atas kartu bergradien. */
@Composable
fun GlassActionButton(
    icon: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "",
    ink: Color = Color.White
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .pressScale(targetScale = 0.92f) { onClick() }
            .testTag(testTag)
    ) {
        val fl = ThemeState.theme?.takeIf { it.fx == "flowers" }
        Box(
            Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(fl?.let { if (it.dark) it.card else it.cta } ?: ink.copy(alpha = 0.18f))
                .border(1.dp, if (fl != null) Color.White.copy(alpha = if (fl.dark) 0.3f else 1f) else ink.copy(alpha = 0.28f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            AppIcon(icon, tint = ink, size = 22.dp)
        }
        Text(label, color = ink, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** Lingkaran dekoratif seperti koin mengilap, untuk lapisan belakang kartu. */
@Composable
fun BoxScope.TiltCoinDecoration() {
    Box(
        Modifier
            .align(Alignment.TopEnd)
            .offset(x = 24.dp, y = (-30).dp)
            .parallax((-10).dp)
            .size(130.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.04f))
                )
            )
    )
}
