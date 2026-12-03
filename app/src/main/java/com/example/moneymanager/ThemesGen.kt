// Dihasilkan oleh tools/gen_themes.py — jangan diedit manual.
package com.example.moneymanager

import androidx.compose.ui.graphics.Color
import com.example.R

data class ThemeDef(val id: String, val name: String, val group: String, val dark: Boolean, val free: Boolean, val mascot: Int?, val fx: String?,
    val bg: Color, val card: Color, val ink: Color, val dim: Color, val accent: Color, val hero: Color, val cta: Color, val ctaInk: Color)

val THEMES = listOf(
    ThemeDef("stroberi", "Stroberi Susu", "Lucu", false, true, null, null, Color(0xFFFFF0F4), Color(0xFFFFFFFF), Color(0xFF3A1D2B), Color(0xFF86606F), Color(0xFFC2386C), Color(0xFFD94B80), Color(0xFFC2386C), Color(0xFFFFFFFF)),
    ThemeDef("matcha", "Mochi Matcha", "Lucu", false, false, null, null, Color(0xFFF1F6EC), Color(0xFFFFFFFF), Color(0xFF1F2A1A), Color(0xFF5F6C57), Color(0xFF5E8C40), Color(0xFF557A3B), Color(0xFF557A3B), Color(0xFFFFFFFF)),
    ThemeDef("boba", "Bubble Tea", "Lucu", false, false, null, null, Color(0xFFF7EFE4), Color(0xFFFFFBF5), Color(0xFF3B2618), Color(0xFF7E6252), Color(0xFFA0673F), Color(0xFF6B4228), Color(0xFF6B4228), Color(0xFFFFFFFF)),
    ThemeDef("kapas", "Langit Kapas", "Lucu", false, false, null, null, Color(0xFFEEF1FF), Color(0xFFFFFFFF), Color(0xFF1E2347), Color(0xFF62678F), Color(0xFF5A61CC), Color(0xFF6970D8), Color(0xFF5A61CC), Color(0xFFFFFFFF)),
    ThemeDef("kucing", "Si Oren", "Karakter", false, true, R.drawable.mascot_kucing, null, Color(0xFFFFF4E8), Color(0xFFFFFFFF), Color(0xFF3A2414), Color(0xFF85654D), Color(0xFFB0560F), Color(0xFFE0731C), Color(0xFFB0560F), Color(0xFFFFFFFF)),
    ThemeDef("panda", "Panpan", "Karakter", false, false, R.drawable.mascot_panda, null, Color(0xFFF3F4F1), Color(0xFFFFFFFF), Color(0xFF1A1A1A), Color(0xFF666666), Color(0xFF2F7A4B), Color(0xFF1E1E1E), Color(0xFF1E1E1E), Color(0xFFFFFFFF)),
    ThemeDef("kelinci", "Momo", "Karakter", false, false, R.drawable.mascot_kelinci, null, Color(0xFFFBF1FA), Color(0xFFFFFFFF), Color(0xFF35203A), Color(0xFF7D6385), Color(0xFF9A55BC), Color(0xFFA15FC2), Color(0xFF9A55BC), Color(0xFFFFFFFF)),
    ThemeDef("thumbelina", "Thumbelina", "Karakter", false, false, null, "flowers", Color(0xFFFFF3F6), Color(0xFFFFFFFF), Color(0xFF3A1F2A), Color(0xFF85616F), Color(0xFFB23C70), Color(0xFFF5C7C9), Color(0xFFF5C7C9), Color(0xFF3A1F2A)),
    ThemeDef("hutan", "Hutan", "Alam", true, true, null, null, Color(0xFF0B1410), Color(0xFF13211A), Color(0xFFE8F2EA), Color(0xFF93A89A), Color(0xFF6FCF97), Color(0xFF1F4D36), Color(0xFF6FCF97), Color(0xFF08130D)),
    ThemeDef("pasir", "Pasir Pantai", "Alam", false, false, null, null, Color(0xFFF5EEE3), Color(0xFFFFFDF8), Color(0xFF2E2418), Color(0xFF76685A), Color(0xFF9C6A2E), Color(0xFF8A5A2B), Color(0xFF2E2418), Color(0xFFFFFFFF)),
    ThemeDef("laut", "Laut Malam", "Alam", true, false, null, null, Color(0xFF07101F), Color(0xFF0E1B30), Color(0xFFE6EEFA), Color(0xFF8FA0BA), Color(0xFF5AB0F0), Color(0xFF134A7C), Color(0xFF5AB0F0), Color(0xFF04101F)),
    ThemeDef("navy", "Navy Eksekutif", "Profesional", false, true, null, null, Color(0xFFEEF1F6), Color(0xFFFFFFFF), Color(0xFF0F1B33), Color(0xFF56617A), Color(0xFF1F3A6B), Color(0xFF13264A), Color(0xFF13264A), Color(0xFFFFFFFF)),
    ThemeDef("grafit", "Grafit", "Profesional", true, false, null, null, Color(0xFF111214), Color(0xFF1B1C1F), Color(0xFFEDEDED), Color(0xFF9A9CA1), Color(0xFFC9CCD1), Color(0xFF2A2C30), Color(0xFFEDEDED), Color(0xFF111214)),
    ThemeDef("emas", "Emas Hitam", "Profesional", true, false, null, null, Color(0xFF0A0A0A), Color(0xFF161512), Color(0xFFF3EEDF), Color(0xFFA39D8A), Color(0xFFD4AF37), Color(0xFF1F1B10), Color(0xFFD4AF37), Color(0xFF1A1406)),
    ThemeDef("bank", "Biru Bank", "Profesional", false, false, null, null, Color(0xFFF4F7FB), Color(0xFFFFFFFF), Color(0xFF0B1F3A), Color(0xFF56677E), Color(0xFF0B5BBF), Color(0xFF0B63CE), Color(0xFF0B5BBF), Color(0xFFFFFFFF)),
    ThemeDef("rainbow", "Rainbow", "Lucu", false, false, null, "rainbow", Color(0xFFFFF8FB), Color(0xFFFFFFFF), Color(0xFF2A1F3D), Color(0xFF6A5E7C), Color(0xFF6F35D9), Color(0xFF6F35D9), Color(0xFF6F35D9), Color(0xFFFFFFFF)),
    ThemeDef("kaca", "Clear Glass", "Profesional", false, false, null, "glass", Color(0xFFEAF1FF), Color(0xFFFFFFFF), Color(0xFF10203A), Color(0xFF4B5C76), Color(0xFF2459C9), Color(0xFF1C3D78), Color(0xFF1C3D78), Color(0xFFFFFFFF)),
    ThemeDef("liquid", "Liquid Glass", "Profesional", true, false, null, "liquid", Color(0xFF0C0D10), Color(0xFF16181D), Color(0xFFF2F3F5), Color(0xFFA0A4AD), Color(0xFFC4B5FD), Color(0xFF2A2C33), Color(0xFFF2F3F5), Color(0xFF0C0D10)),
)

