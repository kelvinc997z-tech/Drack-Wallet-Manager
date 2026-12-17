package com.example.moneymanager

import androidx.compose.ui.graphics.Color

/*
 * DRACK "Volt": palet tema bawaan (mode terang dan gelap, tanpa tema kustom).
 *
 * Arah: segar, muda, tetap terasa aplikasi uang yang bisa dipercaya.
 * - Warna khas: Volt, hijau limau terang. Dipakai sebagai BIDANG (kartu saldo, tombol di mode gelap,
 *   sorotan), selalu dengan teks/ikon tinta di atasnya. Tidak pernah dipakai sebagai warna teks di latar terang.
 * - Aksen kedua: ungu (terang) / lila (gelap) untuk tautan, tab aktif, dan sorotan kecil.
 * - Netral sedikit sejuk (bukan krem), supaya bersih dan "fresh".
 * - Tombol utama: hitam dengan teks Volt (terang), Volt dengan teks hitam (gelap). Bentuk pil.
 * - Hijau dan merah hanya untuk arti uang (masuk/keluar), kuning hanya untuk peringatan.
 *
 * Kontras (WCAG): Dim terang 5,7:1 di latar, ungu terang 6,1:1, lila gelap 9,3:1, Dim gelap 7,6:1,
 * tinta di atas Volt 14,9:1, teks olive kartu saldo 7,1:1, Volt di atas tinta 14,9:1.
 */
object Fresh {
    // Terang
    val LightBg = Color(0xFFF4F5F1)
    val LightSurface = Color(0xFFFFFFFF)
    val LightInk = Color(0xFF111312)
    val LightDim = Color(0xFF5C625E)
    val LightMuted = Color(0xFF9AA09B)
    val LightSubtle = Color(0xFFECEEE9)
    val LightControl = Color(0xFFE3E6E0)
    val LightOutline = Color(0xFFD2D6CF)
    val LightAccent = Color(0xFF5B3FD6)   // ungu, terbaca di atas latar/putih
    val LightShadow = Color(0xFF6E7A73)   // bayangan sejuk

    // Gelap
    val DarkBg = Color(0xFF0B0C0C)
    val DarkSurface = Color(0xFF17191A)
    val DarkCard = Color(0xFF18191B)
    val DarkInk = Color(0xFFF2F5EF)
    val DarkDim = Color(0xFF9DA39E)
    val DarkAccent = Color(0xFFB7A6FF)    // lila

    // Warna khas Volt
    val Volt = Color(0xFFCCF54B)
    val Lilac = Color(0xFFB7A6FF)

    // Kartu saldo Volt (sama di kedua mode): bidang limau dengan teks tinta
    val HeroTop = Color(0xFFD6F85E)
    val HeroBottom = Color(0xFFBFEF3F)
    val HeroInk = Color(0xFF111312)
    val HeroDim = Color(0xFF3F4A14)
    val HeroRim = Color(0xFFB7A6FF)

    /** Cahaya latar lembut di balik kartu kaca (agar kaca punya sesuatu untuk dibiaskan). */
    fun glows(dark: Boolean): List<Color> =
        if (dark) listOf(Color(0xFFCCF54B).copy(alpha = 0.08f), Color(0xFF8E7BFF).copy(alpha = 0.12f))
        else listOf(Color(0xFFDDF98A).copy(alpha = 0.55f), Color(0xFFD7CEFF).copy(alpha = 0.55f))
}
