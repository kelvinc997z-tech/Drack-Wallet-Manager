package com.example.moneymanager.defi

import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tombol "Bayar di DRACK Wallet" di checkout: drackwallet://pay/<ID tagihan>. Tautan hanya membawa ID.
 * Toko, nominal, dan alamat selalu dibaca ulang dari pay.drackpay.online, dan membuka tautan tidak pernah mengirim dana.
 */
object DrackPayLink {
    private val pattern = Regex("drackwallet://pay/(0x[a-f0-9]{64})")
    private val _pending = MutableStateFlow<String?>(null)
    val pending: StateFlow<String?> = _pending.asStateFlow()

    fun parse(link: String): String? = pattern.matchEntire(link)?.groupValues?.get(1)

    fun handle(intent: Intent?): Boolean {
        if (intent == null || intent.action != Intent.ACTION_VIEW) return false
        // Aplikasi dibuka lagi dari "Aplikasi terbaru": Android mengulang intent lama, jangan buka tagihan yang sama
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return false
        _pending.value = parse(intent.dataString ?: return false) ?: return false
        return true
    }

    fun clear() { _pending.value = null }
}