val RAINBOW = listOf(Color(0xFFE5446D), Color(0xFFEE6A2C), Color(0xFFA87800), Color(0xFF1F9D57), Color(0xFF2A78E4), Color(0xFF7A3FE0))

/** Bunga tema Thumbelina: x, y, jari-jari (relatif lebar ubin), kelopak, putik. */
data class Flower(val x: Float, val y: Float, val r: Float, val petal: Color, val center: Color)
val FLOWERS = listOf(Flower(0.324f, 0.151f, 0.058f, Color(0xFFFF8FB8), Color(0xFFFFD54A)), Flower(0.072f, 0.536f, 0.048f, Color(0xFFFFC94D), Color(0xFFFF8A3D)), Flower(0.425f, 0.827f, 0.039f, Color(0xFFB79CFF), Color(0xFFFFD54A)), Flower(0.223f, 0.627f, 0.068f, Color(0xFF7FD4FF), Color(0xFFFFD54A)), Flower(0.577f, 0.397f, 0.069f, Color(0xFFFF9E6B), Color(0xFFFFD54A)), Flower(0.047f, 0.858f, 0.045f, Color(0xFFFFFFFF), Color(0xFFFFD54A)), Flower(0.144f, 0.118f, 0.046f, Color(0xFFFF8FB8), Color(0xFFFFD54A)), Flower(0.816f, 0.181f, 0.055f, Color(0xFFFFC94D), Color(0xFFFF8A3D)), Flower(0.794f, 0.699f, 0.044f, Color(0xFFB79CFF), Color(0xFFFFD54A)), Flower(0.594f, 0.58f, 0.051f, Color(0xFF7FD4FF), Color(0xFFFFD54A)), Flower(0.84f, 0.945f, 0.052f, Color(0xFFFF9E6B), Color(0xFFFFD54A)), Flower(0.664f, 0.061f, 0.06f, Color(0xFFFFFFFF), Color(0xFFFFD54A)), Flower(0.647f, 0.993f, 0.064f, Color(0xFFFF8FB8), Color(0xFFFFD54A)), Flower(0.285f, 0.386f, 0.058f, Color(0xFFFFC94D), Color(0xFFFF8A3D)), Flower(0.263f, 0.004f, 0.05f, Color(0xFFB79CFF), Color(0xFFFFD54A)), Flower(0.053f, 0.0f, 0.04f, Color(0xFF7FD4FF), Color(0xFFFFD54A)))
