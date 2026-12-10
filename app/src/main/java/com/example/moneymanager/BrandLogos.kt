package com.example.moneymanager

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.pow

/**
 * Logo bank / e-wallet / investasi sebagai lencana monogram netral (warna utama merek + singkatan),
 * bukan gambar logo asli. Disimpan di AccountEntity.icon sebagai kunci pendek (≤16 huruf), mis. "bk:bca".
 * Daftar ini HARUS sama dengan web/src/data/brands.ts (dicek BrandLogosTest).
 */
data class Brand(val key: String, val name: String, val short: String, val bg: Long) {
    /** Teks putih atau hampir hitam, mana yang kontrasnya lebih tinggi terhadap warna latar. */
    val fg: Long get() = if (BrandLogos.whiteBetter(bg)) 0xFFFFFFFF else 0xFF111111
}

private fun B(key: String, name: String, short: String, bg: Long) = Brand(key, name, short, bg)

object BrandLogos {
    val all: List<Brand> = listOf(
    B("bk:bca", "BCA", "BCA", 0xFF005EB8),
    B("bk:bri", "BRI", "BRI", 0xFF00529C),
    B("bk:bni", "BNI", "BNI", 0xFF006883),
    B("bk:mandiri", "Mandiri", "MDR", 0xFF003D79),
    B("bk:bsi", "BSI (Bank Syariah Indonesia)", "BSI", 0xFF00857C),
    B("bk:btn", "BTN", "BTN", 0xFF005BAA),
    B("bk:cimb", "CIMB Niaga", "CIMB", 0xFF990000),
    B("bk:permata", "PermataBank", "PMT", 0xFF00843D),
    B("bk:danamon", "Danamon", "DNM", 0xFFF7941D),
    B("bk:ocbc", "OCBC", "OCBC", 0xFFD0021B),
    B("bk:maybank", "Maybank", "MAY", 0xFFFFC72C),
    B("bk:panin", "Panin Bank", "PNN", 0xFF00529B),
    B("bk:mega", "Bank Mega", "MEGA", 0xFFC2410C),
    B("bk:bjb", "bank bjb", "bjb", 0xFF00599C),
    B("bk:jago", "Bank Jago", "Jago", 0xFFFDB913),
    B("bk:blu", "blu by BCA Digital", "blu", 0xFF0077C8),
    B("bk:seabank", "SeaBank", "SEA", 0xFFEA580C),
    B("bk:jenius", "Jenius", "Jen", 0xFF0074A6),
    B("bk:allo", "Allo Bank", "Allo", 0xFFC8102E),
    B("bk:linebank", "LINE Bank", "LINE", 0xFF06A847),
    B("bk:neo", "Bank Neo Commerce", "neo", 0xFFFFC20E),
    B("bk:bcasyariah", "BCA Syariah", "BCAS", 0xFF00796B),
    B("ew:gopay", "GoPay", "GoPay", 0xFF007799),
    B("ew:ovo", "OVO", "OVO", 0xFF4C3494),
    B("ew:dana", "DANA", "DANA", 0xFF0B6FD0),
    B("ew:shopeepay", "ShopeePay", "SPay", 0xFFD7381A),
    B("ew:linkaja", "LinkAja", "Link", 0xFFD31F26),
    B("ew:isaku", "i.saku", "i.saku", 0xFF1E5BAA),
    B("ew:sakuku", "Sakuku", "Saku", 0xFF0060AF),
    B("ew:flip", "Flip", "Flip", 0xFFFD6542),
    B("iv:bibit", "Bibit", "Bibit", 0xFF00875A),
    B("iv:ajaib", "Ajaib", "Ajaib", 0xFF1F4ED8),
    B("iv:stockbit", "Stockbit", "SB", 0xFF0F7B55),
    B("iv:bareksa", "Bareksa", "BRK", 0xFF0E7C3A),
    B("iv:pluang", "Pluang", "PLG", 0xFF2B59C3),
    B("iv:ipot", "IPOT (Indo Premier)", "IPOT", 0xFFC8102E),
    B("iv:mirae", "Mirae Asset (HOTS)", "MAS", 0xFFF37321),
    B("iv:pintu", "Pintu", "Pintu", 0xFF0A5CD6),
    B("iv:indodax", "Indodax", "IDX", 0xFF1B4F9C),
    B("iv:tokocrypto", "Tokocrypto", "TKO", 0xFF1E3A8A),
    B("iv:reku", "Reku", "Reku", 0xFF05A88A),
    B("iv:pegadaian", "Pegadaian (Emas)", "PGD", 0xFF00843D),
    B("iv:tanamduit", "Tanamduit", "TND", 0xFF1A7F33),
    B("iv:makmur", "Makmur", "MKM", 0xFF0D4A9E),
    )
    private val byKey = all.associateBy { it.key }

    /** Ikon generik investasi (emoji, disimpan apa adanya di kolom icon). */
    val investGlyphs: List<Pair<String, String>> = listOf(
        "📈" to "Saham", "📊" to "Reksa dana", "🪙" to "Emas", "🧾" to "Obligasi / SBN", "💎" to "Kripto", "🔒" to "Deposito"
    )

    fun find(icon: String?): Brand? = icon?.let { byKey[it] }

    /** Logo yang relevan untuk jenis rekening (kartu kredit & tabungan biasanya dari bank). */
    fun forType(type: String): List<Brand> = when (AccountType.from(type)) {
        AccountType.BANK, AccountType.TABUNGAN, AccountType.KARTU_KREDIT -> all.filter { it.key.startsWith("bk:") }
        AccountType.EWALLET -> all.filter { it.key.startsWith("ew:") }
        AccountType.INVESTASI -> all.filter { it.key.startsWith("iv:") }
        AccountType.LAINNYA -> all
        AccountType.TUNAI -> emptyList()
    }

