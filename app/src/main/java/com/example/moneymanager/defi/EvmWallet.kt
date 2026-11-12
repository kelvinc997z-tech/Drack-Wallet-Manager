package com.example.moneymanager.defi


import com.example.moneymanager.tr
import org.web3j.crypto.Bip32ECKeyPair
import org.web3j.crypto.Credentials
import org.web3j.crypto.ECKeyPair
import org.web3j.crypto.Keys
import org.web3j.crypto.MnemonicUtils
import org.web3j.crypto.RawTransaction
import org.web3j.crypto.SignedRawTransaction
import org.web3j.crypto.TransactionDecoder
import org.web3j.crypto.TransactionEncoder
import org.web3j.utils.Numeric
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.security.SecureRandom
import java.text.Normalizer
import java.util.Locale

/**
 * Inti dompet EVM (non-kustodian). Tidak ada kriptografi buatan sendiri:
 * BIP39/BIP32/secp256k1/EIP-1559 memakai web3j + BouncyCastle.
 *
 * Seed phrase standar BIP39 — sama dengan yang dipakai MetaMask, Rainbow, Coinbase Wallet,
 * Trust Wallet, dan dompet lain yang terhubung lewat WAGMI/WalletConnect. Jalur turunan
 * default m/44'/60'/0'/0/{index} (akun 1 = index 0, akun 2 = index 1, dst.).
 */
object EvmWallet {
    val WORD_COUNTS = setOf(12, 15, 18, 21, 24)
    private const val H = Bip32ECKeyPair.HARDENED_BIT

    fun path(index: Int) = "m/44'/60'/0'/0/$index"

    /** Normalisasi BIP39: huruf kecil, satu spasi antar kata, NFKD. */
    fun normalize(input: CharSequence): String {
        val words = input.toString().lowercase(Locale.ROOT).split(Regex("\\s+")).filter { it.isNotEmpty() }
        return Normalizer.normalize(words.joinToString(" "), Normalizer.Form.NFKD)
    }

    fun wordCount(input: CharSequence): Int = input.toString().split(Regex("\\s+")).count { it.isNotEmpty() }

    private val wordSet: Set<String> by lazy { MnemonicUtils.getWords().toHashSet() }

    /** null bila valid, selain itu pesan kesalahan untuk pengguna. */
    fun checkPhrase(normalized: String): String? {
        val words = normalized.split(' ').filter { it.isNotEmpty() }
        if (words.size !in WORD_COUNTS) return tr("Seed phrase harus 12, 15, 18, 21, atau 24 kata (terisi {0}).", words.size)
        val unknown = words.filter { it !in wordSet }
        if (unknown.isNotEmpty()) return tr("Kata tidak ada di daftar BIP39: {0}", unknown.take(3).joinToString(", ")) + if (unknown.size > 3) "…" else ""
        if (!MnemonicUtils.validateMnemonic(normalized)) return tr("Checksum tidak cocok. Periksa ejaan dan urutan kata.")
        return null
    }

    /** Membuat seed phrase baru dari SecureRandom (128 bit = 12 kata, 256 bit = 24 kata). */
    fun newPhrase(words: Int = 12): String {
        require(words == 12 || words == 24)
        val entropy = ByteArray(if (words == 12) 16 else 32)
        SecureRandom().nextBytes(entropy)
        return try { MnemonicUtils.generateMnemonic(entropy) } finally { entropy.fill(0) }
    }

    private fun master(phrase: String, passphrase: String = ""): Bip32ECKeyPair {
        val seed = MnemonicUtils.generateSeed(phrase, passphrase)
        return try { Bip32ECKeyPair.generateKeyPair(seed) } finally { seed.fill(0) }
    }

    private fun child(master: Bip32ECKeyPair, index: Int): Bip32ECKeyPair =
        Bip32ECKeyPair.deriveKeyPair(master, intArrayOf(44 or H, 60 or H, 0 or H, 0, index))

    fun keyAt(phrase: String, index: Int): ECKeyPair = child(master(phrase), index)

    /** Alamat untuk beberapa akun pertama — dipakai saat impor untuk memilih akun yang cocok. */
    fun addresses(phrase: String, count: Int): List<String> {
        val m = master(phrase)
        return (0 until count).map { addressOf(child(m, it)) }
    }

    fun addressOf(key: ECKeyPair): String = Keys.toChecksumAddress(Keys.getAddress(key.publicKey))

    sealed interface AddressCheck {
        data class Valid(val checksummed: String) : AddressCheck
        data class Invalid(val message: String) : AddressCheck
    }

    private val HEX40 = Regex("^0x[0-9a-fA-F]{40}$")

