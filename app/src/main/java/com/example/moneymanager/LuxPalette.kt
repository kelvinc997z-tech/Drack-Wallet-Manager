package com.example.moneymanager

import androidx.compose.ui.graphics.Color

/*
 * DRACK "Ivory & Onyx": palet tema bawaan (mode terang dan gelap, tanpa tema kustom).
 *
 * Arah: minimal dan tenang, terasa mewah lewat bahan, bukan hiasan.
 * - Terang (Ivory): latar gading hangat, kartu kaca putih, teks hitam hangat.
 * - Gelap (Onyx): latar hitam lembut (bukan hitam murni), kartu kaca arang, teks gading.
 * - Satu aksen saja: sampanye (emas pucat) untuk tautan, ikon aktif, dan sorotan kecil.
 * - Tombol utama berwarna tinta (hitam di terang, gading di gelap), bentuk pil.
 * - Hijau dan merah hanya untuk arti uang (masuk/keluar), kuning hanya untuk peringatan.
 *
 * Kontras (WCAG): Dim terang 5,0:1 di latar, aksen terang 5,2:1, aksen gelap 10,8:1, Dim gelap 7,3:1.
 */
object Lux {
    // Terang
    val IvoryBg = Color(0xFFF3F0EA)
    val IvorySurface = Color(0xFFFFFFFF)
    val IvoryInk = Color(0xFF151413)
    val IvoryDim = Color(0xFF6B665E)
    val IvoryMuted = Color(0xFFA8A196)
    val IvorySubtle = Color(0xFFEDE9E1)
    val IvoryControl = Color(0xFFE7E2D9)
    val IvoryOutline = Color(0xFFD6D0C5)
    val IvoryAccent = Color(0xFF7D5F28)   // sampanye tua, terbaca di atas gading/putih
    val IvoryShadow = Color(0xFF8A7F6C)   // bayangan hangat, bukan abu kebiruan

    // Gelap
    val OnyxBg = Color(0xFF0B0B0C)
    val OnyxSurface = Color(0xFF19191B)
    val OnyxCard = Color(0xFF1A1A1C)
    val OnyxInk = Color(0xFFF4F1EA)
    val OnyxDim = Color(0xFFA29D94)
    val OnyxAccent = Color(0xFFD8BC8A)    // sampanye

    // Kartu saldo "onyx" (sama di kedua mode): permukaan seperti kartu logam hitam
    val HeroTop = Color(0xFF26241F)
    val HeroBottom = Color(0xFF0F0F10)
    val HeroInk = Color(0xFFF4F1EA)
    val HeroDim = Color(0xFFB9B2A6)
    val HeroRim = Color(0xFFD8BC8A)

    /** Cahaya latar lembut di balik kartu kaca (agar kaca punya sesuatu untuk dibiaskan). */
    fun glows(dark: Boolean): List<Color> =
        if (dark) listOf(Color(0xFFD8BC8A).copy(alpha = 0.10f), Color(0xFF8C8F9E).copy(alpha = 0.08f))
        else listOf(Color(0xFFE6D3AE).copy(alpha = 0.55f), Color(0xFFD9D4CB).copy(alpha = 0.60f))
}
