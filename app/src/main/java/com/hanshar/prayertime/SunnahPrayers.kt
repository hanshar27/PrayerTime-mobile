package com.hanshar.prayertime

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn

const val DUHA_KEY = "Duha"
const val TAHAJJUD_KEY = "Tahajjud"

private val HourMinute: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

data class SunnahWindow(val open: LocalDateTime, val close: LocalDateTime) {
    fun isOpen(now: LocalDateTime): Boolean = !now.isBefore(open) && now.isBefore(close)
}

/** Duha: dari waktu Syuruk sampai 15 menit sebelum Dzuhur. */
fun duhaWindow(date: LocalDate, syuruk: LocalTime, dzuhur: LocalTime): SunnahWindow =
    SunnahWindow(
        open = LocalDateTime.of(date, syuruk),
        close = LocalDateTime.of(date, dzuhur).minusMinutes(15),
    )

/**
 * Tahajjud: dari saat Isya dicatat sampai Subuh berikutnya.
 * Null kalau Isya belum dicatat.
 * Catatan: Subuh besok memakai jam Subuh hari ini, karena jadwal besok tidak ada di layar ini.
 */
fun tahajjudWindow(date: LocalDate, isyaDoneAt: LocalDateTime?, subuh: LocalTime): SunnahWindow? {
    if (isyaDoneAt == null) return null
    return SunnahWindow(
        open = isyaDoneAt,
        close = LocalDateTime.of(date.plusDays(1), subuh),
    )
}
private suspend fun sunnahStreak(repository: PrayerRepository, prayer: String, endDate: LocalDate): Int {
    var streak = 0
    var date = endDate
    while (true) {
        val done = repository.sunnahPrayersOn(date).any { it.prayer == prayer && it.completedAt != null }
        if (done) {
            streak++
        } else if (date != endDate) {
            break
        }
        date = date.minusDays(1)
    }
    return streak
}

@Composable
fun SunnahPrayersSection(
    repository: PrayerRepository,
    schedule: PrayerSchedule,
    today: LocalDate,
    now: LocalDateTime,
    isyaDoneAt: LocalDateTime?,
    previousIsyaDoneAt: LocalDateTime?,
    revision: Int,
    onChanged: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val subuh = schedule.asMap()["Subuh"]?.let { LocalTime.parse(it) }
    // Sebelum Subuh, malam tahajjud masih milik malam kemarin.
    val beforeSubuh = subuh != null && now.toLocalTime().isBefore(subuh)
    val nightDate = if (beforeSubuh) today.minusDays(1) else today
    val nightIsyaDoneAt = if (beforeSubuh) previousIsyaDoneAt else isyaDoneAt

    var records by remember { mutableStateOf<List<SunnahPrayerRecord>>(emptyList()) }
    var nightRecords by remember { mutableStateOf<List<SunnahPrayerRecord>>(emptyList()) }
    var duhaStreak by remember { mutableStateOf(0) }
    var tahajjudStreak by remember { mutableStateOf(0) }
    LaunchedEffect(today, nightDate, revision) {
        records = repository.sunnahPrayersOn(today)
        nightRecords = repository.sunnahPrayersOn(nightDate)
        duhaStreak = sunnahStreak(repository, DUHA_KEY, today)
        tahajjudStreak = sunnahStreak(repository, TAHAJJUD_KEY, nightDate)
    }

    val syuruk = schedule.asMap()["Syuruk"]?.let { LocalTime.parse(it) }
    val dzuhur = schedule.asMap()["Dzuhur"]?.let { LocalTime.parse(it) }
    val duha = if (syuruk != null && dzuhur != null) duhaWindow(today, syuruk, dzuhur) else null
    val tahajjud = if (subuh != null) tahajjudWindow(nightDate, nightIsyaDoneAt, subuh) else null
    val duhaDone = records.firstOrNull { it.prayer == DUHA_KEY }?.completedAt
    val tahajjudDone = nightRecords.firstOrNull { it.prayer == TAHAJJUD_KEY }?.completedAt

    val markDuha: () -> Unit = {
        scope.launch {
            repository.putSunnahPrayer(SunnahPrayerRecord(today.toString(), DUHA_KEY, now.withNano(0).toString()))
            onChanged()
        }
    }
    val markTahajjud: () -> Unit = {
        scope.launch {
            repository.putSunnahPrayer(SunnahPrayerRecord(nightDate.toString(), TAHAJJUD_KEY, now.withNano(0).toString()))
            onChanged()
        }
    }

    Text(
        text = stringResource(R.string.sunnah_title),
        modifier = Modifier.padding(top = 15.dp, bottom = 7.dp),
        color = TextMain,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
    )
    SunnahRow(
        name = stringResource(R.string.sunnah_duha),
        window = duha,
        lockedText = stringResource(R.string.sunnah_duha_locked),
        lockedDetail = null,
        doneAt = duhaDone,
        now = now,
        onMark = markDuha,
        streak = duhaStreak,
    )
    SunnahRow(
        name = stringResource(R.string.sunnah_tahajjud),
        window = tahajjud,
        lockedText = stringResource(R.string.sunnah_tahajjud_locked),
        lockedDetail = stringResource(R.string.sunnah_tahajjud_detail),
        doneAt = tahajjudDone,
        now = now,
        onMark = markTahajjud,
        streak = tahajjudStreak,
    )
}

@Composable
private fun SunnahRow(
    name: String,
    window: SunnahWindow?,
    lockedText: String,
    lockedDetail: String?,
    doneAt: String?,
    now: LocalDateTime,
    streak: Int,
    onMark: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)

    val statusText: String
    val statusColor: Color
    val canMark: Boolean
    when {
        doneAt != null -> {
            statusText = stringResource(R.string.sunnah_done_at, doneAt.substring(11, 16))
            statusColor = Green
            canMark = false
        }
        window == null -> {
            statusText = lockedText
            statusColor = Muted
            canMark = false
        }
        window.isOpen(now) -> {
            statusText = stringResource(R.string.sunnah_available_until, window.close.format(HourMinute))
            statusColor = Pink
            canMark = true
        }
        now.isBefore(window.open) -> {
            statusText = stringResource(R.string.sunnah_opens_at, window.open.format(HourMinute))
            statusColor = Muted
            canMark = false
        }
        else -> {
            statusText = stringResource(R.string.sunnah_time_ended)
            statusColor = Red
            canMark = false
        }
    }
    val buttonLabel = when {
        doneAt != null -> stringResource(R.string.sunnah_done)
        canMark -> stringResource(R.string.sunnah_mark_done)
        else -> stringResource(R.string.sunnah_not_yet)
    }
    val windowEnded = doneAt == null && window != null && !window.isOpen(now) && !now.isBefore(window.open)

    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(shape)
            .background(CardBg)
            .border(1.dp, LineColor, shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                if (streak > 0 && !windowEnded) {
                    Spacer(Modifier.width(6.dp))
                    PrayerStreakBadge(streak, streakTierColor(streak))
                }
            }
            if (window == null && lockedDetail != null) {
                Text(
                    text = statusText,
                    modifier = Modifier.padding(top = 2.dp),
                    color = SoftText,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                )
                Text(text = lockedDetail, color = Muted, fontSize = 9.sp)
            } else {
                Text(statusText, color = statusColor, fontSize = 11.sp)
            }
        }
        Box(
            Modifier
                .heightIn(min = 30.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (canMark) Pink else FieldBg)
                .clickable(enabled = canMark, onClick = onMark)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = buttonLabel,
                color = if (canMark) OnPink else Muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}