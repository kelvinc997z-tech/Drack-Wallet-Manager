package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.bouncycastle.crypto.agreement.ECDHBasicAgreement
import org.bouncycastle.crypto.digests.SHA256Digest
import org.bouncycastle.crypto.ec.CustomNamedCurves
import org.bouncycastle.crypto.generators.ECKeyPairGenerator
import org.bouncycastle.crypto.generators.HKDFBytesGenerator
import org.bouncycastle.crypto.params.ECDomainParameters
import org.bouncycastle.crypto.params.ECKeyGenerationParameters
import org.bouncycastle.crypto.params.ECPrivateKeyParameters
import org.bouncycastle.crypto.params.ECPublicKeyParameters
import org.bouncycastle.crypto.params.HKDFParameters
import org.bouncycastle.util.BigIntegers
import java.math.BigInteger
import org.bouncycastle.crypto.generators.PKCS5S2ParametersGenerator
import org.bouncycastle.crypto.params.KeyParameter
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Enkripsi ujung-ke-ujung obrolan pasangan. Server hanya menyimpan "e1.<idKunci>.<data>".
 *
 * - Kunci: kode obrolan 20 karakter (100 bit) yang dibuat di HP dan diberikan ke pasangan di luar aplikasi.
 *   Kode tidak pernah dikirim ke server. Kunci AES-256 = PBKDF2-HMAC-SHA256(kode, "drack-chat-v1:<coupleId>", 120.000 iterasi).
 * - Pesan: AES-256-GCM, IV acak 12 byte, AAD = coupleId (pesan tidak bisa dipindah ke ruang lain).
 * - Format sama persis dengan web/src/data/chatCrypto.ts (dites silang dengan satu vektor tetap).
 * - Nama pengirim dan waktu tetap terlihat server; isi pesan, stiker, dan catatan transaksi tidak.
 */
object ChatCrypto {
    const val VERSION = "e1"
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private const val CODE_LEN = 20
    private const val ITERATIONS = 120_000

    class Key(val bytes: ByteArray, val id: String)

    /** Isi pesan sebelum dienkripsi. kind: text | sticker | log. */
    data class Payload(val kind: String, val value: String)

    fun newCode(random: SecureRandom = SecureRandom()): String =
        (1..CODE_LEN).map { ALPHABET[random.nextInt(ALPHABET.length)] }.joinToString("").chunked(4).joinToString("-")

    /** Huruf besar tanpa pemisah; null bila bukan kode yang sah. */
    fun normalize(input: String): String? {
        val s = input.uppercase().filter { it in ALPHABET }
        return if (s.length == CODE_LEN) s else null
    }

    fun format(normalized: String): String = normalized.chunked(4).joinToString("-")

    fun deriveKey(code: String, coupleId: String): Key {
        val norm = normalize(code) ?: throw IllegalArgumentException("Kode obrolan tidak valid")
        // BouncyCastle: PBKDF2WithHmacSHA256 bawaan Android baru ada di API 26, minSdk app 24
        val gen = PKCS5S2ParametersGenerator(SHA256Digest()).apply { init(norm.toByteArray(), "drack-chat-v1:$coupleId".toByteArray(), ITERATIONS) }
        val bytes = (gen.generateDerivedParameters(256) as KeyParameter).key
        val id = MessageDigest.getInstance("SHA-256").digest("keyid".toByteArray() + bytes).take(4).joinToString("") { "%02x".format(it) }
        return Key(bytes, id)
    }

    private fun json(p: Payload) = org.json.JSONObject().put("t", p.kind).put("v", p.value).toString()

