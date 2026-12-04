package com.hanshar.prayertime

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Jumlah hari berturut-turut sholat ini dikerjakan tepat waktu (on-time), dihitung mundur.
 *
 * - Jika hari ini sudah on-time, hitungan mulai dari hari ini.
 * - Jika hari ini belum dikerjakan dan belum waktunya (todayPending = true),
 *   streak tidak diputus, hitungan mulai dari kemarin.
 * - Jika hari ini terlewat atau terlambat, streak putus (0 untuk hari ini).
 */
fun onTimeStreak(onTimeDates: Set<LocalDate>, today: LocalDate, todayPending: Boolean): Int {
    val start = when {
        today in onTimeDates -> today
        todayPending -> today.minusDays(1)
        else -> return 0
    }
    var day = start
    var count = 0
    while (day in onTimeDates) {
        count++
        day = day.minusDays(1)
    }
    return count
}

/** Ikon api kecil + angka streak di samping nama sholat. Tidak tampil jika 0. */
@Composable
fun PrayerStreakBadge(days: Int, color: Color) {
    if (days <= 0) return
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Default.Whatshot,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = days.toString(),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = color,
        )
    }
}
fun completionPrayerLabel(prayer: String): String = when (prayer) {
    "Subuh" -> "Fajr"
    "Dzuhur" -> "Dhuhr"
    "Ashar" -> "Asr"
    "Maghrib" -> "Maghrib"
    "Isya" -> "Isha"
    else -> prayer
}
/**
 * Missed jika sholat ini belum dikerjakan dan waktu sholat berikutnya sudah masuk.
 * Untuk Isya (sholat terakhir) tetap memakai aturan PrayerRules.isMissed.
 */
fun missedNow(
    prayer: String,
    schedule: PrayerSchedule,
    date: LocalDate,
    scheduled: LocalDateTime,
    now: LocalDateTime,
    tomorrowSubuh: String? = null,
): Boolean {
    val order = PrayerRules.obligatoryPrayers
    val index = order.indexOf(prayer)
    val nextName = if (index >= 0) order.getOrNull(index + 1) else null
    if (nextName == null) {
        val subuhBesok = tomorrowSubuh ?: return false
        return !now.isBefore(LocalDateTime.of(date.plusDays(1), LocalTime.parse(subuhBesok)))
    }
    val nextTime = schedule.asMap()[nextName] ?: return PrayerRules.isMissed(scheduled, now)
    return !now.isBefore(LocalDateTime.of(date, LocalTime.parse(nextTime)))
}
