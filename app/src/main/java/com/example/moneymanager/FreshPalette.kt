package com.example.moneymanager

import androidx.compose.ui.graphics.Color

/*
 * DRACK "Prisma": palet tema bawaan (mode terang dan gelap, tanpa tema kustom).
 *
 * Arah: segar dan muda, tapi punya wajah sendiri. Bukan bidang neon di atas hitam.
 * - Ciri utama: kartu saldo "prisma", kilau pastel seperti kartu hologram (air laut, biru es, persik,
 *   merah muda) di atas dasar putih, dengan teks tinta. Sama di kedua mode.
 * - Aksen: biru kobalt (terang) / kobalt muda (gelap) untuk tombol utama, chip terpilih, tab aktif dan tautan.
 *   Sengaja bukan merah atau hijau, supaya tidak tertukar dengan arti uang keluar/masuk.
 * - Netral sejuk keabuan, bersih.
 * - Tombol utama: kobalt berteks putih (terang), kobalt muda berteks tinta (gelap).
 * - Hijau dan merah hanya untuk arti uang (masuk/keluar), kuning hanya untuk peringatan.
 *
 * Kontras (WCAG): Dim terang 5,9:1 di latar, kobalt 5,7:1 di latar, putih di atas kobalt 6,2:1, Dim gelap 7,7:1,
 * kobalt muda 7,3:1 di kartu gelap, tinta di atas kobalt muda 7,9:1, teks redup kartu prisma paling rendah 5,7:1.
 */
object Fresh {
    // Terang
    val LightBg = Color(0xFFF5F5F7)
    val LightSurface = Color(0xFFFFFFFF)
    val LightInk = Color(0xFF121218)
    val LightDim = Color(0xFF5E5E6B)
    val LightMuted = Color(0xFF9C9CA8)
    val LightSubtle = Color(0xFFEDEDF1)
    val LightControl = Color(0xFFE5E5EB)
    val LightOutline = Color(0xFFD5D5DE)
    val LightAccent = Color(0xFF2A4FE8)   // kobalt, terbaca di atas latar/putih
    val LightShadow = Color(0xFF6F6F80)   // bayangan sejuk

    // Gelap
    val DarkBg = Color(0xFF0C0C11)
    val DarkSurface = Color(0xFF17171D)
    val DarkCard = Color(0xFF1A1A21)
    val DarkInk = Color(0xFFF4F4F7)
    val DarkDim = Color(0xFFA2A2AF)
    val DarkAccent = Color(0xFF8AA4FF)    // kobalt muda

    // Warna khas Prisma
    val Cobalt = Color(0xFF2A4FE8)
    val CobaltLight = Color(0xFF8AA4FF)
    val Aqua = Color(0xFF9EEFE5)
    val Ice = Color(0xFFA9D2FF)
    val Peach = Color(0xFFFFCFB8)
    val Pink = Color(0xFFFFB3D6)

    // Kartu saldo prisma (sama di kedua mode): dasar putih dengan kilau pastel, teks tinta
    val HeroBase = Color(0xFFF7F6FB)
    val HeroInk = Color(0xFF121218)
    val HeroDim = Color(0xFF44445A)

    /** Cahaya latar lembut di balik kartu kaca (agar kaca punya sesuatu untuk dibiaskan). */
    fun glows(dark: Boolean): List<Color> =
        if (dark) listOf(CobaltLight.copy(alpha = 0.12f), Pink.copy(alpha = 0.07f))
        else listOf(Peach.copy(alpha = 0.60f), Aqua.copy(alpha = 0.50f))
}
