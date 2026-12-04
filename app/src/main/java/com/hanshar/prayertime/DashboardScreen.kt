package com.hanshar.prayertime

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.heightIn

@Composable
fun DashboardScreen(
    settings: AppSettings,
    load: MonthLoad?,
    yesterdaySchedule: PrayerSchedule?,
    tomorrowSchedule: PrayerSchedule?,
    message: String?,
    onSync: () -> Unit,
) {
    val palette = LocalHansharPalette.current
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val zone = remember(settings.timezone) { ZoneId.of(settings.timezone) }
    var now by remember { mutableStateOf(ZonedDateTime.now(zone)) }
    LaunchedEffect(settings.timezone) {
        while (true) {
            now = ZonedDateTime.now(zone)
            delay(1000)
        }
    }
    val date = now.toLocalDate()
    val schedule = load?.schedules?.get(date)
    val upcoming = schedule?.let { nextPrayer(it, tomorrowSchedule, now.toLocalDateTime()) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.location_value, settings.city, settings.province),
                    color = TextMain,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale)), color = Muted, fontSize = 13.sp)
            }
            Spacer(Modifier.width(12.dp))
            TextButton(
                onClick = onSync,
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .background(CardBg, RoundedCornerShape(999.dp))
                    .border(1.dp, palette.syncBorder, RoundedCornerShape(999.dp)),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
            ) { Text(stringResource(R.string.sync), color = TextMain, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, softWrap = false) }
        }
        Spacer(Modifier.height(16.dp))
        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = palette.heroBg),
            border = BorderStroke(1.dp, Pink.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(24.dp),
        ) {
            Column(Modifier.padding(20.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.next_prayer).uppercase(), color = palette.heroLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.your_location), color = palette.heroLabel, fontSize = 12.sp)
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(upcoming?.first?.let { prayerName(it) } ?: stringResource(R.string.no_schedule), color = palette.heroText, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                    Text(upcoming?.second?.format(DateTimeFormatter.ofPattern("HH:mm")) ?: "--:--", color = palette.heroTime, fontSize = 22.sp)
                }
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.time_remaining), color = palette.heroLabel, fontSize = 12.sp)
                Text(upcoming?.let { formatCountdown(it.second, now) } ?: "––:––:––", color = palette.heroText, fontSize = 38.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                val previous = schedule?.let { previousPrayer(it, yesterdaySchedule, upcoming, date) }
                val progress = if (schedule == null) 0f else progressBetween(previous, upcoming?.second, now.toLocalDateTime())
                Spacer(Modifier.height(10.dp))
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = Pink,
                    trackColor = Color.White.copy(alpha = 0.18f),
                )
                Row(Modifier.fillMaxWidth().padding(top = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(previous?.let { "${prayerName(it.first)} ${it.second.format(DateTimeFormatter.ofPattern("HH:mm"))}" } ?: "", color = palette.heroLabel, fontSize = 10.sp)
                    Text(upcoming?.let { "${prayerName(it.first)} ${it.second.format(DateTimeFormatter.ofPattern("HH:mm"))}" } ?: "", color = palette.heroLabel, fontSize = 10.sp)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InfoCard(
                stringResource(R.string.schedule),
                if (load?.online == true) stringResource(R.string.online) else stringResource(R.string.offline),
                Modifier.weight(1f),
                if (load?.online == true) Green else Orange,
            )
            InfoCard(
                stringResource(R.string.last_sync),
                load?.syncedAtEpochMillis?.let {
                    java.time.Instant.ofEpochMilli(it).atZone(zone).format(DateTimeFormatter.ofPattern("d MMM, HH:mm", locale))
                } ?: "--",
                Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Text(stringResource(R.string.today_prayers), color = TextMain, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(settings.timezone, color = Muted, fontSize = 12.sp)
        }
        Spacer(Modifier.height(10.dp))
        if (schedule == null) {
            EmptySchedule(message, onSync)
        } else {
            listOf("Imsak", "Subuh", "Syuruk", "Dzuhur", "Ashar", "Maghrib", "Isya").forEachIndexed { index, prayer ->
                val isNext = upcoming?.first == prayer
                PrayerRow(prayer, schedule.asMap()[prayer] ?: "--:--", isNext, index)
                Spacer(Modifier.height(6.dp))
            }
        }
        Spacer(Modifier.height(84.dp))
    }
}

@Composable
fun PrayerRow(name: String, time: String, next: Boolean, index: Int) {
    val palette = LocalHansharPalette.current
    val kind = prayerIconKind(index)
    val rowBg = if (next) palette.nextRowBg else CardBg
    Row(
        Modifier.fillMaxWidth()
            .background(rowBg, RoundedCornerShape(16.dp))
            .border(1.dp, if (next) Pink else LineColor, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PrayerIcon(
            kind = kind,
            tint = when {
                kind == PrayerIconKind.Sun -> Amber
                next -> Pink
                index == 2 -> Muted
                else -> palette.rowIcon
            },
            background = rowBg,
        )
        Spacer(Modifier.width(12.dp))
        Text(prayerName(name), Modifier.weight(1f), color = if (next) Pink else TextMain, fontWeight = if (next) FontWeight.Bold else FontWeight.Medium, fontSize = 15.sp)
        if (next) {
            Text(stringResource(R.string.next).uppercase(), Modifier.background(Pink, CircleShape).padding(horizontal = 8.dp, vertical = 4.dp), color = palette.onPink, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.padding(horizontal = 5.dp))
        }
        Text(time, color = if (next) Pink else palette.rowText, fontWeight = FontWeight.SemiBold)
    }
}

enum class PrayerIconKind { Moon, Sunrise, Sun }

// Urutan: 0 Subuh, 1 Syuruk, 2 Dzuhur, 3 Ashar, 4 Maghrib, 5 Isya
fun prayerIconKind(index: Int): PrayerIconKind = when (index) {
    0, 1, 5, 6 -> PrayerIconKind.Moon
    2 -> PrayerIconKind.Sunrise
    else -> PrayerIconKind.Sun
}

@Composable
fun PrayerIcon(kind: PrayerIconKind, tint: Color, background: Color, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier) {
        val s = size.minDimension
        val sw = 1.6.dp.toPx()
        val stroke = Stroke(width = sw, cap = StrokeCap.Round)
        when (kind) {
            PrayerIconKind.Moon -> {
                // Bulan sabit: lingkaran terisi, lalu ditutup lingkaran berwarna latar agar tersisa sabit
                drawCircle(color = tint, radius = s * 0.40f, center = center)
                drawCircle(
                    color = background,
                    radius = s * 0.34f,
                    center = Offset(center.x + s * 0.20f, center.y - s * 0.12f),
                )
            }
            PrayerIconKind.Sun -> {
                drawCircle(color = tint, radius = s * 0.16f, center = center, style = stroke)
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0)
                    val dx = cos(a).toFloat()
                    val dy = sin(a).toFloat()
                    drawLine(
                        color = tint,
                        start = Offset(center.x + dx * s * 0.30f, center.y + dy * s * 0.30f),
                        end = Offset(center.x + dx * s * 0.46f, center.y + dy * s * 0.46f),
                        strokeWidth = sw,
                        cap = StrokeCap.Round,
                    )
                }
            }
            PrayerIconKind.Sunrise -> {
                val horizon = s * 0.68f
                drawArc(
                    color = tint,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(s * 0.25f, s * 0.43f),
                    size = Size(s * 0.5f, s * 0.5f),
                    style = stroke,
                )
                drawLine(tint, Offset(s * 0.08f, horizon), Offset(s * 0.92f, horizon), sw, StrokeCap.Round)
                drawLine(tint, Offset(s * 0.5f, s * 0.12f), Offset(s * 0.5f, s * 0.26f), sw, StrokeCap.Round)
                drawLine(tint, Offset(s * 0.36f, s * 0.22f), Offset(s * 0.5f, s * 0.12f), sw, StrokeCap.Round)
                drawLine(tint, Offset(s * 0.64f, s * 0.22f), Offset(s * 0.5f, s * 0.12f), sw, StrokeCap.Round)
            }
        }
    }
}

