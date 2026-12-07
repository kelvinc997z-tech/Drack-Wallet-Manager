package com.example.moneymanager

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.StrokeCap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.sin

const val NATURE_DAY_ID = "alam"
const val NATURE_NIGHT_ID = "alammalam"

/**
 * Tema "Alam Live": langit, matahari/bulan, awan, hujan, salju, kabut, dan petir mengikuti jam perangkat
 * serta cuaca saat ini (Open-Meteo, tanpa kunci API; lokasi kasar bila diizinkan, selain itu Jakarta).
 */
object NatureWeather {
    /** Kode cuaca WMO; -1 = belum diketahui. */
    var code by mutableIntStateOf(-1)
    var cloud by mutableIntStateOf(0)
    var tempC by mutableIntStateOf(Int.MIN_VALUE)
    /** is_day dari server: 1/0, -1 = belum diketahui. */
    private var serverDay by mutableIntStateOf(-1)
    private var fetchedAt by mutableLongStateOf(0L)
    /** Pemicu hitung ulang jam (menit). */
    var minuteTick by mutableLongStateOf(System.currentTimeMillis() / 60000)

    private fun hourFraction(): Float {
        val c = Calendar.getInstance()
        return c.get(Calendar.HOUR_OF_DAY) + c.get(Calendar.MINUTE) / 60f
    }

    /** Hanya untuk tes/pratinjau: paksa jam (0-24). */
    var debugHour: Float? = null

    val hour: Float get() { minuteTick; return debugHour ?: hourFraction() }

    /** Malam bila server bilang begitu (data < 3 jam), selain itu dari jam. */
    val night: Boolean get() {
        minuteTick
        debugHour?.let { return it < 5.75f || it >= 18.25f }
        val fresh = fetchedAt > 0 && System.currentTimeMillis() - fetchedAt < 3 * 3600_000L
        if (fresh && serverDay >= 0) return serverDay == 0
        val h = hourFraction()
        return h < 5.75f || h >= 18.25f
    }

    fun tick() { minuteTick = System.currentTimeMillis() / 60000 }

    @SuppressLint("MissingPermission")
    private fun location(context: Context): Pair<Double, Double> {
        val granted = context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (granted) runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val loc = lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }
            if (loc != null) return loc.latitude to loc.longitude
        }
        return -6.2 to 106.8 // Jakarta
    }

    suspend fun refresh(context: Context) {
        val (lat, lon) = location(context)
        val body = withContext(Dispatchers.IO) {
            runCatching {
                val u = URL("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code,is_day,cloud_cover&timezone=auto")
                val c = u.openConnection() as HttpURLConnection
                c.connectTimeout = 8000; c.readTimeout = 8000
                try { c.inputStream.bufferedReader().readText() } finally { c.disconnect() }
            }.getOrNull()
        } ?: return
        runCatching {
            val cur = JSONObject(body).getJSONObject("current")
            code = cur.getInt("weather_code")
            cloud = cur.optInt("cloud_cover", 0)
            tempC = Math.round(cur.optDouble("temperature_2m", Double.NaN)).toInt()
            serverDay = cur.optInt("is_day", -1)
            fetchedAt = System.currentTimeMillis()
        }
        tick()
    }

    fun isRain(c: Int = code) = c in 51..67 || c in 80..82 || c in 95..99
    fun isSnow(c: Int = code) = c in 71..77 || c in 85..86
    fun isFog(c: Int = code) = c == 45 || c == 48
    fun isStorm(c: Int = code) = c in 95..99
    /** 0 cerah … 1 mendung pekat. */
    val overcast: Float get() = when {
        code < 0 -> cloud / 140f
        isRain() || isSnow() -> 0.85f
        isFog() -> 0.6f
        code == 3 -> 0.7f
        else -> (cloud / 130f).coerceIn(0f, 0.6f)
    }

    fun label(): String {
        val d = when {
            code < 0 -> return ""
            code == 0 -> "Cerah"
            code in 1..2 -> "Cerah berawan"
            code == 3 -> "Mendung"
            isFog() -> "Berkabut"
            isStorm() -> "Badai petir"
            isRain() -> "Hujan"
            isSnow() -> "Salju"
            else -> "Berawan"
        }
        return if (tempC != Int.MIN_VALUE) "$d · $tempC°C" else d
    }
}

