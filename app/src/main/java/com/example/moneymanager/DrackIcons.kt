package com.example.moneymanager

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Ikon kategori bawaan DRACK, digambar sendiri: garis 1,8 dp, ujung bulat, kotak 24x24.
 * Satu keluarga bentuk supaya kategori bawaan tidak lagi memakai set Material generik.
 */
private fun drackLine(name: String, vararg paths: String): ImageVector =
    ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
        paths.forEach { d ->
            addPath(
                pathData = addPathNodes(d),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }
    }.build()

private val DrackFood by lazy {
    drackLine("food", "M6 3v5a3 3 0 0 0 6 0V3", "M9 3v18", "M17 21V3c-2 1.2-3 4-3 8 0 2 1 3 3 3")
}
private val DrackCar by lazy {
    drackLine(
        "car",
        "M4 15v-3l1.7-4.3A2 2 0 0 1 7.6 6.5h8.8a2 2 0 0 1 1.9 1.2L20 12v3a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1z",
        "M4 12h16", "M7 16v2.5", "M17 16v2.5", "M7.5 14h.01", "M16.5 14h.01"
    )
}
private val DrackBag by lazy {
    drackLine("bag", "M5 8h14l-1 12H6L5 8z", "M9 8V7a3 3 0 0 1 6 0v1")
}
private val DrackBolt by lazy {
    drackLine("bolt", "M13 3L5 13.5h6L10 21l8-10.5h-6L13 3z")
}
private val DrackGame by lazy {
    drackLine(
        "game",
        "M7 8h10a4 4 0 0 1 4 4v1a3 3 0 0 1-5.2 2l-1-1.2H9.2l-1 1.2A3 3 0 0 1 3 13v-1a4 4 0 0 1 4-4z",
        "M8 10.5v3", "M6.5 12h3", "M16 11.5h.01", "M18 13h.01"
    )
}
private val DrackHeart by lazy {
    drackLine("heart", "M12 20s-7-4.4-7-10a4 4 0 0 1 7-2.5A4 4 0 0 1 19 10c0 5.6-7 10-7 10z", "M12 9.5v4", "M10 11.5h4")
}
private val DrackCoin by lazy {
    drackLine(
        "coin", "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z", "M12 6.5v11",
        "M14.5 9.5C14 8.5 13 8 12 8c-1.5 0-2.5.8-2.5 2s1 1.6 2.5 2 2.5.8 2.5 2-1 2-2.5 2c-1 0-2-.5-2.5-1.5"
    )
}
private val DrackGift by lazy {
    drackLine("gift", "M4 11h16v9H4z", "M3 8h18v3H3z", "M12 8v12", "M12 8C9.5 8 8 7 8 5.7S9.4 3.6 12 8c2.6-4.4 4-3.3 4-2.3S14.5 8 12 8z")
}
private val DrackBox by lazy {
    drackLine("box", "M4 8l8-4 8 4v9l-8 4-8-4V8z", "M4 8l8 4 8-4", "M12 12v9")
}

/** Ikon gambaran DRACK untuk emoji kategori bawaan; null bila emoji bukan salah satunya. */
fun drackIconFor(key: String): ImageVector? = when (key) {
    "🍔" -> DrackFood
    "🚗" -> DrackCar
    "🛍" -> DrackBag
    "⚡" -> DrackBolt
    "🎮" -> DrackGame
    "💊" -> DrackHeart
    "💰" -> DrackCoin
    "🎁" -> DrackGift
    "📦" -> DrackBox
    else -> null
}
