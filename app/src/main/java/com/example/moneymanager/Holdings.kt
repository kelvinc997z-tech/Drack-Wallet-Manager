package com.example.moneymanager

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/** Harga satu aset dari Worker /prices (IDR). */
data class Quote(val price: Double, val change24h: Double?, val currency: String, val native: Double?)

/** Untung/rugi terhadap harga beli rata-rata. */
data class Pnl(val rp: Long, val pct: Double)

/**
 * Pelacak aset kripto / ETF / saham: logika murni. Sama dengan web/src/data/holdings.ts.
 * qty = string desimal kanonik ("0.0025"); nilai = qty × harga live, dibulatkan ke rupiah (HALF_UP).
 */
object Holdings {
    const val PRICES_URL = "https://drack-otp.kelvinc997z.workers.dev/prices"
    const val POLL_MS = 45_000L
    val KINDS = listOf("CRYPTO", "ETF", "STOCK")
    private val QTY = Regex("^[0-9]{1,15}(\\.[0-9]{1,10})?$")
    private val SYMBOL = Regex("^[A-Z0-9^][A-Z0-9.=-]{0,19}$")

    /** "0,0025" / " 1.50 " → "0.0025" / "1.5"; tidak valid atau 0 → null. */
    fun normQty(input: String): String? {
        val s = input.trim().replace(Regex("\\s"), "").replaceFirst(',', '.')
        if (!QTY.matches(s)) return null
        val bd = BigDecimal(s)
        if (bd.signum() <= 0) return null
        return bd.stripTrailingZeros().toPlainString()
    }

    fun normSymbol(s: String): String? = s.trim().uppercase().takeIf { SYMBOL.matches(it) }

    fun priceKey(kind: String, symbol: String) = (if (kind == "CRYPTO") "c:" else "s:") + symbol
    fun priceKey(h: HoldingEntity) = priceKey(h.kind, h.symbol)

    fun value(qty: String, price: Double): Long =
        BigDecimal(qty).multiply(BigDecimal.valueOf(price)).setScale(0, RoundingMode.HALF_UP).toLong()

    fun pnl(qty: String, price: Double, avgCost: Long): Pnl? {
        if (avgCost <= 0) return null
        val cost = BigDecimal(qty).multiply(BigDecimal.valueOf(avgCost)).setScale(0, RoundingMode.HALF_UP).toLong()
        val rp = value(qty, price) - cost
        return Pnl(rp, if (cost > 0) rp.toDouble() / cost * 100 else 0.0)
    }

    fun total(hs: List<HoldingEntity>, q: Map<String, Quote>): Long = hs.sumOf { h -> q[priceKey(h)]?.let { value(h.qty, it.price) } ?: 0L }

    /** Dokumen cloud → entitas; dokumen rusak dibuang (null). */
    fun fromDoc(id: Long, kind: String, symbol: String, qty: String, name: String, avgCost: Long, note: String): HoldingEntity? {
        val k = kind.takeIf { it in KINDS } ?: return null
        val sym = normSymbol(symbol) ?: return null
        val q = normQty(qty) ?: return null
        return HoldingEntity(id = id, kind = k, symbol = sym, name = name.take(60), qty = q, avgCost = avgCost.coerceAtLeast(0), note = note.take(200))
    }

    /** Jawaban Worker → (kunci → harga, waktu); entri rusak dibuang. */
    fun parsePrices(body: String): Pair<Map<String, Quote>, Long> {
        val o = runCatching { JSONObject(body) }.getOrNull() ?: return emptyMap<String, Quote>() to System.currentTimeMillis()
        val ps = o.optJSONObject("prices")
        val out = LinkedHashMap<String, Quote>()
        ps?.keys()?.forEach { k ->
            val v = ps.optJSONObject(k) ?: return@forEach
            val price = v.optDouble("price", Double.NaN)
            if (!Regex("^(c|s|fx):").containsMatchIn(k) || price.isNaN() || price.isInfinite() || price < 0) return@forEach
            fun d(n: String) = if (v.isNull(n)) null else v.optDouble(n, Double.NaN).takeIf { !it.isNaN() && !it.isInfinite() }
            out[k] = Quote(price, d("change24h"), v.optString("currency", "IDR"), d("native"))
        }
        val at = o.optLong("updatedAt", 0L).takeIf { it > 0 } ?: System.currentTimeMillis()
        return out to at
    }

    fun fmtQty(q: String): String {
        val parts = q.split('.')
        val int = parts[0].reversed().chunked(3).joinToString(".").reversed()
        return if (parts.size > 1) "$int,${parts[1]}" else int
    }

    fun fmtPrice(v: Double): String {
        val nf = NumberFormat.getNumberInstance(Locale("id", "ID")).apply { maximumFractionDigits = if (v < 1) 6 else if (v < 1000) 2 else 0 }
        return "Rp " + nf.format(v)
    }

    fun fmtChange(c: Double?): String = if (c == null) "–" else
        (if (c > 0) "+" else if (c < 0) "−" else "") + String.format(Locale.US, "%.2f", kotlin.math.abs(c)).replace('.', ',') + "%"

    fun monogram(symbol: String) = symbol.removePrefix("^").substringBefore('.').take(4)