private val skyKeys = listOf(
    0f to (Color(0xFF060C22) to Color(0xFF1A2A55)),
    5f to (Color(0xFF0B1636) to Color(0xFF2A3B73)),
    6.25f to (Color(0xFF3D4F8F) to Color(0xFFF2A07B)),
    8f to (Color(0xFF4A93DD) to Color(0xFFBCE3F7)),
    12f to (Color(0xFF3A86DA) to Color(0xFFA5D8F6)),
    16f to (Color(0xFF4A92DD) to Color(0xFFB9E0F6)),
    17.75f to (Color(0xFF4B4E9E) to Color(0xFFF59A5B)),
    19f to (Color(0xFF111A3C) to Color(0xFF3A3C78)),
    20.5f to (Color(0xFF060C22) to Color(0xFF1A2A55)),
    24f to (Color(0xFF060C22) to Color(0xFF1A2A55))
)

private fun skyAt(h: Float): Pair<Color, Color> {
    val i = skyKeys.indexOfLast { it.first <= h }.coerceIn(0, skyKeys.size - 2)
    val (h0, c0) = skyKeys[i]; val (h1, c1) = skyKeys[i + 1]
    val f = ((h - h0) / (h1 - h0)).coerceIn(0f, 1f)
    return lerp(c0.first, c1.first, f) to lerp(c0.second, c1.second, f)
}

private fun rnd(i: Int, k: Int): Float {
    var x = i * 7919 + k * 104729
    x = x xor (x shl 13); x = x xor (x ushr 17); x = x xor (x shl 5)
    return ((x and 0xFFFF) / 65535f)
}

