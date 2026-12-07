package com.example.moneymanager

/**
 * Daftar bawaan aplikasi bank dan e-wallet Indonesia yang notifikasinya boleh dibaca fitur "Tawaran catat dari notifikasi".
 * Murni data Kotlin tanpa dependensi Android (dipakai juga oleh tes JVM).
 *
 * PENTING: nama paket di bawah ditulis dari ingatan, tanpa bisa dicek ke Play Store. Yang diberi `sure = false`
 * adalah tebakan atau bisa sudah berganti. Tebakan yang salah tidak berbahaya: layar pengaturan hanya menampilkan
 * aplikasi dari daftar ini yang BENAR-BENAR terpasang di HP, dan pengguna bisa menambah aplikasi lain lewat pemilih.
 *
 * Setiap paket di sini HARUS juga ada di <queries> AndroidManifest.xml (dijaga oleh NotifSourcesTest).
 */
data class NotifSource(
    val pkg: String,
    val label: String,
    /** Kata kunci (huruf kecil) untuk mencocokkan nama rekening pengguna, mis. "gopay" cocok dengan rekening "GoPay Saya". */
    val hints: List<String>,
    val sure: Boolean = true
)

object NotifSources {
    val DEFAULT: List<NotifSource> = listOf(
        // Bank
        NotifSource("com.bca", "BCA mobile", listOf("bca")),
        NotifSource("com.bca.mybca.omni.android", "myBCA", listOf("bca", "mybca"), sure = false),
        NotifSource("com.bcadigital.blu", "blu by BCA Digital", listOf("blu", "bca"), sure = false),
        NotifSource("id.co.bri.brimo", "BRImo", listOf("bri", "brimo")),
        NotifSource("id.bmri.livin", "Livin' by Mandiri", listOf("mandiri", "livin")),
        NotifSource("com.bankmandiri.mandirionline", "Mandiri Online", listOf("mandiri"), sure = false),
        NotifSource("src.com.bni", "BNI Mobile Banking", listOf("bni")),
        NotifSource("id.bni.wondr", "wondr by BNI", listOf("bni", "wondr"), sure = false),
        NotifSource("com.btpn.dc", "Jenius", listOf("jenius", "btpn")),
        NotifSource("com.jago.digitalBanking", "Bank Jago", listOf("jago")),
        NotifSource("id.co.seabank.mobile", "SeaBank", listOf("seabank"), sure = false),
        NotifSource("com.seabank.seabank.id", "SeaBank (alternatif)", listOf("seabank"), sure = false),
        NotifSource("com.bnc.finance", "Neo Commerce (neobank)", listOf("neo", "bnc"), sure = false),
        NotifSource("id.co.cimbniaga.mobile.android", "OCTO Mobile CIMB Niaga", listOf("cimb", "octo")),
        NotifSource("net.myinfosys.PermataMobile", "PermataMobile", listOf("permata"), sure = false),
        NotifSource("net.myinfosys.PermataMobileX", "PermataMobile X", listOf("permata"), sure = false),
        NotifSource("id.co.danamon.mobile", "Danamon (D-Bank PRO)", listOf("danamon"), sure = false),
        NotifSource("id.co.bankmega.mmobile", "Bank Mega (M-Smile)", listOf("mega"), sure = false),
        NotifSource("id.co.btn.mobilebanking.android", "BTN Mobile", listOf("btn"), sure = false),
        NotifSource("com.bsm.activity2", "BSI Mobile", listOf("bsi", "syariah")),
        NotifSource("com.muamalat.din", "Muamalat DIN", listOf("muamalat"), sure = false),
        NotifSource("com.ocbc.mobile.id", "OCBC", listOf("ocbc"), sure = false),
        NotifSource("com.maybank.id.m2u", "Maybank M2U ID", listOf("maybank", "m2u"), sure = false),
        NotifSource("com.uob.tmrw.id", "UOB TMRW", listOf("uob", "tmrw"), sure = false),
        NotifSource("id.co.panin.mobilebanking", "Panin Mobile", listOf("panin"), sure = false),
        NotifSource("com.allobank.mobile", "Allo Bank", listOf("allo"), sure = false),
        NotifSource("id.co.bankraya.apps", "Bank Raya", listOf("raya"), sure = false),
        NotifSource("com.aladin.mobile", "Bank Aladin", listOf("aladin"), sure = false),
        NotifSource("id.co.bankdki.jakone", "JakOne Mobile (Bank DKI)", listOf("dki", "jakone"), sure = false),
        NotifSource("id.co.bjb.digicash", "DigiCash (bank bjb)", listOf("bjb", "digicash"), sure = false),
        NotifSource("com.sinarmas.simobi", "Simobi (Bank Sinarmas)", listOf("sinarmas", "simobi"), sure = false),
        // E-wallet dan dompet digital
        NotifSource("id.dana", "DANA", listOf("dana")),
        NotifSource("com.gojek.app", "Gojek / GoPay", listOf("gopay", "gojek")),
        NotifSource("com.gojek.gopay", "GoPay", listOf("gopay"), sure = false),
        NotifSource("ovo.id", "OVO", listOf("ovo")),
        NotifSource("com.shopee.id", "Shopee / ShopeePay", listOf("shopeepay", "shopee")),
        NotifSource("com.telkom.mwallet", "LinkAja", listOf("linkaja")),
        NotifSource("id.flip", "Flip", listOf("flip")),
        NotifSource("com.bca.sakuku", "Sakuku (BCA)", listOf("sakuku", "bca"), sure = false),
        NotifSource("id.co.indomaret.isaku", "iSaku (Indomaret)", listOf("isaku"), sure = false),
        NotifSource("com.indosat.isaku", "i.saku (Indosat)", listOf("isaku", "saku"), sure = false),
        NotifSource("com.doku.wallet", "DOKU Wallet", listOf("doku"), sure = false)
    )

    private val byPkg: Map<String, NotifSource> = DEFAULT.associateBy { it.pkg }

    fun find(pkg: String): NotifSource? = byPkg[pkg]
    fun labelFor(pkg: String): String? = byPkg[pkg]?.label

    /** Kata kunci pencocok rekening untuk paket ini; aplikasi tambahan pengguna memakai nama aplikasinya. */
    fun hintsFor(pkg: String, appLabel: String): List<String> =
        byPkg[pkg]?.hints ?: listOf(normalize(appLabel)).filter { it.length >= 3 }

    private fun normalize(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

    /**
     * Cocokkan nama rekening pengguna dengan kata kunci sumber. Kata kunci pendek (3 huruf atau kurang) harus sama
     * persis dengan satu kata di nama rekening supaya "blu" tidak cocok dengan "Blue Savings". Rekening berisi kata
     * "darurat" tidak pernah dianggap DANA ("Dana Darurat" adalah dana simpanan, bukan dompet DANA).
     * Mengembalikan id rekening pertama yang cocok, atau null (pemanggil memakai rekening bawaan).
     */
    fun pickAccount(accounts: List<Pair<Long, String>>, hints: List<String>): Long? {
        val wanted = hints.map { normalize(it) }.filter { it.isNotEmpty() }
        if (wanted.isEmpty()) return null
        for ((id, name) in accounts) {
            val tokens = name.lowercase().split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
            val compact = normalize(name)
            val hit = wanted.any { h ->
                if (h == "dana" && "darurat" in tokens) false
                else tokens.any { it == h } || (h.length >= 4 && h != "dana" && compact.contains(h))
            }
            if (hit) return id
        }
        return null
    }
}
