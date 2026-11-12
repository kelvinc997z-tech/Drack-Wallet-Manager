package com.example.moneymanager.defi


import com.example.moneymanager.tr
/**
 * Pembaca kode QRIS (standar Bank Indonesia, berbasis EMVCo Merchant-Presented QR).
 * Hanya membaca dan memeriksa isi kode: nama merchant, kota, NMID, nominal, dan checksum CRC.
 * Tidak melakukan pembayaran apa pun (pembayaran QRIS hanya lewat Penyedia Jasa Pembayaran berizin).
 */
object Qris {
    data class Info(
        val merchantName: String,
        val city: String?,
        val postalCode: String?,
        val nmid: String?,
        val acquirer: String?,
        val mcc: String?,
        val dynamic: Boolean,
        /** Nominal Rupiah bila tertera di kode (QRIS dinamis); null untuk QRIS statis. */
        val amount: Long?,
        val tipNote: String?,
        val crcValid: Boolean,
    )

    sealed interface Result {
        data class Ok(val info: Info) : Result
        data class Error(val message: String) : Result
    }

    /** Pecah TLV EMVCo: id 2 digit, panjang 2 digit, lalu nilai. null bila struktur rusak. */
    fun tlv(s: String): Map<String, String>? {
        val out = LinkedHashMap<String, String>()
        var i = 0
        while (i < s.length) {
            if (i + 4 > s.length) return null
            val id = s.substring(i, i + 2)
            val len = s.substring(i + 2, i + 4).toIntOrNull() ?: return null
            if (i + 4 + len > s.length) return null
            out[id] = s.substring(i + 4, i + 4 + len)
            i += 4 + len
        }
        return out
    }

    /** CRC-16/CCITT-FALSE (poly 0x1021, awal 0xFFFF) seperti yang diwajibkan EMVCo. */
    fun crc16(data: String): String {
        var crc = 0xFFFF
        for (b in data.toByteArray(Charsets.UTF_8)) {
            crc = crc xor ((b.toInt() and 0xFF) shl 8)
            repeat(8) { crc = if (crc and 0x8000 != 0) (crc shl 1) xor 0x1021 else crc shl 1 }
            crc = crc and 0xFFFF
        }
        return "%04X".format(crc)
    }

    fun parse(raw: String): Result {
        val s = raw.trim()
        if (!s.startsWith("000201")) return Result.Error(tr("Ini bukan kode QRIS (format EMVCo tidak dikenali)."))
        val t = tlv(s) ?: return Result.Error(tr("Kode QRIS rusak atau terpotong."))
        val crcField = t["63"]
        val crcValid = crcField != null && s.endsWith("6304$crcField") &&
            crc16(s.substring(0, s.length - 4)).equals(crcField, ignoreCase = true)
        if (t["58"] != null && t["58"] != "ID") return Result.Error(tr("Kode ini bukan QRIS Indonesia (negara: {0}).", t["58"]))
        if (t["53"] != null && t["53"] != "360") return Result.Error(tr("Mata uang kode ini bukan Rupiah."))
        // Informasi akun merchant ada di id 26–51; QRIS memakai GUI "ID.CO.QRIS.WWW" untuk NMID
        var nmid: String? = null
        var acquirer: String? = null
        for (n in 26..51) {
            val sub = t["%02d".format(n)]?.let { tlv(it) } ?: continue
            val gui = sub["00"].orEmpty()
            if (gui.equals("ID.CO.QRIS.WWW", ignoreCase = true)) nmid = sub["02"] ?: nmid
            else if (acquirer == null && gui.isNotBlank()) acquirer = gui
        }
        val name = t["59"]?.trim().orEmpty()
        if (name.isEmpty()) return Result.Error(tr("Nama merchant tidak ditemukan di kode QRIS."))
        val amount = t["54"]?.toBigDecimalOrNull()?.let { if (it.signum() > 0) it.setScale(0, java.math.RoundingMode.HALF_UP).toLong() else null }
        val tip = when (t["55"]) {
            "01" -> tr("Merchant meminta tip (diisi saat membayar)")
            "02" -> t["56"]?.let { tr("Biaya layanan tetap Rp {0}", it) }
            "03" -> t["57"]?.let { tr("Biaya layanan {0}%", it) }
            else -> null
        }
        return Result.Ok(Info(
            merchantName = name,
            city = t["60"]?.trim(),
            postalCode = t["61"]?.trim(),
            nmid = nmid,
            acquirer = acquirer,
            mcc = t["52"],
            dynamic = t["01"] == "12",
            amount = amount,
            tipNote = tip,
            crcValid = crcValid,
        ))
    }
}
