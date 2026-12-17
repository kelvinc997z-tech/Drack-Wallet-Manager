package com.example.moneymanager

import androidx.compose.ui.graphics.Color

/*
 * Palet tema bawaan (mode terang dan gelap, tanpa tema kustom).
 *
 * Tampilan tema bawaan sengaja bersih: latar krem polos, kartu putih bertepi tipis, satu angka besar dan satu
 * tombol utama per kartu, tanpa hiasan. Warna aksen dipilih pengguna di Pengaturan > Tema > Warna
 * ([AppPrefs.palette]); semua warna ada di satu [FreshScheme] supaya mudah ditambah atau ditukar.
 *
 * Aturan untuk semua skema:
 * - Kartu saldo dan ubin memakai [FreshScheme.hero] / tile*, teksnya [FreshScheme.heroInk] / [FreshScheme.heroDim]
 *   untuk mode yang sama, jadi kontras selalu dihitung per mode.
 * - Tombol utama pil hitam (terang) / pil gading (gelap).
 * - Kaca cair tetap di navigasi bawah.
 * - Warna arti: hijau/merah untuk uang masuk/keluar, merah/oranye/kuning untuk penanda status kecil.
 * Kontras dijaga FreshPaletteContrastTest untuk setiap skema dan mode.
 */

/** Warna yang berbeda antara mode terang dan gelap. */
data class Duo(val light: Color, val dark: Color) {
    fun of(dark: Boolean) = if (dark) this.dark else light
}

data class FreshScheme(
    val id: String,
    val name: String,
    // Terang
    val lightBg: Color, val lightSurface: Color, val lightInk: Color, val lightDim: Color, val lightMuted: Color,
    val lightSubtle: Color, val lightControl: Color, val lightOutline: Color, val lightAccent: Color, val lightShadow: Color,
    // Gelap
    val darkBg: Color, val darkSurface: Color, val darkCard: Color, val darkInk: Color, val darkDim: Color, val darkAccent: Color,
    /** Kartu saldo: satu bidang warna datar, dengan teks dan teks redupnya. */
    val hero: Duo, val heroText: Duo, val heroTextDim: Duo,
    /** Ubin statistik dan blok kecil: A (pemasukan), B (netral), C (pengeluaran). */
    val tileA: Duo, val tileB: Duo, val tileC: Duo,
    /** Tepi tipis kartu saldo dan ubin. Transparan bila warna blok sudah cukup memisahkan. */
    val blockBorder: Duo,
    /** Teks di atas ubin. */
    val heroInk: Duo, val heroDim: Duo,
    // Pil terang dan permukaan kaca terang
    val ivory: Color, val mist: Color, val sand: Color,
    /** Warna lensa kaca di bilah navigasi bawah (dikalikan ke isi lensa). Transparan = kilau putih biasa. */
    val navLens: Duo,
)

object FreshSchemes {
    /** "Netral": krem dan putih, tinta hitam, abu-abu hangat. Bawaan. */
    val Netral = FreshScheme(
        id = "netral", name = "Netral",
        lightBg = Color(0xFFF4F2EE), lightSurface = Color(0xFFFFFFFF), lightInk = Color(0xFF151515), lightDim = Color(0xFF5C5B57),
        lightMuted = Color(0xFF8F8D88), lightSubtle = Color(0xFFEFEDE9), lightControl = Color(0xFFEAE7E2), lightOutline = Color(0xFFE2DFD9),
        lightAccent = Color(0xFF3A3936), lightShadow = Color(0xFF5E5A52),
        darkBg = Color(0xFF0F0F0F), darkSurface = Color(0xFF181818), darkCard = Color(0xFF1C1C1C), darkInk = Color(0xFFF3F2EF),
        darkDim = Color(0xFFA8A6A1), darkAccent = Color(0xFFE8E6E1),
        hero = Duo(Color(0xFF151515), Color(0xFFEDEBE6)),
        heroText = Duo(Color(0xFFFFFFFF), Color(0xFF151515)),
        heroTextDim = Duo(Color(0xFFB4B2AD), Color(0xFF55534F)),
        tileA = Duo(Color(0xFFF1EFEB), Color(0xFF242424)),
        tileB = Duo(Color(0xFFF1EFEB), Color(0xFF242424)),
        tileC = Duo(Color(0xFFF1EFEB), Color(0xFF242424)),
        blockBorder = Duo(Color(0xFFE6E3DD), Color(0xFF2A2A2A)),
        heroInk = Duo(Color(0xFF151515), Color(0xFFF3F2EF)),
        heroDim = Duo(Color(0xFF5C5B57), Color(0xFFA8A6A1)),
        ivory = Color(0xFFEDEBE6), mist = Color(0xFFF1EFEB), sand = Color(0xFFE9E5DD),
        navLens = Duo(Color(0xFFE4E1DB), Color.Transparent),
    )

