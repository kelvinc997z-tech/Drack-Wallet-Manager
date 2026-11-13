package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CycleDay
import com.example.data.model.CycleMath
import com.example.data.model.CycleSettings
import com.example.data.model.CycleUiState
import com.example.data.repository.CoupleRepository
import com.example.data.repository.CycleRepository
import com.example.moneymanager.GooseyCenter
import com.example.moneymanager.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Tab Siklus. Catatan harian hanya dibaca/ditulis pemiliknya; ke pasangan hanya ringkasan kecil (bila berbagi dinyalakan).
 * Tanpa Log.*: nilai kesehatan tidak dicatat di log.
 */
class CycleViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = CycleRepository(CoupleRepository(application))
    private val _state = MutableStateFlow(CycleUiState())
    val state: StateFlow<CycleUiState> = _state.asStateFlow()

    private var coupleId: String? = null
    private var partnerUid: String? = null
    private var partnerJob: Job? = null
    private var shareCleaned = false
    private val mutex = Mutex()

    fun bind(coupleId: String?, partnerUid: String?) {
        if (coupleId != this.coupleId || partnerUid != this.partnerUid) {
            this.coupleId = coupleId; this.partnerUid = partnerUid
            partnerJob?.cancel(); partnerJob = null
            _state.update { it.copy(partnerShare = null) }
        }
    }

    private fun msg(e: Throwable, fallback: String) = CoupleRepository.friendlyError(e).message?.takeIf { it.isNotBlank() } ?: fallback

    /** Tab dibuka: muat riwayat 12 bulan + pengaturan dalam satu giliran, lalu perbarui ringkasan bila berbagi menyala. */
    fun open() {
        val cid = coupleId; val pid = partnerUid
        val app = getApplication<Application>()
        com.example.notification.CycleNotifier.rearmIfEnabled(app)
        _state.update { it.copy(partnerNotify = com.example.notification.CycleNotifier.isEnabled(app)) }
        if (partnerJob == null && cid != null && !pid.isNullOrBlank()) {
            partnerJob = viewModelScope.launch { repo.observePartnerShare(cid, pid).collect { s -> _state.update { it.copy(partnerShare = s) } } }
        }
        viewModelScope.launch {
            mutex.withLock {
                val since = LocalDate.now().minusMonths(12).withDayOfMonth(1)
                val days = withContext(Dispatchers.IO) { repo.loadDays(since) }
                val settings = withContext(Dispatchers.IO) { repo.loadSettings() }
                if (days.isSuccess && settings.isSuccess) {
                    _state.update { it.copy(days = days.getOrThrow().associateBy { d -> d.day }, settings = settings.getOrThrow(), loaded = true, loadFailed = false) }
                    if (settings.getOrThrow().shareWithPartner) syncShare()
                } else {
                    _state.update { it.copy(loadFailed = true) }
                    GooseyCenter.toast(msg((days.exceptionOrNull() ?: settings.exceptionOrNull())!!, tr("Gagal memuat data siklus. Coba lagi.")))
                }
            }
        }
    }

    /** Pengingat dari pasangan: pengaturan lokal perangkat ini (tidak menyentuh server). */
    fun setPartnerNotify(on: Boolean) {
        val app = getApplication<Application>()
        val cid = coupleId; val pid = partnerUid; val me = com.example.moneymanager.Supa.currentUser()?.uid
        if (on && (cid == null || pid.isNullOrBlank() || me == null)) return
        com.example.notification.CycleNotifier.setEnabled(app, on, cid, pid, me)
        _state.update { it.copy(partnerNotify = on) }
    }

    /** Keluar dari tab: pastikan tidak ada ringkasan tersisa bila berbagi mati (hanya setelah pengaturan berhasil dimuat). */
    fun leave() {
        val s = _state.value
        if (!s.loaded || s.settings.shareWithPartner || shareCleaned) return
        viewModelScope.launch { mutex.withLock { removeShare() } }
    }

    private suspend fun removeShare(): Boolean {
        val cid = coupleId ?: return true
        val r = withContext(Dispatchers.IO) { repo.deleteShare(cid) }
        if (r.isSuccess) shareCleaned = true
        return r.isSuccess
    }

    /** Tulis ulang ringkasan dari data terkini (atau hapus bila berbagi mati / belum ada data). Dipanggil dalam mutex. */
    private suspend fun syncShare() {
        val cid = coupleId ?: return
        val s = _state.value
        val now = java.time.Instant.now().toString()
        val share = if (s.settings.shareWithPartner) CycleMath.share(CycleMath.forecast(s.days.values, s.settings, LocalDate.now()), LocalDate.now(), now) else null
        val ok = if (share != null) {
            shareCleaned = false
            withContext(Dispatchers.IO) { repo.putShare(cid, share) }.isSuccess
        } else shareCleaned || removeShare()
        if (!ok) GooseyCenter.toast(tr("Ringkasan untuk pasangan belum diperbarui. Akan dicoba lagi saat ada perubahan."))
    }

    private fun write(done: (Boolean) -> Unit, apply: (CycleUiState) -> CycleUiState, op: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            val ok = mutex.withLock {
                val r = withContext(Dispatchers.IO) { op() }
                r.onSuccess { _state.update(apply); syncShare() }
                    .onFailure { GooseyCenter.toast(msg(it, tr("Gagal menyimpan. Coba lagi."))) }
                r.isSuccess
            }
            done(ok)
        }
    }

    fun saveDay(d: CycleDay, done: (Boolean) -> Unit) =
        if (d.isEmpty) deleteDay(d.day, done)
        else write(done, { it.copy(days = it.days + (d.day to d)) }) { repo.saveDay(d) }

    fun deleteDay(day: LocalDate, done: (Boolean) -> Unit) =
        write(done, { it.copy(days = it.days - day) }) { repo.deleteDay(day) }

    fun saveSettings(s: CycleSettings, done: (Boolean) -> Unit) = write(done, { it.copy(settings = s) }) {
        // Berbagi dimatikan: ringkasan dihapus DULU; bila gagal, pengaturan tidak diubah (berbagi tetap tercatat menyala)
        if (!s.shareWithPartner && _state.value.settings.shareWithPartner && !removeShare()) {
            Result.failure(IllegalStateException(tr("Gagal menghapus ringkasan untuk pasangan. Coba lagi.")))
        } else repo.saveSettings(s)
    }

    fun deleteAll(done: (Boolean) -> Unit) = write(done, { it.copy(days = emptyMap(), settings = CycleSettings()) }) {
        if (!removeShare()) Result.failure(IllegalStateException(tr("Gagal menghapus ringkasan untuk pasangan. Coba lagi.")))
        else repo.deleteAll()
    }
}
