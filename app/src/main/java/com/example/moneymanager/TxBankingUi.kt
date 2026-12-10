package com.example.moneymanager

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFeatureSettings
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Gaya institusional (perbankan internasional) untuk formulir transaksi: datar, hemat warna, garis tipis,
 * label huruf kapital kecil, angka sejajar. Satu aksen saja; tidak ada gradien, kilau, atau emoji.
 */

private val BankRadius = RoundedCornerShape(12.dp)

/** Permukaan datar kartu formulir. Pada tema bergambar memakai warna kartu tema yang cukup pekat agar teks terbaca. */
@Composable
private fun bankSurface(): Color =
    ThemeState.theme?.let { it.card.copy(alpha = 0.82f) } ?: if (ThemeState.isDark) Color(0xFF16161F) else Color.White

@Composable
private fun bankBorder(): Color = Hairline.copy(alpha = if (ThemeState.isDark) 0.16f else 0.14f)

/** Kartu formulir datar: sudut 12dp, garis tipis, tanpa bayangan. */
@Composable
fun BankCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val base = modifier.clip(BankRadius).background(bankSurface()).border(1.dp, bankBorder(), BankRadius)
    Column(
        (if (onClick != null) base.clickable(role = Role.Button, onClick = onClick) else base).padding(horizontal = 16.dp, vertical = 14.dp),
        content = content
    )
}

/** Label bagian: huruf kapital kecil dengan jarak huruf, di atas kartu. */
@Composable
fun BankLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(), color = Dim, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.9.sp,
        modifier = modifier
    )
}

/** Bagian formulir: label kecil + kartu datar. */
@Composable
fun BankSection(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BankLabel(title, Modifier.padding(start = 4.dp))
        BankCard(Modifier.fillMaxWidth(), content = content)
    }
}

/** Garis pemisah tipis antarbaris. */
@Composable
fun BankDivider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(bankBorder()))
}

/** Tab jenis transaksi: teks dengan garis bawah pada yang aktif, seperti aplikasi perbankan. */
@Composable
fun BankTabs(titles: List<String>, selected: Int, onSelect: (Int) -> Unit, tagPrefix: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().clip(BankRadius).background(bankSurface()).border(1.dp, bankBorder(), BankRadius)
    ) {
        Row(Modifier.fillMaxWidth()) {
            titles.forEachIndexed { i, t ->
                val on = i == selected
                Column(
                    Modifier.weight(1f).clickable(role = Role.Tab) { onSelect(i) }.testTag("$tagPrefix$i"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        t, color = if (on) Ink else Dim, fontSize = 14.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1, modifier = Modifier.padding(vertical = 14.dp)
                    )
                    Box(Modifier.fillMaxWidth().height(if (on) 2.dp else 1.dp).background(if (on) Ink else bankBorder()))
                }
            }
        }
    }
}

/** Pemisah ribuan titik (format Indonesia) untuk kolom nominal; teks asli tetap hanya angka. */
class ThousandsTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val s = text.text
        val n = s.length
        val sb = StringBuilder()
        for (i in 0 until n) {
            if (i > 0 && (n - i) % 3 == 0) sb.append('.')
            sb.append(s[i])
        }
        val formatted = sb.toString()
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                var dots = 0
                for (i in 1 until offset.coerceAtMost(n)) if ((n - i) % 3 == 0) dots++
                return offset + dots
            }
            override fun transformedToOriginal(offset: Int): Int =
                formatted.take(offset.coerceIn(0, formatted.length)).count { it.isDigit() }
        }
        return TransformedText(AnnotatedString(formatted), mapping)
    }
}

/** Kolom nominal besar tanpa kotak: awalan mata uang kecil, angka 36sp, garis bawah tipis. */
@Composable
fun BankAmountField(value: String, onChange: (String) -> Unit, accent: Color, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("Rp", color = Dim, fontSize = 18.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(end = 8.dp, bottom = 6.dp))
            BasicTextField(
                value = value,
                onValueChange = { onChange(it.filter(Char::isDigit).take(12)) },
                singleLine = true,
                textStyle = TextStyle(
                    color = if (value.isEmpty()) Dim.copy(alpha = 0.5f) else Ink, fontSize = 36.sp, fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                cursorBrush = SolidColor(accent),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                visualTransformation = ThousandsTransformation(),
                decorationBox = { inner -> Box { if (value.isEmpty()) Text("0", color = Dim.copy(alpha = 0.5f), fontSize = 36.sp, fontWeight = FontWeight.SemiBold); inner() } },
                modifier = Modifier.weight(1f).testTag("amount_input")
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(2.dp).background(if (value.isEmpty()) bankBorder() else accent))
    }
}

/** Chip nominal cepat: garis tipis, tanpa isian warna. */
@Composable
fun BankChip(text: String, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(8.dp)).border(BorderStroke(1.dp, bankBorder()), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
}

/** Penanda pilihan baris: lingkaran kosong, atau lingkaran terisi dengan titik saat terpilih. */
@Composable
fun BankRadio(selected: Boolean, accent: Color) {
    Box(
        Modifier.size(20.dp).clip(androidx.compose.foundation.shape.CircleShape)
            .border(if (selected) 6.dp else 1.5.dp, if (selected) accent else bankBorder().copy(alpha = 0.5f), androidx.compose.foundation.shape.CircleShape)
    )
}
