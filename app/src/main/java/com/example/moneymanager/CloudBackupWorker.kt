package com.example.moneymanager

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/** Cadangan Cloud otomatis tiap 4 jam di latar belakang (butuh internet; tidak jalan bila belum masuk akun). */
class CloudBackupWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result =
        if (CloudBackup.autoBackupRun(applicationContext)) Result.success()
        else if (runAttemptCount < 3) Result.retry() else Result.success()

    companion object {
        private const val NAME = "drack_cloud_backup_auto"

        /** Jadwalkan (on) atau batalkan (off). Aman dipanggil berulang. */
        fun sync(c: Context, on: Boolean) {
            val wm = runCatching { WorkManager.getInstance(c.applicationContext) }.getOrNull() ?: return
            if (!on) { wm.cancelUniqueWork(NAME); return }
            val req = PeriodicWorkRequestBuilder<CloudBackupWorker>(CloudBackup.AUTO_INTERVAL_HOURS, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
                .build()
            wm.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }
}
