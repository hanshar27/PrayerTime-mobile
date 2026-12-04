package com.hanshar.prayertime

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.net.toUri
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime

class PrayerSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val settings = SettingsStore(applicationContext).read()
        val month = YearMonth.now(ZoneId.of(settings.timezone))
        val result = PrayerRepository(applicationContext).loadMonth(settings.cityId, month, force = true)
        if (result.schedules.isEmpty()) Result.retry() else {
            PrayerScheduler.reschedule(applicationContext)
            Result.success()
        }
    }

    companion object { const val WORK_NAME = "prayer-schedule-sync" }
}

object PrayerScheduler {
    const val ACTION_ALARM = "com.hanshar.prayertime.PRAYER_ALARM"
    const val EXTRA_PRAYER = "prayer"
    const val EXTRA_DATE = "date"
    const val EXTRA_TIME = "time"
    const val EXTRA_LANGUAGE = "language"

    fun canScheduleExact(context: Context): Boolean {
        val alarms = context.getSystemService(AlarmManager::class.java)
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
    }

    fun exactAlarmSettingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).setData("package:${context.packageName}".toUri())

    suspend fun reschedule(context: Context) = withContext(Dispatchers.IO) {
        val settings = SettingsStore(context).read()
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val zone = ZoneId.of(settings.timezone)
        val today = LocalDate.now(zone)

        for (offset in 0..8) {
            val date = today.plusDays(offset.toLong())
            val month = YearMonth.from(date)
            val loaded = PrayerRepository(context).loadMonth(settings.cityId, month)
            val schedule = loaded.schedules[date]
            PrayerRules.allPrayerTimes.forEach { prayer ->
                val requestCode = alarmRequestCode(date, prayer)
                val baseIntent = Intent(context, PrayerAlarmReceiver::class.java)
                    .setAction(ACTION_ALARM)
                    .putExtra(EXTRA_PRAYER, prayer)
                    .putExtra(EXTRA_DATE, date.toString())
                    .putExtra(EXTRA_TIME, schedule?.asMap()?.get(prayer))
                    .putExtra(EXTRA_LANGUAGE, settings.language)
                val pending = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    baseIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                if (schedule == null || !settings.notificationsEnabled || prayer !in settings.enabledPrayers ||
                    !canScheduleExact(context)
                ) {
                    alarmManager.cancel(pending)
                    continue
                }
                val time = schedule.asMap()[prayer] ?: run {
                    alarmManager.cancel(pending)
                    return@forEach
                }
                val at = ZonedDateTime.of(date, java.time.LocalTime.parse(time), zone).toInstant().toEpochMilli()
                if (at <= System.currentTimeMillis()) {
                    alarmManager.cancel(pending)
                } else {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
                }
            }
        }
    }

    fun alarmRequestCode(date: LocalDate, prayer: String): Int =
        31 * date.toEpochDay().hashCode() + prayer.hashCode()
}

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayer = intent.getStringExtra(PrayerScheduler.EXTRA_PRAYER) ?: return
        val date = intent.getStringExtra(PrayerScheduler.EXTRA_DATE) ?: return
        val settings = kotlinx.coroutines.runBlocking { SettingsStore(context).read() }
        if (!settings.notificationsEnabled || prayer !in settings.enabledPrayers) return

        val uiContext = context.withAppLocale(settings.language)
        ensureChannel(context, settings.language)
        val notification = android.app.Notification.Builder(uiContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(uiContext.getString(R.string.app_name))
            .setContentText(uiContext.getString(
                R.string.prayer_notification_text,
                prayer,
                intent.getStringExtra(PrayerScheduler.EXTRA_TIME).orEmpty(),
            ))
            .setAutoCancel(true)
            .build()
        context.getSystemService(android.app.NotificationManager::class.java)
            .notify(PrayerScheduler.alarmRequestCode(LocalDate.parse(date), prayer), notification)

        if (settings.audioEnabled && !settings.muted && settings.audioTreeUri != null) {
            context.startForegroundService(
                Intent(context, PrayerAudioService::class.java)
                    .putExtra(PrayerScheduler.EXTRA_PRAYER, prayer)
                    .putExtra(PrayerAudioService.EXTRA_TREE_URI, settings.audioTreeUri)
                    .putExtra(PrayerAudioService.EXTRA_LANGUAGE, settings.language),
            )
        }
    }

    companion object {
        const val CHANNEL_ID = "prayer_times"
        fun ensureChannel(context: Context, language: String? = null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(android.app.NotificationManager::class.java)
                val uiContext = language?.let(context::withAppLocale) ?: context
                manager.createNotificationChannel(
                    android.app.NotificationChannel(
                        CHANNEL_ID,
                        uiContext.getString(R.string.prayer_notifications_channel),
                        android.app.NotificationManager.IMPORTANCE_HIGH,
                    ),
                )
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED)) return
        val pending = goAsync()
        (context.applicationContext as PrayerTimeApplication).applicationScope.launch {
            try {
                PrayerScheduler.reschedule(context.applicationContext)
            } finally {
                pending.finish()
            }
        }
    }
}
