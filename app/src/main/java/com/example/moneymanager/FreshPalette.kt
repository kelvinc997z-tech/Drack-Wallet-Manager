package com.example.moneymanager

import androidx.compose.ui.graphics.Color

/*
 * Palet tema bawaan (mode terang dan gelap, tanpa tema kustom).
 *
 * Tema bawaan dibuat bisa ditukar: semua warna dan gaya ada di satu [FreshScheme], dan [FreshSchemes.active]
 * memilih skema yang dipakai. Untuk mencoba arah lain cukup ganti satu baris itu (dan, bila perlu,
 * gaya ikon lewat tools/gen_phosphor_icons.py).
 *
 * Aturan yang berlaku untuk semua skema:
 * - Teks di atas blok warna (kartu saldo, ubin) selalu [FreshScheme.heroInk] / [FreshScheme.heroDim], di mode terang maupun gelap.
 * - Tombol utama pil hitam (terang) / pil gading (gelap).
 * - Kaca cair tetap di navigasi bawah dan permukaan kartu putih.
 * - Warna arti: hijau/merah untuk uang masuk/keluar, merah/oranye/kuning untuk penanda status kecil.
 * Kontras dijaga FreshPaletteContrastTest untuk setiap skema.
 */

/** Gaya hiasan blok warna dan latar. */
enum class FreshDecor {
    /** Bulatan organik, garis lengkung, bintang kecil, setangkai daun garis. */
    EMBUN,
    /** Bulatan salem besar, pelepah daun palem sage, garis lengkung putih, titik putih. */
    PEACH
}

data class FreshScheme(
    val name: String,
    // Terang
    val lightBg: Color, val lightSurface: Color, val lightInk: Color, val lightDim: Color, val lightMuted: Color,
    val lightSubtle: Color, val lightControl: Color, val lightOutline: Color, val lightAccent: Color, val lightShadow: Color,
    // Gelap
    val darkBg: Color, val darkSurface: Color, val darkCard: Color, val darkInk: Color, val darkDim: Color, val darkAccent: Color,
    // Blok warna: kartu saldo (hero) dan tiga ubin, masing-masing dengan warna tua untuk hiasan
    val hero: Color, val heroDeep: Color,
    val tileA: Color, val tileADeep: Color,
    val tileB: Color, val tileBDeep: Color,
    val tileC: Color, val tileCDeep: Color,
    /** Hiasan daun di atas blok (pelepah, tangkai). */
    val leaf: Color,
    // Pil terang dan permukaan kaca terang
    val ivory: Color, val mist: Color, val sand: Color,
    // Teks di atas blok warna
    val heroInk: Color, val heroDim: Color,
    /** Dua warna latar (cahaya atau bulatan) untuk terang dan gelap. */
    val lightGlows: List<Color>, val darkGlows: List<Color>,
    /** Warna lensa kaca di bilah navigasi bawah; ikon di bawah lensa memakai tinta. */
    val navLensLight: Color, val navLensDark: Color,
    val decor: FreshDecor,
    /** Label kecil (kartu, sapaan, ubin, navigasi) huruf kapital renggang. */
    val capsLabels: Boolean,
)

object FreshSchemes {
    /** "Embun Segar": krem lapang dengan blok pastel pucuk, mentega, lavender, senja. */
    val EmbunSegar = FreshScheme(
        name = "Embun Segar",
        lightBg = Color(0xFFF3F2EC), lightSurface = Color(0xFFFBFBF8), lightInk = Color(0xFF161A17), lightDim = Color(0xFF50564F),
        lightMuted = Color(0xFF8C8F88), lightSubtle = Color(0xFFECEBE4), lightControl = Color(0xFFE7E6DF), lightOutline = Color(0xFFD5D4CB),
        lightAccent = Color(0xFF3E5F4B), lightShadow = Color(0xFF6B6A5E),
        darkBg = Color(0xFF0E1110), darkSurface = Color(0xFF171B19), darkCard = Color(0xFF1A1F1C), darkInk = Color(0xFFEDF0EB),
        darkDim = Color(0xFF9AA49D), darkAccent = Color(0xFFA8C5B1),
        hero = Color(0xFFBFE6CB), heroDeep = Color(0xFF9DD4AE),
        tileA = Color(0xFFF7E3A1), tileADeep = Color(0xFFF0CF6C),
        tileB = Color(0xFFCCD0F6), tileBDeep = Color(0xFFAAB1EE),
        tileC = Color(0xFFF9C8B0), tileCDeep = Color(0xFFF3A986),
        leaf = Color(0xFF9DD4AE),
        ivory = Color(0xFFECEFEA), mist = Color(0xFFEEF3EA), sand = Color(0xFFE8E2D2),
        heroInk = Color(0xFF161A17), heroDim = Color(0xFF3C443E),
        lightGlows = listOf(Color(0xFFBFE6CB).copy(alpha = 0.38f), Color(0xFFF7E3A1).copy(alpha = 0.32f)),
        darkGlows = listOf(Color(0xFFBFE6CB).copy(alpha = 0.07f), Color(0xFFCCD0F6).copy(alpha = 0.06f)),
        navLensLight = Color.White.copy(alpha = 0.16f), navLensDark = Color.White.copy(alpha = 0.16f),
        decor = FreshDecor.EMBUN, capsLabels = false,
    )