    fun seal(key: Key, coupleId: String, p: Payload, iv: ByteArray = ByteArray(12).also { SecureRandom().nextBytes(it) }): String {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key.bytes, "AES"), GCMParameterSpec(128, iv))
        c.updateAAD(coupleId.toByteArray())
        val data = iv + c.doFinal(json(p).toByteArray())
        return "$VERSION.${key.id}.${Base64.encodeToString(data, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)}"
    }

    sealed interface Opened {
        data class Ok(val payload: Payload) : Opened
        /** Pesan terenkripsi tapi tidak bisa dibuka: belum ada kunci, kunci berbeda, atau data rusak. */
        data class Locked(val keyId: String?) : Opened
        /** Pesan lama tanpa enkripsi. */
        data class Plain(val body: String) : Opened
    }

    fun isEncrypted(body: String) = body.startsWith("$VERSION.")

    fun open(key: Key?, coupleId: String, body: String): Opened {
        if (!isEncrypted(body)) return Opened.Plain(body)
        val parts = body.split('.', limit = 3)
        if (parts.size != 3) return Opened.Locked(null)
        if (key == null || parts[1] != key.id) return Opened.Locked(parts[1])
        return try {
            val raw = Base64.decode(parts[2], Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, SecretKeySpec(key.bytes, "AES"), GCMParameterSpec(128, raw.copyOfRange(0, 12)))
            c.updateAAD(coupleId.toByteArray())
            val o = org.json.JSONObject(String(c.doFinal(raw, 12, raw.size - 12)))
            Opened.Ok(Payload(o.getString("t"), o.getString("v")))
        } catch (e: Exception) { Opened.Locked(parts[1]) }
    }
}

/**
 * Pertukaran kunci obrolan otomatis antar perangkat pasangan (tanpa mengetik kode). Sama dengan web/src/data/chatKeyExchange.ts.
 *
 * - Tiap perangkat punya pasangan kunci ECDH P-256; kunci publik (65 byte, base64url) ditaruh di tabel `couple_chat_keys`.
 * - Perangkat yang sudah punya kode obrolan membungkusnya untuk kunci publik perangkat lain:
 *   rahasia = ECDH(privatSaya, publikTujuan); kunci bungkus = HKDF-SHA256(rahasia, salt "drack-chat-wrap-v1:<coupleId>", info = publikTujuan || publikPengirim, 32 byte);
 *   amplop = "w1." + base64url(iv(12) || AES-256-GCM(kode 20 huruf, AAD = coupleId)).
 * - Server hanya melihat kunci publik dan amplop; ia hanya bisa membaca kode bila menukar kunci publik secara aktif
 *   (dibandingkan lewat kode keamanan yang sama di kedua HP).
 */
object ChatKeyExchange {
    private val params = CustomNamedCurves.getByName("secp256r1")
    private val domain = ECDomainParameters(params.curve, params.g, params.n, params.h)

    class KeyPair(val d: ByteArray, val pub: ByteArray)

    private fun b64(b: ByteArray) = Base64.encodeToString(b, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    private fun unb64(s: String) = Base64.decode(s, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

    fun pubOf(d: ByteArray): ByteArray = domain.g.multiply(BigInteger(1, d)).normalize().getEncoded(false)

    fun newKeyPair(random: SecureRandom = SecureRandom()): KeyPair {
        val gen = ECKeyPairGenerator().apply { init(ECKeyGenerationParameters(domain, random)) }
        val kp = gen.generateKeyPair()
        val d = BigIntegers.asUnsignedByteArray(32, (kp.private as ECPrivateKeyParameters).d)
        return KeyPair(d, pubOf(d))
    }

    fun encodePub(pub: ByteArray) = b64(pub)

    /** Kunci publik yang sah (titik pada kurva, 65 byte) atau null. */
    fun decodePub(s: String): ByteArray? = runCatching {
        val raw = unb64(s)
        if (raw.size != 65 || raw[0] != 4.toByte()) return null
        val q = params.curve.decodePoint(raw)
        if (q.isInfinity || !q.isValid) return null
        raw
    }.getOrNull()

    private fun wrapKey(myD: ByteArray, myPub: ByteArray, theirPub: ByteArray, recipientPub: ByteArray, senderPub: ByteArray, coupleId: String): ByteArray {
        val agree = ECDHBasicAgreement().apply { init(ECPrivateKeyParameters(BigInteger(1, myD), domain)) }
        val shared = BigIntegers.asUnsignedByteArray(32, agree.calculateAgreement(ECPublicKeyParameters(params.curve.decodePoint(theirPub), domain)))
        val out = ByteArray(32)
        HKDFBytesGenerator(SHA256Digest()).apply { init(HKDFParameters(shared, "drack-chat-wrap-v1:$coupleId".toByteArray(), recipientPub + senderPub)) }.generateBytes(out, 0, 32)
        return out
    }

    /** Bungkus [code] untuk perangkat dengan kunci publik [theirPub]. */
    fun wrap(me: KeyPair, theirPub: ByteArray, coupleId: String, code: String, iv: ByteArray = ByteArray(12).also { SecureRandom().nextBytes(it) }): String {
        val norm = ChatCrypto.normalize(code) ?: throw IllegalArgumentException("Kode obrolan tidak valid")
        val key = wrapKey(me.d, me.pub, theirPub, recipientPub = theirPub, senderPub = me.pub, coupleId = coupleId)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        c.updateAAD(coupleId.toByteArray())
        return "w1." + b64(iv + c.doFinal(norm.toByteArray()))
    }

    /** Buka amplop dari perangkat dengan kunci publik [senderPub]; null bila bukan amplop sah untuk kita. */
    fun unwrap(me: KeyPair, senderPub: ByteArray, coupleId: String, envelope: String): String? = runCatching {
        if (!envelope.startsWith("w1.")) return null
        val raw = unb64(envelope.removePrefix("w1."))
        val key = wrapKey(me.d, me.pub, senderPub, recipientPub = me.pub, senderPub = senderPub, coupleId = coupleId)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, raw.copyOfRange(0, 12)))
        c.updateAAD(coupleId.toByteArray())
        ChatCrypto.normalize(String(c.doFinal(raw, 12, raw.size - 12)))?.let { ChatCrypto.format(it) }
    }.getOrNull()

