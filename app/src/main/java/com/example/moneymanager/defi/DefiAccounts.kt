package com.example.moneymanager.defi

import android.content.Context
import android.content.SharedPreferences

/**
 * DeFi Wallet terpisah per akun DRACK.
 *
 * Data dompet tiap akun disimpan di file SharedPreferences yang SAMA seperti sebelumnya
 * (drack_defi_vault / drack_defi_prefs, tetap dikecualikan dari backup), tetapi setiap kunci diberi awalan
 * `u_<uid>_`. Kunci Keystore juga per akun. Akun lain tidak bisa melihat atau membuka dompet akun ini,
 * dan tanpa login DRACK DeFi Wallet tidak bisa dibuka sama sekali.
 */
object DefiAccounts {
    private const val CLAIMED_BY = "legacy_claimed_by"

    fun prefix(uid: String) = "u_${uid}_"

    /**
     * Migrasi satu kali: dompet lama (sebelum dompet per akun) dipindahkan ke akun pertama yang login.
     * Aman dipanggil berulang kali.
     */
    @Synchronized
    fun claimLegacy(context: Context, uid: String) {
        val app = context.applicationContext
        val vault = app.getSharedPreferences(SecureVault.PREFS, Context.MODE_PRIVATE)
        val store = app.getSharedPreferences(DefiStore.PREFS, Context.MODE_PRIVATE)
        if (vault.contains(CLAIMED_BY)) return
        val p = prefix(uid)
        val legacyVault = vault.all.filterKeys { !it.startsWith("u_") && it != CLAIMED_BY }
        val legacyStore = store.all.filterKeys { !it.startsWith("u_") }
        if (legacyVault.isEmpty() && legacyStore.isEmpty()) { vault.edit().putString(CLAIMED_BY, "-").apply(); return }
        val hasOwn = vault.contains(p + "ct")
        val ve = vault.edit()
        if (!hasOwn && legacyVault.containsKey("ct")) {
            legacyVault.forEach { (k, v) -> ve.putAny(p + k, v) }
            ve.putString(p + SecureVault.KEY_ALIAS, SecureVault.LEGACY_ALIAS) // ciphertext lama memakai kunci Keystore lama
        }
        legacyVault.keys.forEach { ve.remove(it) }
        ve.putString(CLAIMED_BY, uid).commit()
        val se = store.edit()
        if (!hasOwn) legacyStore.forEach { (k, v) -> se.putAny(p + k, v) }
        legacyStore.keys.forEach { se.remove(it) }
        se.commit()
    }

    private fun SharedPreferences.Editor.putAny(k: String, v: Any?) {
        when (v) {
            is String -> putString(k, v)
            is Int -> putInt(k, v)
            is Long -> putLong(k, v)
            is Boolean -> putBoolean(k, v)
            is Float -> putFloat(k, v)
            is Set<*> -> putStringSet(k, v.filterIsInstance<String>().toSet())
        }
    }
}

/** SharedPreferences dengan awalan kunci (satu "ruang" per akun) di atas file yang sama. */
internal class ScopedPrefs(private val base: SharedPreferences, private val prefix: String) : SharedPreferences {
    override fun getAll(): MutableMap<String, *> =
        base.all.filterKeys { it.startsWith(prefix) }.mapKeys { it.key.removePrefix(prefix) }.toMutableMap()
    override fun getString(key: String, defValue: String?): String? = base.getString(prefix + key, defValue)
    override fun getStringSet(key: String, defValues: MutableSet<String>?): MutableSet<String>? = base.getStringSet(prefix + key, defValues)
    override fun getInt(key: String, defValue: Int): Int = base.getInt(prefix + key, defValue)
    override fun getLong(key: String, defValue: Long): Long = base.getLong(prefix + key, defValue)
    override fun getFloat(key: String, defValue: Float): Float = base.getFloat(prefix + key, defValue)
    override fun getBoolean(key: String, defValue: Boolean): Boolean = base.getBoolean(prefix + key, defValue)
    override fun contains(key: String): Boolean = base.contains(prefix + key)
    override fun edit(): SharedPreferences.Editor = ScopedEditor(base.edit())
    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = base.registerOnSharedPreferenceChangeListener(listener)
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = base.unregisterOnSharedPreferenceChangeListener(listener)

    private inner class ScopedEditor(private val e: SharedPreferences.Editor) : SharedPreferences.Editor {
        override fun putString(key: String, value: String?): SharedPreferences.Editor { e.putString(prefix + key, value); return this }
        override fun putStringSet(key: String, values: MutableSet<String>?): SharedPreferences.Editor { e.putStringSet(prefix + key, values); return this }
        override fun putInt(key: String, value: Int): SharedPreferences.Editor { e.putInt(prefix + key, value); return this }
        override fun putLong(key: String, value: Long): SharedPreferences.Editor { e.putLong(prefix + key, value); return this }
        override fun putFloat(key: String, value: Float): SharedPreferences.Editor { e.putFloat(prefix + key, value); return this }
        override fun putBoolean(key: String, value: Boolean): SharedPreferences.Editor { e.putBoolean(prefix + key, value); return this }
        override fun remove(key: String): SharedPreferences.Editor { e.remove(prefix + key); return this }
        /** Hanya menghapus data akun ini, bukan akun lain. */
        override fun clear(): SharedPreferences.Editor { base.all.keys.filter { it.startsWith(prefix) }.forEach { e.remove(it) }; return this }
        override fun commit(): Boolean = e.commit()
        override fun apply() = e.apply()
    }
}
