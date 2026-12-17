package com.example.moneymanager

import androidx.compose.ui.graphics.Color

/*
 * DRACK "Embun Segar": palet tema bawaan (mode terang dan gelap, tanpa tema kustom).
 *
 * Arah: minimalis tapi tidak polos. Latar terang yang lapang, lalu blok warna pastel yang segar
 * dipakai dengan berani di kartu saldo dan ubin (pucuk daun, mentega, senja, lavender),
 * dihias bulatan organik, garis lengkung tipis, dan bentuk geometris kecil.
 * - Teks di atas blok pastel selalu tinta gelap (kontras 11:1 ke atas), di mode terang maupun gelap.
 * - Tombol utama pil hitam (terang) / pil gading (gelap).
 * - Kaca cair tetap di navigasi bawah dan permukaan kartu putih.
 * - Warna arti: hijau/merah untuk uang masuk/keluar, merah/oranye/kuning untuk penanda status kecil.
 *
 * Kontras (WCAG): Dim terang 6,7:1 di latar; hijau tua 6,4:1 di latar; tinta di blok pastel 11,6 sampai 13,8:1;
 * HeroDim di blok pastel 6,6:1 ke atas; Dim gelap 6,5:1 di kartu gelap.
 */
object Fresh {
    // Terang
    val LightBg = Color(0xFFF3F2EC)
    val LightSurface = Color(0xFFFBFBF8)
    val LightInk = Color(0xFF161A17)
    val LightDim = Color(0xFF50564F)
    val LightMuted = Color(0xFF8C8F88)
    val LightSubtle = Color(0xFFECEBE4)
    val LightControl = Color(0xFFE7E6DF)
    val LightOutline = Color(0xFFD5D4CB)
    val LightAccent = Color(0xFF3E5F4B)   // hijau daun tua, untuk tautan dan sorotan kecil
    val LightShadow = Color(0xFF6B6A5E)

    // Gelap
    val DarkBg = Color(0xFF0E1110)
    val DarkSurface = Color(0xFF171B19)
    val DarkCard = Color(0xFF1A1F1C)
    val DarkInk = Color(0xFFEDF0EB)
    val DarkDim = Color(0xFF9AA49D)
    val DarkAccent = Color(0xFFA8C5B1)    // sage muda

    // Blok pastel segar (bidang besar: kartu saldo, ubin aksi, ubin statistik) dan versi tuanya untuk hiasan
    val Pucuk = Color(0xFFBFE6CB)         // hijau pucuk daun
    val PucukDeep = Color(0xFF9DD4AE)
    val Mentega = Color(0xFFF7E3A1)       // kuning mentega
    val MentegaDeep = Color(0xFFF0CF6C)
    val Senja = Color(0xFFF9C8B0)         // persik senja
    val SenjaDeep = Color(0xFFF3A986)
    val Lavender = Color(0xFFCCD0F6)      // lavender kebiruan
    val LavenderDeep = Color(0xFFAAB1EE)

    // Pil terang (chip terpilih, tombol utama di mode gelap)
    val Ivory = Color(0xFFECEFEA)
    val Mist = Color(0xFFEEF3EA)
    val Sand = Color(0xFFE8E2D2)

    // Penanda status kecil (titik, garis tipis). Bukan untuk bidang besar.
    val StatusRed = Color(0xFFE5484D)
    val StatusOrange = Color(0xFFF08C3A)
    val StatusYellow = Color(0xFFE6C229)

    // Teks di atas blok pastel: selalu gelap, di mode apa pun
    val HeroInk = LightInk
    val HeroDim = Color(0xFF3C443E)
    @Suppress("UNUSED_PARAMETER") fun heroInk(dark: Boolean) = HeroInk
    @Suppress("UNUSED_PARAMETER") fun heroDim(dark: Boolean) = HeroDim

    /** Cahaya latar lembut (pucuk dan mentega) supaya latar lapang tetap terasa hidup. */
    fun glows(dark: Boolean): List<Color> =
        if (dark) listOf(Pucuk.copy(alpha = 0.07f), Lavender.copy(alpha = 0.06f))
        else listOf(Pucuk.copy(alpha = 0.38f), Mentega.copy(alpha = 0.32f))
}