/** Lanskap alam hidup sebagai latar penuh layar. */
@Composable
fun NatureBackdrop(modifier: Modifier = Modifier) {
    val tr = rememberInfiniteTransition(label = "nature")
    val t by tr.animateFloat(0f, 120f, infiniteRepeatable(tween(120_000, easing = LinearEasing), RepeatMode.Restart), label = "t")
    val hour = NatureWeather.hour
    val night = NatureWeather.night
    val over = NatureWeather.overcast
    val rain = NatureWeather.isRain(); val snow = NatureWeather.isSnow(); val fog = NatureWeather.isFog(); val storm = NatureWeather.isStorm()
    Canvas(modifier) {
        val w = size.width; val h = size.height
        if (w < 1f) return@Canvas
        val (top0, bot0) = skyAt(hour)
        val gray = if (night) Color(0xFF1B2233) else Color(0xFF8D98A8)
        val top = lerp(top0, gray, over * 0.65f); val bot = lerp(bot0, lerp(gray, Color.White, if (night) 0f else 0.25f), over * 0.6f)
        drawRect(Brush.verticalGradient(listOf(top, bot), 0f, h * 0.75f))

        // Bintang
        if (night) {
            val vis = (1f - over).coerceIn(0f, 1f)
            for (i in 0 until 70) {
                val tw = 0.5f + 0.5f * sin(t * (0.6f + rnd(i, 3)) + i)
                drawCircle(Color.White.copy(alpha = vis * (0.35f + 0.55f * tw)), 1.2f + rnd(i, 4) * 1.6f, Offset(rnd(i, 1) * w, rnd(i, 2) * h * 0.5f))
            }
        }
        // Matahari / bulan mengikuti jam
        val p = if (night) (((hour - 18f + 24f) % 24f) / 12f).coerceIn(0f, 1f) else ((hour - 6f) / 12f).coerceIn(0f, 1f)
        val cx = w * (0.1f + 0.8f * p); val cy = h * (0.46f - 0.36f * sin(PI.toFloat() * p))
        val vis = (1f - over * 0.85f)
        if (night) {
            drawCircle(Brush.radialGradient(listOf(Color(0xFFDCE6FF).copy(alpha = 0.35f * vis), Color.Transparent), Offset(cx, cy), w * 0.22f), w * 0.22f, Offset(cx, cy))
            drawCircle(Color(0xFFF2F5FF).copy(alpha = vis), w * 0.055f, Offset(cx, cy))
            drawCircle(top.copy(alpha = 0.55f * vis), w * 0.05f, Offset(cx + w * 0.022f, cy - w * 0.008f))
        } else {
            val warm = if (hour < 8f || hour > 16.5f) Color(0xFFFFB067) else Color(0xFFFFF1B0)
            drawCircle(Brush.radialGradient(listOf(warm.copy(alpha = 0.55f * vis), Color.Transparent), Offset(cx, cy), w * 0.45f), w * 0.45f, Offset(cx, cy))
            drawCircle(warm.copy(alpha = vis), w * 0.07f, Offset(cx, cy))
        }

        // Awan melayang
        val clouds = (2 + (over * 7).toInt() + if (NatureWeather.code in 1..3) 1 else 0).coerceAtMost(10)
        val cloudCol = if (night) lerp(Color(0xFF8F9BC0), Color(0xFF3A4258), over) else lerp(Color.White, Color(0xFF9AA3B2), over * 0.8f)
        for (i in 0 until clouds) {
            val sp = 6f + rnd(i, 5) * 10f
            val x = ((rnd(i, 6) + t * sp / 1000f / 1f) % 1.4f - 0.2f) * w
            val y = h * (0.07f + rnd(i, 7) * 0.30f)
            val s = w * (0.12f + rnd(i, 8) * 0.12f)
            val a = (if (night) 0.55f else 0.78f) * (0.5f + 0.5f * (0.4f + over))
            for ((dx, dy, r) in listOf(Triple(0f, 0f, 1f), Triple(0.8f, 0.1f, 0.8f), Triple(-0.8f, 0.15f, 0.7f), Triple(0.3f, -0.45f, 0.75f)))
                drawCircle(cloudCol.copy(alpha = a.coerceIn(0f, 1f)), s * r * 0.55f, Offset(x + dx * s * 0.6f, y + dy * s * 0.4f))
        }

        // Bukit berlapis
        val dayF = if (night) 0.45f else 1f
        val dim = lerp(Color.White, Color(0xFF7F8A99), over * 0.35f)
        fun hill(base: Float, amp: Float, ph: Float, c: Color) {
            val path = Path().apply {
                moveTo(0f, h)
                var x = 0f
                lineTo(0f, h * base)
                while (x <= w + 8f) { lineTo(x, h * base + sin(x / w * 5.2f + ph) * h * amp + sin(x / w * 11f + ph * 2f) * h * amp * 0.25f); x += 8f }
                lineTo(w, h); close()
            }
            drawPath(path, c)
        }
        fun tint(c: Color) = lerp(Color.Black, c, dayF).let { lerp(it, dim, 0f) }
        hill(0.66f, 0.022f, 0.5f, tint(Color(0xFF6FA58C)).copy(alpha = 0.9f))
        hill(0.73f, 0.026f, 2.1f, tint(Color(0xFF4E9168)))
        hill(0.81f, 0.02f, 4.0f, tint(Color(0xFF2F7549)))
        // Pohon cemara di bukit depan
        for (i in 0 until 9) {
            val x = w * (0.04f + i * 0.115f + rnd(i, 9) * 0.04f)
            val base = h * (0.81f + sin(x / w * 5.2f + 4.0f) * 0.02f + sin(x / w * 11f + 8f) * 0.005f) + 6f
            val s = w * (0.05f + rnd(i, 10) * 0.035f)
            val c = tint(Color(0xFF1F5C38))
            val path = Path().apply { moveTo(x, base - s * 2.4f); lineTo(x - s * 0.6f, base); lineTo(x + s * 0.6f, base); close() }
            drawPath(path, c)
            drawRect(tint(Color(0xFF4A3524)), Offset(x - s * 0.06f, base), Size(s * 0.12f, s * 0.2f))
        }

        // Kabut
        if (fog) for (i in 0 until 4) {
            val y = h * (0.42f + i * 0.13f) + sin(t * 0.3f + i) * 8f
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.White.copy(alpha = if (night) 0.14f else 0.32f), Color.Transparent), y - h * 0.09f, y + h * 0.09f), Offset(0f, y - h * 0.09f), Size(w, h * 0.18f))
        }
        // Hujan
        if (rain) {
            val n = if (storm) 140 else 100
            val col = Color(0xFFCFE3FF).copy(alpha = if (night) 0.4f else 0.5f)
            for (i in 0 until n) {
                val sp = 0.9f + rnd(i, 11)
                val y = ((rnd(i, 12) * h + t * h * sp * 0.9f) % (h * 1.1f)) - h * 0.05f
                val x = (rnd(i, 13) * w + y * 0.18f) % w
                drawLine(col, Offset(x, y), Offset(x - 5f, y + 22f + rnd(i, 14) * 14f), 1.6f, StrokeCap.Round)
            }
        }
        // Salju
        if (snow) for (i in 0 until 80) {
            val sp = 0.12f + rnd(i, 15) * 0.15f
            val y = (rnd(i, 16) * h + t * h * sp) % h
            val x = (rnd(i, 17) * w + sin(t * 0.8f + i) * 14f) % w
            drawCircle(Color.White.copy(alpha = 0.85f), 1.8f + rnd(i, 18) * 2.6f, Offset(x, y))
        }
        // Petir
        if (storm) {
            val ph = (t * 0.45f) % 5f
            if (ph < 0.18f) drawRect(Color.White.copy(alpha = 0.35f * (1f - ph / 0.18f)))
        }
    }
}