    /** Kode keamanan pendek (sama di kedua HP bila kode obrolannya sama) untuk dibandingkan lewat tatap muka. */
    fun safetyCode(code: String): String {
        val norm = ChatCrypto.normalize(code) ?: return ""
        return MessageDigest.getInstance("SHA-256").digest("safety-v1:$norm".toByteArray()).take(4).joinToString("") { "%02X".format(it) }.chunked(4).joinToString(" ")
    }
}

/** Menyimpan kode obrolan per ruang di HP, dibungkus kunci AES di Android Keystore (tidak ikut backup). */
object ChatKeyStore {
    private const val PREFS = "drack_chat_keys"
    private const val ALIAS = "drack_chat_wrap_v1"

    private fun wrapKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build())
        }.generateKey()
    }

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun save(c: Context, coupleId: String, code: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, wrapKey()) }
        val blob = cipher.iv + cipher.doFinal(code.toByteArray())
        prefs(c).edit().putString(coupleId, Base64.encodeToString(blob, Base64.NO_WRAP)).apply()
    }

    fun load(c: Context, coupleId: String): String? = runCatching {
        val blob = Base64.decode(prefs(c).getString(coupleId, null) ?: return null, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, wrapKey(), GCMParameterSpec(128, blob.copyOfRange(0, 12))) }
        String(cipher.doFinal(blob, 12, blob.size - 12))
    }.getOrNull()

    fun clearAll(c: Context) = prefs(c).edit().clear().apply()

    private const val PAIR_PREFS = "drack_chat_keypair"

    private fun pairPrefs(c: Context) = c.applicationContext.getSharedPreferences(PAIR_PREFS, Context.MODE_PRIVATE)

    /** Kode ini dibuat otomatis oleh perangkat ini (boleh diganti kode dari perangkat yang barisnya lebih awal bila terjadi fork). */
    fun isAuto(c: Context, coupleId: String): Boolean = pairPrefs(c).getBoolean("auto_$coupleId", false)
    fun setAuto(c: Context, coupleId: String, v: Boolean) = pairPrefs(c).edit().putBoolean("auto_$coupleId", v).apply()

    /** Pengenal acak perangkat ini (satu baris di tabel kunci per perangkat). */
    fun deviceId(c: Context): String {
        val p = pairPrefs(c)
        p.getString("device", null)?.let { return it }
        val id = ByteArray(16).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
        p.edit().putString("device", id).apply()
        return id
    }

    /** Pasangan kunci ECDH perangkat ini; kunci privat dibungkus Keystore, dibuat sekali. */
    fun keyPair(c: Context): ChatKeyExchange.KeyPair {
        val p = pairPrefs(c)
        runCatching {
            val blob = Base64.decode(p.getString("d", null) ?: return@runCatching null, Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, wrapKey(), GCMParameterSpec(128, blob.copyOfRange(0, 12))) }
            val d = cipher.doFinal(blob, 12, blob.size - 12)
            return ChatKeyExchange.KeyPair(d, ChatKeyExchange.pubOf(d))
        }
        val kp = ChatKeyExchange.newKeyPair()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, wrapKey()) }
        p.edit().putString("d", Base64.encodeToString(cipher.iv + cipher.doFinal(kp.d), Base64.NO_WRAP)).apply()
        return kp
    }
}
