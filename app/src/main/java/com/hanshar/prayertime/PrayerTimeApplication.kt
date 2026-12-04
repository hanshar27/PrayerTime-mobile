package com.hanshar.prayertime

import android.app.Application
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class PrayerTimeApplication : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        PrayerAlarmReceiver.ensureChannel(this)
        enqueueSync()
        applicationScope.launch { PrayerScheduler.reschedule(this@PrayerTimeApplication) }
    }

    fun enqueueSync(hours: Long = 6) {
        val request = PeriodicWorkRequestBuilder<PrayerSyncWorker>(
            hours.coerceAtLeast(1),
            TimeUnit.HOURS,
        ).setConstraints(
            Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build(),
        ).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            PrayerSyncWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }
}