    /**
     * "Peach Daun": latar merah muda pucat dengan bulatan salem besar, kartu saldo sage dengan pelepah daun,
     * ubin sage muda / salem / merah muda, tombol pil hitam, label kapital renggang.
     */
    val PeachDaun = FreshScheme(
        name = "Peach Daun",
        lightBg = Color(0xFFFDF0EC), lightSurface = Color(0xFFFFFAF8), lightInk = Color(0xFF1E1A19), lightDim = Color(0xFF5E4C47),
        lightMuted = Color(0xFF9A8580), lightSubtle = Color(0xFFF8E6E0), lightControl = Color(0xFFF4DED7), lightOutline = Color(0xFFE8CDC4),
        lightAccent = Color(0xFF4E6541), lightShadow = Color(0xFF9C6B5E),
        darkBg = Color(0xFF1A1413), darkSurface = Color(0xFF241C1A), darkCard = Color(0xFF2A211F), darkInk = Color(0xFFF8ECE7),
        darkDim = Color(0xFFC9B2AB), darkAccent = Color(0xFFC3D1AA),
        hero = Color(0xFF8FA27A), heroDeep = Color(0xFF7A8F65),
        tileA = Color(0xFFCAD5B5), tileADeep = Color(0xFFAEBE92),
        tileB = Color(0xFFF7B5A4), tileBDeep = Color(0xFFF09A85),
        tileC = Color(0xFFFCDCD2), tileCDeep = Color(0xFFF7BFAE),
        leaf = Color(0xFF5E734F),
        ivory = Color(0xFFFBEFEA), mist = Color(0xFFFBEDE8), sand = Color(0xFFF5E3DC),
        heroInk = Color(0xFF1E1A19), heroDim = Color(0xFF3A2A26),
        lightGlows = listOf(Color(0xFFF7B5A4).copy(alpha = 0.55f), Color(0xFFFAD0C4).copy(alpha = 0.60f)),
        darkGlows = listOf(Color(0xFFF7B5A4).copy(alpha = 0.10f), Color(0xFF8FA27A).copy(alpha = 0.10f)),
        navLensLight = Color(0xFFF7B5A4).copy(alpha = 0.78f), navLensDark = Color(0xFFF7B5A4).copy(alpha = 0.85f),
        decor = FreshDecor.PEACH, capsLabels = true,
    )

    /** Skema yang dipakai aplikasi. Ganti baris ini untuk mencoba arah lain. */
    val active: FreshScheme = PeachDaun
}

/** Pintasan ke skema aktif; nama lama dipertahankan supaya pemakai tidak perlu tahu skema mana yang aktif. */
object Fresh {
    private val s get() = FreshSchemes.active
    // Terang
    val LightBg get() = s.lightBg
    val LightSurface get() = s.lightSurface
    val LightInk get() = s.lightInk
    val LightDim get() = s.lightDim
    val LightMuted get() = s.lightMuted
    val LightSubtle get() = s.lightSubtle
    val LightControl get() = s.lightControl
    val LightOutline get() = s.lightOutline
    val LightAccent get() = s.lightAccent
    val LightShadow get() = s.lightShadow

    // Gelap
    val DarkBg get() = s.darkBg
    val DarkSurface get() = s.darkSurface
    val DarkCard get() = s.darkCard
    val DarkInk get() = s.darkInk
    val DarkDim get() = s.darkDim
    val DarkAccent get() = s.darkAccent

    // Blok warna
    val Hero get() = s.hero
    val HeroDeep get() = s.heroDeep
    val TileA get() = s.tileA
    val TileADeep get() = s.tileADeep
    val TileB get() = s.tileB
    val TileBDeep get() = s.tileBDeep
    val TileC get() = s.tileC
    val TileCDeep get() = s.tileCDeep
    val Leaf get() = s.leaf

    // Pil terang
    val Ivory get() = s.ivory
    val Mist get() = s.mist
    val Sand get() = s.sand

    // Penanda status kecil (titik, garis tipis). Bukan untuk bidang besar.
    val StatusRed = Color(0xFFE5484D)
    val StatusOrange = Color(0xFFF08C3A)
    val StatusYellow = Color(0xFFE6C229)

    // Teks di atas blok warna: selalu gelap, di mode apa pun
    val HeroInk get() = s.heroInk
    val HeroDim get() = s.heroDim
    @Suppress("UNUSED_PARAMETER") fun heroInk(dark: Boolean) = HeroInk
    @Suppress("UNUSED_PARAMETER") fun heroDim(dark: Boolean) = HeroDim

    val Decor get() = s.decor
    val CapsLabels get() = s.capsLabels
    fun navLens(dark: Boolean) = if (dark) s.navLensDark else s.navLensLight

    /** Warna latar (cahaya atau bulatan) supaya latar lapang tetap terasa hidup. */
    fun glows(dark: Boolean): List<Color> = if (dark) s.darkGlows else s.lightGlows
}

/** Label kecil sesuai skema: kapital renggang (Peach Daun) atau apa adanya. */
fun freshLabel(text: String): String = if (Fresh.CapsLabels) text.uppercase() else text

/** Jarak huruf label kecil sesuai skema (sp). */
fun freshLabelTracking(base: Float = 0f): Float = if (Fresh.CapsLabels) 1.6f else base