    private fun lum(c: Long): Double {
        fun ch(v: Long): Double { val x = (v and 0xFF) / 255.0; return if (x <= 0.03928) x / 12.92 else ((x + 0.055) / 1.055).pow(2.4) }
        return 0.2126 * ch(c shr 16) + 0.7152 * ch(c shr 8) + 0.0722 * ch(c)
    }
    fun contrast(a: Long, b: Long): Double { val x = lum(a); val y = lum(b); return (maxOf(x, y) + 0.05) / (minOf(x, y) + 0.05) }
    fun whiteBetter(bg: Long) = contrast(bg, 0xFFFFFFFF) >= contrast(bg, 0xFF111111)
}

/** Ikon emoji rekening: pilihan pengguna, atau ikon jenis bila kosong / berupa kunci logo. */
fun accountEmoji(icon: String, type: String): String = if (icon.isBlank() || ':' in icon) AccountType.from(type).icon else icon

/** Satu-satunya cara menampilkan ikon rekening: lencana logo bila ada, selain itu ikon emoji. */
@Composable
fun AccountLogo(account: AccountEntity, size: Dp = 22.dp, tint: Color = Sky, modifier: Modifier = Modifier) =
    AccountLogo(account.icon, account.type, size, tint, modifier)

@Composable
fun AccountLogo(icon: String, type: String, size: Dp = 22.dp, tint: Color = Sky, modifier: Modifier = Modifier) {
    val b = BrandLogos.find(icon)
    if (b == null) AppIcon(accountEmoji(icon, type), modifier, tint, size) else RemoteLogo(b.key, size, modifier, b.name) { BrandBadge(b, size, modifier) }
}

/**
 * Logo resmi merek dari drack.site/api/logo (kunci "bk:bca", "s:AAPL"; daftar tetap di Worker logo.js),
 * disimpan di memori + cacheDir/logos agar widget bisa memakainya tanpa jaringan. Tidak tersedia → null.
 */
/** Baca paling banyak [max] byte. Pengganti InputStream.readNBytes (baru ada di API 33; minSdk aplikasi 24). */
internal fun readAtMost(input: java.io.InputStream, max: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buf = ByteArray(8192)
    while (out.size() < max) {
        val n = input.read(buf, 0, minOf(buf.size, max - out.size()))
        if (n < 0) break
        out.write(buf, 0, n)
    }
    return out.toByteArray()
}

object RemoteLogos {
    private val mem = LruCache<String, Bitmap>(80)
    private val missing = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private fun file(ctx: Context, key: String) = File(ctx.cacheDir, "logos/" + key.replace(Regex("[^A-Za-z0-9.-]"), "_") + ".png")

    /** Dari memori / disk saja (aman untuk widget; tanpa jaringan). */
    fun cached(ctx: Context, key: String): Bitmap? = mem.get(key) ?: file(ctx, key).takeIf { it.length() > 0 }
        ?.let { runCatching { BitmapFactory.decodeFile(it.path) }.getOrNull() }?.also { mem.put(key, it) }

    suspend fun load(ctx: Context, key: String): Bitmap? = cached(ctx, key) ?: if (key in missing) null else withContext(Dispatchers.IO) {
        runCatching {
            val conn = java.net.URL("https://drack.site/api/logo?k=" + java.net.URLEncoder.encode(key, "UTF-8")).openConnection() as java.net.HttpURLConnection
            try {
                conn.connectTimeout = 10_000; conn.readTimeout = 10_000
                if (conn.responseCode != 200) { if (conn.responseCode == 404) missing.add(key); return@runCatching null }
                val bytes = conn.inputStream.use { readAtMost(it, 200_001) }
                if (bytes.size > 200_000) return@runCatching null
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
                file(ctx, key).apply { parentFile?.mkdirs() }.writeBytes(bytes)
                mem.put(key, bmp); bmp
            } finally { conn.disconnect() }
        }.getOrNull()
    }
}

/** Logo resmi (bulat, latar putih) bila tersedia; selama memuat / tidak ada → [fallback]. */
@Composable
fun RemoteLogo(key: String, size: Dp, modifier: Modifier = Modifier, label: String? = null, fallback: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val bmp by produceState(RemoteLogos.cached(ctx, key), key) { if (value == null) value = RemoteLogos.load(ctx, key) }
    val img = bmp
    if (img == null) fallback() else Image(
        img.asImageBitmap(), contentDescription = label, contentScale = ContentScale.Fit,
        modifier = modifier.size(size).clip(CircleShape).background(Color.White).padding(size * 0.07f)
    )
}

@Composable
fun BrandBadge(b: Brand, size: Dp, modifier: Modifier = Modifier) {
    val shape = CircleShape // bulat, sama dengan wadah ikon rekening lainnya
    val k = when (b.short.length) { in 0..2 -> 0.38f; 3 -> 0.30f; 4 -> 0.24f; else -> 0.20f }
    // Ukuran teks mengikuti ukuran lencana, bukan skala huruf sistem, agar singkatan tidak terpotong.
    val fs = (size.value * k / LocalDensity.current.fontScale).sp
    Box(
        modifier.size(size).clip(shape).background(Color(b.bg))
            .border(1.dp, if (LocalIsDark.current) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.06f), shape)
            .semantics { contentDescription = b.name },
        contentAlignment = Alignment.Center
    ) {
        Text(b.short, color = Color(b.fg), fontSize = fs, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false, letterSpacing = (-0.2).sp)
    }
}