    /** "Mint Mentega": krem hangat, kartu saldo mint, ubin kuning mentega. */
    val MintMentega = FreshScheme(
        id = "mint", name = "Mint Mentega",
        lightBg = Color(0xFFF7F4EE), lightSurface = Color(0xFFFFFFFF), lightInk = Color(0xFF161616), lightDim = Color(0xFF5A5954),
        lightMuted = Color(0xFF8F8D86), lightSubtle = Color(0xFFF0EDE6), lightControl = Color(0xFFEBE7DF), lightOutline = Color(0xFFE3DFD6),
        lightAccent = Color(0xFF2F5A33), lightShadow = Color(0xFF5E5A52),
        darkBg = Color(0xFF101110), darkSurface = Color(0xFF191A19), darkCard = Color(0xFF1D1E1D), darkInk = Color(0xFFF2F2EE),
        darkDim = Color(0xFFA7A9A3), darkAccent = Color(0xFFCDEBB8),
        hero = Duo(Color(0xFFD5EFC3), Color(0xFFD5EFC3)),
        heroText = Duo(Color(0xFF161616), Color(0xFF161616)),
        heroTextDim = Duo(Color(0xFF45463F), Color(0xFF45463F)),
        tileA = Duo(Color(0xFFFDE7A7), Color(0xFFFDE7A7)),
        tileB = Duo(Color(0xFFE7F5DD), Color(0xFFE7F5DD)),
        tileC = Duo(Color(0xFFFDE7A7), Color(0xFFFDE7A7)),
        blockBorder = Duo(Color.Transparent, Color.Transparent),
        heroInk = Duo(Color(0xFF161616), Color(0xFF161616)),
        heroDim = Duo(Color(0xFF45463F), Color(0xFF45463F)),
        ivory = Color(0xFFEEEBE4), mist = Color(0xFFF0EDE6), sand = Color(0xFFEAE5DA),
        navLens = Duo(Color(0xFFD5EFC3), Color.Transparent),
    )

    val all = listOf(Netral, MintMentega)

    /** Skema pilihan pengguna (Pengaturan > Tema > Warna). */
    val active: FreshScheme get() = all.firstOrNull { it.id == AppPrefs.palette } ?: Netral
}

/** Pintasan ke skema aktif; nama lama dipertahankan supaya pemakai tidak perlu tahu skema mana yang aktif. */
object Fresh {
    private val s get() = FreshSchemes.active
    private val dark get() = ThemeState.isDark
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

    // Blok (mengikuti mode)
    val Hero get() = s.hero.of(dark)
    val HeroText get() = s.heroText.of(dark)
    val HeroTextDim get() = s.heroTextDim.of(dark)
    val TileA get() = s.tileA.of(dark)
    val TileB get() = s.tileB.of(dark)
    val TileC get() = s.tileC.of(dark)
    val BlockBorder get() = s.blockBorder.of(dark)

    // Pil terang
    val Ivory get() = s.ivory
    val Mist get() = s.mist
    val Sand get() = s.sand

    // Penanda status kecil (titik, garis tipis). Bukan untuk bidang besar.
    val StatusRed = Color(0xFFE5484D)
    val StatusOrange = Color(0xFFF08C3A)
    val StatusYellow = Color(0xFFE6C229)

    // Teks di atas kartu saldo dan ubin
    val HeroInk get() = s.heroInk.of(dark)
    val HeroDim get() = s.heroDim.of(dark)
    fun heroInk(dark: Boolean) = s.heroInk.of(dark)
    fun heroDim(dark: Boolean) = s.heroDim.of(dark)

    fun navLens(dark: Boolean) = s.navLens.of(dark)
}