    val POPULAR: Map<String, List<Pair<String, String>>> = mapOf(
        "CRYPTO" to listOf("BTC" to "Bitcoin", "ETH" to "Ethereum", "SOL" to "Solana", "BNB" to "BNB", "XRP" to "XRP", "USDT" to "Tether", "USDC" to "USD Coin", "DOGE" to "Dogecoin",
            "ADA" to "Cardano", "TRX" to "TRON", "TON" to "Toncoin", "AVAX" to "Avalanche", "DOT" to "Polkadot", "LINK" to "Chainlink", "POL" to "Polygon", "SHIB" to "Shiba Inu",
            "LTC" to "Litecoin", "BCH" to "Bitcoin Cash", "ATOM" to "Cosmos", "NEAR" to "NEAR", "APT" to "Aptos", "ARB" to "Arbitrum", "OP" to "Optimism", "SUI" to "Sui",
            "KAS" to "Kaspa", "PEPE" to "Pepe", "UNI" to "Uniswap", "XLM" to "Stellar", "ETC" to "Ethereum Classic", "FIL" to "Filecoin"),
        "ETF" to listOf("SPY" to "SPDR S&P 500", "VOO" to "Vanguard S&P 500", "QQQ" to "Invesco QQQ", "VTI" to "Vanguard Total Market", "IVV" to "iShares Core S&P 500",
            "GLD" to "SPDR Gold", "SCHD" to "Schwab US Dividend", "VT" to "Vanguard Total World", "ARKK" to "ARK Innovation", "XLK" to "Technology Select"),
        "STOCK" to listOf("BBCA.JK" to "Bank Central Asia", "BBRI.JK" to "Bank Rakyat Indonesia", "BMRI.JK" to "Bank Mandiri", "TLKM.JK" to "Telkom Indonesia", "ASII.JK" to "Astra International",
            "BBNI.JK" to "Bank Negara Indonesia", "GOTO.JK" to "GoTo", "ANTM.JK" to "Aneka Tambang", "AAPL" to "Apple", "NVDA" to "NVIDIA", "MSFT" to "Microsoft",
            "GOOGL" to "Alphabet", "AMZN" to "Amazon", "TSLA" to "Tesla", "META" to "Meta")
    )

    /** Kripto tanpa logo di paket CC0: lencana bulat warna koin + teks (warna latar, teks). */
    val CRYPTO_BADGE: Map<String, Pair<Long, String>> = mapOf(
        "TON" to (0xFF0098EAL to "TON"), "SHIB" to (0xFFE42D04L to "SHIB"), "NEAR" to (0xFF000000L to "Ⓝ"), "APT" to (0xFF06152AL to "APT"),
        "ARB" to (0xFF213147L to "ARB"), "OP" to (0xFFFF0420L to "OP"), "SUI" to (0xFF4DA2FFL to "SUI"), "KAS" to (0xFF49EACBL to "KAS"), "PEPE" to (0xFF3D8130L to "PEPE")
    )

    /** Emas (kontrak berjangka COMEX, USD per troy ons) lewat Yahoo; dikonversi ke IDR oleh Worker. */
    const val GOLD_KEY = "s:GC=F"
    /** Pita harga pasar di Beranda: aset pengguna + kripto utama, emas, kurs USD. */
    fun homeTickerKeys(hs: List<HoldingEntity>) = (hs.map { priceKey(it) } + listOf("c:BTC", "c:ETH", GOLD_KEY, "fx:USD")).distinct().take(40)

    /** Pita harga saat belum punya aset. */
    val TICKER_DEFAULT = listOf("c:BTC", "c:ETH", "c:SOL", "c:XRP", "s:SPY", "s:QQQ", "s:BBCA.JK", "s:TLKM.JK")

    fun displayName(h: HoldingEntity) = h.name.ifBlank { POPULAR[h.kind]?.firstOrNull { it.first == h.symbol }?.second ?: h.symbol }

    // ---------------------------------------------------------------- jaringan & cache
    private const val PREFS = "drack_prices"

    /** Harga terakhir yang tersimpan (untuk offline). */
    fun cached(ctx: Context): Pair<Map<String, Quote>, Long> {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return parsePrices(p.getString("body", null) ?: return emptyMap<String, Quote>() to 0L).let { it.first to p.getLong("at", 0L) }
    }

    /** GET /prices (maks. 40 kunci). Melempar exception bila gagal. */
    suspend fun fetch(ctx: Context, keys: Collection<String>): Pair<Map<String, Quote>, Long> = withContext(Dispatchers.IO) {
        val ids = keys.distinct().sorted().take(40).joinToString(",")
        val conn = java.net.URL("$PRICES_URL?ids=" + java.net.URLEncoder.encode(ids, "UTF-8")).openConnection() as java.net.HttpURLConnection
        try {
            conn.connectTimeout = 10_000; conn.readTimeout = 15_000
            if (conn.responseCode != 200) error("HTTP ${conn.responseCode}")
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val r = parsePrices(body)
            // Gabungkan dengan cache lama agar aset lain tetap punya harga terakhir saat offline
            val (old, _) = cached(ctx)
            val merged = old + r.first
            val o = JSONObject().put("prices", JSONObject().apply {
                merged.forEach { (k, q) -> put(k, JSONObject().put("price", q.price).put("change24h", q.change24h ?: JSONObject.NULL).put("currency", q.currency).put("native", q.native ?: JSONObject.NULL)) }
            }).put("updatedAt", r.second)
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("body", o.toString()).putLong("at", r.second).apply()
            merged to r.second
        } finally { conn.disconnect() }
    }
}