    /** Validasi alamat tujuan, termasuk checksum EIP-55 bila hurufnya campuran besar-kecil. */
    fun checkAddress(input: String): AddressCheck {
        val s = input.trim()
        if (!HEX40.matches(s)) return AddressCheck.Invalid(tr("Alamat harus diawali 0x dan berisi 40 karakter heksadesimal."))
        val body = s.substring(2)
        val checksummed = Keys.toChecksumAddress(s)
        val mixed = body.any { it.isUpperCase() } && body.any { it.isLowerCase() }
        if (mixed && checksummed != s) return AddressCheck.Invalid(tr("Checksum alamat tidak cocok, kemungkinan salah ketik."))
        if (body.all { it == '0' }) return AddressCheck.Invalid(tr("Alamat nol tidak boleh dipakai (dana akan hilang)."))
        return AddressCheck.Valid(checksummed)
    }

    /** "0,05" / "0.05" → wei. null bila tidak valid. Tanpa float sama sekali. */
    fun parseAmount(input: String, decimals: Int = 18): BigInteger? {
        val s = input.trim().replace(',', '.')
        if (s.isEmpty() || !Regex("^\\d*\\.?\\d*$").matches(s) || s == ".") return null
        val bd = try { BigDecimal(s) } catch (_: NumberFormatException) { return null }
        if (bd.signum() <= 0 || bd.scale() > decimals) return null
        return bd.movePointRight(decimals).toBigIntegerExact()
    }

    fun toDecimal(wei: BigInteger, decimals: Int = 18): BigDecimal = BigDecimal(wei).movePointLeft(decimals)

    fun format(wei: BigInteger, decimals: Int = 18, maxFraction: Int = 6): String {
        val d = toDecimal(wei, decimals).setScale(maxFraction, RoundingMode.DOWN).stripTrailingZeros()
        val plain = if (d.signum() == 0) "0" else d.toPlainString()
        val parts = plain.split('.')
        val int = parts[0].reversed().chunked(3).joinToString(".").reversed()
        return if (parts.size > 1) "$int,${parts[1]}" else int
    }

    /** Biaya gas: EIP-1559 (maxFee/priority) atau legacy (gasPrice, dengan replay-protection EIP-155). */
    data class GasQuote(
        val gasLimit: BigInteger,
        val eip1559: Boolean,
        val maxFeePerGas: BigInteger,
        val maxPriorityFeePerGas: BigInteger,
    ) {
        /** Biaya maksimum yang mungkin dipotong (gasLimit × maxFee). Biaya nyata biasanya lebih kecil. */
        val maxCost: BigInteger get() = gasLimit * maxFeePerGas
    }

    /**
     * Menandatangani transfer koin native. Mengembalikan raw tx 0x… yang siap dikirim.
     * Setelah ditandatangani, transaksi didekode ulang dan pengirimnya diverifikasi (self-check).
     */
    fun signTransfer(key: ECKeyPair, chainId: Long, nonce: BigInteger, to: String, value: BigInteger, gas: GasQuote): String {
        val raw = if (gas.eip1559) {
            RawTransaction.createEtherTransaction(chainId, nonce, gas.gasLimit, to, value, gas.maxPriorityFeePerGas, gas.maxFeePerGas)
        } else {
            RawTransaction.createEtherTransaction(nonce, gas.maxFeePerGas, gas.gasLimit, to, value)
        }
        val creds = Credentials.create(key)
        val signed = if (gas.eip1559) TransactionEncoder.signMessage(raw, creds) else TransactionEncoder.signMessage(raw, chainId, creds)
        val hex = Numeric.toHexString(signed)
        verifySigned(hex, expectedFrom = creds.address, to = to, value = value, chainId = chainId)
        return hex
    }

    private fun verifySigned(hex: String, expectedFrom: String, to: String, value: BigInteger, chainId: Long) {
        val decoded = TransactionDecoder.decode(hex)
        check(decoded is SignedRawTransaction) { tr("Transaksi tidak tertandatangani") }
        check(decoded.from.equals(expectedFrom, ignoreCase = true)) { tr("Verifikasi tanda tangan gagal") }
        check(decoded.to.equals(to, ignoreCase = true)) { tr("Alamat tujuan berubah saat penandatanganan") }
        check(decoded.value == value) { tr("Nominal berubah saat penandatanganan") }
        decoded.chainId?.let { check(it == chainId) { tr("Chain ID tidak cocok") } }
    }

    /** Hash transaksi (keccak256 dari raw tx) — dipakai untuk memeriksa respons RPC. */
    fun txHash(rawHex: String): String = Numeric.toHexString(org.web3j.crypto.Hash.sha3(Numeric.hexStringToByteArray(rawHex)))
}
