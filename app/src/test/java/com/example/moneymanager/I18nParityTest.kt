package com.example.moneymanager

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes JVM murni: setiap kunci di en.json harus ada di ms.json dan zh.json. */
class I18nParityTest {
    private fun load(lang: String): Map<String, String> {
        val f = File("src/main/assets/i18n/$lang.json")
        assertTrue("File tidak ditemukan: ${f.absolutePath}", f.exists())
        val type = Types.newParameterizedType(Map::class.java, String::class.java, String::class.java)
        // Moshi melempar JsonDataException bila ada kunci ganda, jadi ini juga cek duplikat.
        return Moshi.Builder().build().adapter<Map<String, String>>(type).fromJson(f.readText())!!
    }

    private fun assertCovers(lang: String) {
        val missing = load("en").keys - load(lang).keys
        assertTrue("$lang.json kekurangan ${missing.size} kunci: ${missing.take(20)}", missing.isEmpty())
    }

    @Test fun malayHasAllEnglishKeys() = assertCovers("ms")

    @Test fun chineseHasAllEnglishKeys() = assertCovers("zh")
}
