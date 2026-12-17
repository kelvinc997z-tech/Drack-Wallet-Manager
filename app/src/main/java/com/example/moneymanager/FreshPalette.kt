package com.example.moneymanager

import androidx.compose.ui.graphics.Color

/*
 * DRACK "Embun": palet tema bawaan (mode terang dan gelap, tanpa tema kustom).
 *
 * Arah: mewah, minimalis, tenang. Seperti lembaran kaca berembun di atas batu sage.
 * - Latar sage keabuan yang kalem dengan cahaya lembut (putih mint dan pasir), supaya kaca punya
 *   sesuatu untuk dibiaskan tanpa warna yang mencolok.
 * - Kartu: lembaran kaca besar bertumpuk, putih berembun (terang) / grafit hangat (gelap).
 * - Tidak ada warna aksen besar. Tombol utama tinta (terang) / putih gading (gelap); chip terpilih pil putih.
 * - Hijau sage tua hanya untuk tautan dan sorotan kecil.
 * - Warna hanya untuk arti: hijau/merah untuk uang masuk/keluar, merah/oranye/kuning untuk penanda status kecil.
 *
 * Kontras (WCAG): Dim terang 5,5:1 di latar sage, 6,2:1 di kartu; sage tua 5,2:1 di latar;
 * Dim gelap 6,5:1 di kartu; sage muda 9,0:1 di kartu gelap; tinta di atas pil gading 15:1.
 */
object Fresh {
    // Terang
    val LightBg = Color(0xFFD8DED6)
    val LightSurface = Color(0xFFF6F7F3)
    val LightInk = Color(0xFF161A17)
    val LightDim = Color(0xFF4E5650)
    val LightMuted = Color(0xFF8C948E)
    val LightSubtle = Color(0xFFE9ECE6)
    val LightControl = Color(0xFFE1E6DF)
    val LightOutline = Color(0xFFC6CDC4)
    val LightAccent = Color(0xFF3E5F4B)   // sage tua, untuk tautan dan sorotan kecil
    val LightShadow = Color(0xFF5E6B62)

    // Gelap
    val DarkBg = Color(0xFF0E1110)
    val DarkSurface = Color(0xFF171B19)
    val DarkCard = Color(0xFF1A1F1C)
    val DarkInk = Color(0xFFEDF0EB)
    val DarkDim = Color(0xFF9AA49D)
    val DarkAccent = Color(0xFFA8C5B1)    // sage muda

    // Pil terang (chip terpilih, tombol utama di mode gelap)
    val Ivory = Color(0xFFECEFEA)
    val Mist = Color(0xFFEEF3EA)          // putih mint untuk embun di kartu
    val Sand = Color(0xFFE8E2D2)          // pasir lembut untuk cahaya latar

    // Penanda status kecil (titik, garis tipis). Bukan untuk bidang besar.
    val StatusRed = Color(0xFFE5484D)
    val StatusOrange = Color(0xFFF08C3A)
    val StatusYellow = Color(0xFFE6C229)

    // Kartu saldo: lembaran kaca, warnanya ikut mode
    fun heroInk(dark: Boolean) = if (dark) DarkInk else LightInk
    fun heroDim(dark: Boolean) = if (dark) DarkDim else LightDim

    /** Cahaya latar lembut di balik kartu kaca (agar kaca punya sesuatu untuk dibiaskan). */
    fun glows(dark: Boolean): List<Color> =
        if (dark) listOf(DarkAccent.copy(alpha = 0.08f), Sand.copy(alpha = 0.05f))
        else listOf(Mist.copy(alpha = 0.85f), Sand.copy(alpha = 0.70f))
}