@Composable
fun prayerName(name: String): String = when (name) {
    "Imsak" -> stringResource(R.string.imsak)
    "Subuh" -> stringResource(R.string.subuh)
    "Syuruk" -> stringResource(R.string.syuruk)
    "Dzuhur" -> stringResource(R.string.dzuhur)
    "Ashar" -> stringResource(R.string.ashar)
    "Maghrib" -> stringResource(R.string.maghrib)
    else -> stringResource(R.string.isya)
}

@Composable
fun InfoCard(title: String, value: String, modifier: Modifier = Modifier, color: Color = TextMain) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = CardBg), border = BorderStroke(1.dp, LineColor), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text(title, color = Muted, fontSize = 11.sp)
            Text(value, Modifier.padding(top = 4.dp), color = color, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun EmptySchedule(message: String?, onRetry: () -> Unit) {
    val palette = LocalHansharPalette.current
    Card(colors = CardDefaults.cardColors(containerColor = CardBg), border = BorderStroke(1.dp, LineColor), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(message ?: stringResource(R.string.no_schedule_retry), color = Muted, textAlign = TextAlign.Center)
            Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = Pink, contentColor = palette.onPink), modifier = Modifier.padding(top = 8.dp)) {
                Text(stringResource(R.string.retry), color = palette.onPink, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun nextPrayer(
    schedule: PrayerSchedule,
    tomorrowSchedule: PrayerSchedule?,
    now: LocalDateTime,
): Pair<String, LocalDateTime>? {
    PrayerRules.obligatoryPrayers.forEach { name ->
        val time = schedule.asMap()[name] ?: return@forEach
        val candidate = LocalDateTime.of(now.toLocalDate(), LocalTime.parse(time))
        if (!candidate.isBefore(now)) return name to candidate
    }
    val tomorrowSubuh = tomorrowSchedule?.subuh ?: return null
    if (!tomorrowSubuh.matches(Regex("""(?:[01]\d|2[0-3]):[0-5]\d"""))) return null
    return "Subuh" to LocalDateTime.of(now.toLocalDate().plusDays(1), LocalTime.parse(tomorrowSubuh))
}

private fun previousPrayer(
    schedule: PrayerSchedule,
    yesterdaySchedule: PrayerSchedule?,
    upcoming: Pair<String, LocalDateTime>?,
    today: LocalDate,
): Pair<String, LocalDateTime>? {
    val names = PrayerRules.obligatoryPrayers
    val nextIndex = names.indexOf(upcoming?.first)
    if (nextIndex < 0 || upcoming == null) return null
    val previousIndex = if (nextIndex == 0) names.lastIndex else nextIndex - 1
    val previousName = names[previousIndex]
    val previousDate = if (nextIndex == 0) upcoming.second.toLocalDate().minusDays(1) else upcoming.second.toLocalDate()
    val previousSchedule = when (previousDate) {
        today -> schedule
        today.minusDays(1) -> yesterdaySchedule ?: return null
        else -> return null
    }
    val time = previousSchedule.asMap()[previousName] ?: return null
    val date = previousDate
    return previousName to LocalDateTime.of(date, LocalTime.parse(time))
}

private fun progressBetween(
    previous: Pair<String, LocalDateTime>?,
    next: LocalDateTime?,
    now: LocalDateTime,
): Float {
    if (previous == null || next == null) return 0f
    val previousTime = previous.second
    val end = if (next.isBefore(previousTime)) next.plusDays(1) else next
    val current = if (now.isBefore(previousTime)) now.plusDays(1) else now
    val duration = java.time.Duration.between(previousTime, end).seconds
    if (duration <= 0) return 0f
    return (java.time.Duration.between(previousTime, current).seconds.toFloat() / duration).coerceIn(0f, 1f)
}

private fun formatCountdown(target: LocalDateTime, now: ZonedDateTime): String {
    val seconds = (target.atZone(now.zone).toEpochSecond() - now.toEpochSecond()).coerceAtLeast(0)
    return "%02d:%02d:%02d".format(seconds / 3600, seconds % 3600 / 60, seconds % 60)
}