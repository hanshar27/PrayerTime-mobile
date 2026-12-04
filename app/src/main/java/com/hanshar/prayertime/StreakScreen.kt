package com.hanshar.prayertime

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import androidx.compose.foundation.layout.ColumnScope

private enum class StreakTab { PRAYER, DONATION, FAST, RECITATION }

@Composable
fun StreakScreen(
    repository: PrayerRepository,
    settings: AppSettings,
    todaySchedule: PrayerSchedule?,
    tomorrowSubuh: String?,
    onOpenSupportDeveloper: () -> Unit = {},
) {
    var selected by rememberSaveable { mutableStateOf(StreakTab.PRAYER) }
    val zone = remember(settings.timezone) { ZoneId.of(settings.timezone) }
    val today = LocalDate.now(zone)
    var revision by remember { mutableIntStateOf(0) }
    var clockTick by remember { mutableIntStateOf(0) }
    var donationDays by remember { mutableIntStateOf(0) }
    var fastDays by remember { mutableIntStateOf(0) }
    var recitationDays by remember { mutableIntStateOf(0) }
    LaunchedEffect(today, revision) {
        donationDays = consecutiveDays(repository.allValidDonationDates().filter { it <= today }.toSet(), today)
        fastDays = fastStreak(repository.completedFastDates(today), today)
        recitationDays = consecutiveDays(repository.allRecitationDates().filter { it <= today }.toSet(), today)
    }
    LaunchedEffect(today) {
        while (true) {
            delay(30_000)
            clockTick++
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp)) {
        Text(stringResource(R.string.streak_title), color = TextMain, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                Triple(StreakTab.PRAYER, R.string.sholat, null),
                Triple(StreakTab.DONATION, R.string.sedekah_subuh, donationDays),
                Triple(StreakTab.FAST, R.string.puasa_sunnah, fastDays),
                Triple(StreakTab.RECITATION, R.string.tilawah_quran, recitationDays),
            ).forEach { (tab, label, days) ->
                val active = selected == tab
                Box(
                    Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (active) Pink else CardBg, RoundedCornerShape(999.dp))
                        .border(1.dp, if (active) Pink else LineColor, RoundedCornerShape(999.dp))
                        .clickable { selected = tab }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            stringResource(label),
                            color = if (active) OnPink else RowText,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                        )
                        if (days != null && days > 0) {
                            PrayerStreakBadge(days, streakTierColor(days))
                        }
                    }
                }
            }
        }
        Box(Modifier.weight(1f)) {
            when (selected) {
                StreakTab.PRAYER -> PrayerStreakTab(repository, settings, todaySchedule, today, revision, clockTick, tomorrowSubuh) { revision++ }
                StreakTab.DONATION -> DonationStreakTab(repository, settings.timezone, todaySchedule, today, revision, clockTick, onOpenSupportDeveloper = onOpenSupportDeveloper) { revision++ }
                StreakTab.FAST -> FastStreakTab(repository, today, revision) { revision++ }
                StreakTab.RECITATION -> RecitationStreakTab(repository, today, revision) { revision++ }
            }
        }
    }
}

private val HeatmapCellSize = 22.dp

@Composable
private fun ActivityHeatmap(
    title: String,
    levels: Map<LocalDate, Int>,
    today: LocalDate? = null,
    onDayClick: ((LocalDate) -> Unit)? = null,
) {
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val months = levels.keys.map(java.time.YearMonth::from).distinct().sorted()
    val scroll = rememberScrollState()
    LaunchedEffect(scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
    Card(Modifier.fillMaxWidth().padding(top = 8.dp), colors = CardDefaults.cardColors(containerColor = CardBg), border = BorderStroke(1.dp, LineColor), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(10.dp)) {
            Text(stringResource(R.string.heatmap_months, title), color = Muted, fontSize = 11.sp)
            Row(Modifier.fillMaxWidth().padding(top = 7.dp).horizontalScroll(scroll), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                months.forEach { month ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(month.format(java.time.format.DateTimeFormatter.ofPattern("MMM", locale)), color = Muted, fontSize = 9.sp)
                        (1..month.lengthOfMonth()).toList().chunked(7).forEach { week ->
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                week.forEach { day ->
                                    val date = month.atDay(day)
                                    val color = when (levels[date]) {
                                        3 -> Pink
                                        2 -> Violet
                                        1 -> Violet.copy(alpha = 0.4f)
                                        else -> LineColor
                                    }
                                    // Hanya hari yang sudah lewat atau hari ini yang bisa diketuk.
                                    val canOpen = onDayClick != null && today != null && !date.isAfter(today)
                                    Box(
                                        Modifier
                                            .width(HeatmapCellSize)
                                            .height(HeatmapCellSize)
                                            .background(color, RoundedCornerShape(3.dp))
                                            .border(1.dp, StrongLine, RoundedCornerShape(3.dp))
                                            .clickable(enabled = canOpen) { onDayClick?.invoke(date) },
                                    )
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrayerStreakTab(
    repository: PrayerRepository,
    settings: AppSettings,
    schedule: PrayerSchedule?,
    today: LocalDate,
    revision: Int,
    clockTick: Int,
    tomorrowSubuh: String?,
    onChanged: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var records by remember { mutableStateOf<List<PrayerRecord>>(emptyList()) }
    var todayRecords by remember { mutableStateOf<List<PrayerRecord>>(emptyList()) }
    var toast by remember { mutableStateOf<String?>(null) }
    var selectedDay by remember { mutableStateOf<LocalDate?>(null) }
    var selectedSunnah by remember { mutableStateOf<List<SunnahPrayerRecord>>(emptyList()) }
    val zone = remember(settings.timezone) { ZoneId.of(settings.timezone) }
    LaunchedEffect(today, revision, clockTick) {
        val now = LocalDateTime.now(zone)
        if (schedule != null) {
            val existing = repository.prayerRecords(today)
            for (prayer in PrayerRules.obligatoryPrayers) {
                if (existing.any { it.prayer == prayer && (it.completedAt != null || it.status == PrayerStatus.MISSED.name) }) {
                    continue
                }
                val time = schedule.asMap()[prayer] ?: continue
                val scheduled = LocalDateTime.of(today, LocalTime.parse(time))
                if (missedNow(prayer, schedule, today, scheduled, now, tomorrowSubuh)) {
                    repository.putPrayer(PrayerRecord(today.toString(), prayer, scheduled.toString(), null, PrayerStatus.MISSED.name))
                }
            }
        }
        records = repository.allPrayerRecords().filter { LocalDate.parse(it.date) <= today }
        todayRecords = records.filter { it.date == today.toString() }
    }
    val byDate = records.groupBy { LocalDate.parse(it.date) }
    val onTimeCount = records.count { it.status == PrayerStatus.ON_TIME.name }
    val lateCount = records.count { it.status == PrayerStatus.LATE.name }
    val mosqueCount = records.count { it.mosque && it.completedAt != null }
    val currentStreak = currentPerfectPrayerStreak(byDate.mapValues { (_, rows) ->
        rows.associate { it.prayer to runCatching { PrayerStatus.valueOf(it.status.orEmpty()) }.getOrNull() }
    }, today)
    val best = bestPerfectPrayerStreak(byDate)
    val weekStart = today.minusDays(6)
    val week = records.filter { LocalDate.parse(it.date) in weekStart..today }
    val monthly = records.filter { LocalDate.parse(it.date) in today.withDayOfMonth(1)..today }
    val weeklyConsistency = if (week.isEmpty()) 0.0 else week.count { it.status == PrayerStatus.ON_TIME.name } * 100.0 / week.size
    val monthlyConsistency = if (monthly.isEmpty()) 0.0 else monthly.count { it.status == PrayerStatus.ON_TIME.name } * 100.0 / monthly.size
    val now = remember(clockTick, settings.timezone) { LocalDateTime.now(ZoneId.of(settings.timezone)) }
    val inferredMissedToday = if (schedule == null) 0 else PrayerRules.obligatoryPrayers.count { prayer ->
        val time = schedule.asMap()[prayer] ?: return@count false
        val scheduled = LocalDateTime.of(today, LocalTime.parse(time))
        todayRecords.none { it.prayer == prayer && (it.completedAt != null || it.status == PrayerStatus.MISSED.name) } &&
                missedNow(prayer, schedule, today, scheduled, now, tomorrowSubuh)
    }
    val missedCount = records.count { it.status == PrayerStatus.MISSED.name } + inferredMissedToday
    val perfectDays = byDate.filterKeys { it >= today.minusDays(364) }.count { (_, rows) ->
        PrayerRules.perfectPrayerDay(rows.associate {
            it.prayer to runCatching { PrayerStatus.valueOf(it.status.orEmpty()) }.getOrNull()
        })
    }
    val onTimeDatesByPrayer = remember(records) {
        records.filter { it.status == PrayerStatus.ON_TIME.name }
            .groupBy({ it.prayer }, { LocalDate.parse(it.date) })
            .mapValues { it.value.toSet() }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 10.dp)) {
        MetricCard(
            stringResource(R.string.prayer_streak),
            currentStreak,
            best,
            stringResource(R.string.current_streak_value, currentStreak),
            stringResource(R.string.best_value, best),
        )
        Text(stringResource(R.string.todays_completion), Modifier.padding(top = 15.dp, bottom = 7.dp), color = TextMain, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        if (schedule == null) {
            Text(stringResource(R.string.no_schedule_retry), color = Muted, fontSize = 12.sp)
        } else {
            PrayerRules.obligatoryPrayers.forEach { prayer ->
                val time = schedule.asMap()[prayer] ?: return@forEach
                val scheduled = LocalDateTime.of(today, LocalTime.parse(time))
                val now = LocalDateTime.now(ZoneId.of(settings.timezone)).withNano(0)
                val row = todayRecords.firstOrNull { it.prayer == prayer }
                val inferred = when {
                    row?.status != null -> runCatching { PrayerStatus.valueOf(row.status) }.getOrNull()
                    missedNow(prayer, schedule, today, scheduled, now, tomorrowSubuh) -> PrayerStatus.MISSED
                    else -> null
                }
                val canMark = row?.completedAt == null && !now.isBefore(scheduled)
                val statusColor = when (inferred) {
                    PrayerStatus.ON_TIME -> Green
                    PrayerStatus.LATE -> Orange
                    PrayerStatus.MISSED -> Red
                    else -> Muted
                }
                val markedAt = row?.completedAt?.takeIf { it.length >= 16 }?.substring(11, 16)
                val markedSuffix = markedAt?.let { " · " + stringResource(R.string.streak_marked_at, it) }.orEmpty()
                val subtitle = when (inferred) {
                    PrayerStatus.ON_TIME -> stringResource(R.string.on_time_status, time) + markedSuffix
                    PrayerStatus.LATE -> stringResource(R.string.late_status, time) + markedSuffix
                    PrayerStatus.MISSED -> stringResource(R.string.missed_status, time)
                    else -> stringResource(R.string.pending_status, time)
                }
                val segmentLabel = when (inferred) {
                    PrayerStatus.ON_TIME -> stringResource(R.string.dh_on_time)
                    PrayerStatus.LATE -> stringResource(R.string.dh_late)
                    PrayerStatus.MISSED -> stringResource(R.string.dh_missed)
                    else -> if (canMark) stringResource(R.string.mark_as_completed) else stringResource(R.string.not_yet_time)
                }
                Card(
                    Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBg),
                    border = BorderStroke(1.dp, LineColor),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 50.dp).padding(start = 14.dp, end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(prayerName(prayer), color = TextMain, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                val streak = onTimeStreak(
                                    onTimeDates = onTimeDatesByPrayer[prayer].orEmpty(),
                                    today = today,
                                    todayPending = inferred == null,
                                )
                                Spacer(Modifier.width(6.dp))
                                PrayerStreakBadge(streak, streakTierColor(streak))
                            }
                            Text(subtitle, color = statusColor, fontSize = 11.sp)
                        }
                        Row(
                            Modifier.heightIn(min = 30.dp).background(FieldBg, RoundedCornerShape(999.dp)).padding(3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            val mosqueOn = row?.mosque == true
                            Box(
                                Modifier
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (mosqueOn) StrongLine else Color.Transparent)
                                    .clickable(enabled = row?.completedAt != null) {
                                        scope.launch {
                                            row?.let { repository.putPrayer(it.copy(mosque = !mosqueOn)) }
                                            onChanged()
                                        }
                                    }
                                    .padding(horizontal = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    stringResource(R.string.mosque),
                                    color = if (mosqueOn) TextMain else Muted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                )
                            }
                            Box(
                                Modifier
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        when {
                                            inferred != null -> statusColor
                                            canMark -> Pink
                                            else -> Color.Transparent
                                        },
                                    )
                                    .clickable(enabled = canMark) {
                                        scope.launch {
                                            val completed = LocalDateTime.now(ZoneId.of(settings.timezone)).withNano(0)
                                            val status = PrayerRules.prayerStatus(scheduled, completed)
                                            repository.putPrayer(PrayerRecord(today.toString(), prayer, scheduled.toString(), completed.toString(), status.name, row?.mosque ?: false))
                                            toast = status.name
                                            onChanged()
                                        }
                                    }
                                    .padding(horizontal = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    segmentLabel,
                                    color = if (inferred != null || canMark) OnPink else Muted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
            SunnahPrayersSection(
                repository = repository,
                schedule = schedule,
                today = today,
                now = now,
                isyaDoneAt = todayRecords.firstOrNull { it.prayer == "Isya" }
                    ?.completedAt?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() },
                previousIsyaDoneAt = records.firstOrNull { it.date == today.minusDays(1).toString() && it.prayer == "Isya" }
                    ?.completedAt?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() },
                revision = revision,
                onChanged = onChanged,
            )
            toast?.let { Text(stringResource(R.string.recording_saved), Modifier.padding(top = 4.dp), color = Green, fontSize = 11.sp) }
            Spacer(Modifier.height(20.dp))
        }
        Text(
            stringResource(R.string.prayer_statistics_title),
            Modifier.padding(top = 15.dp, bottom = 7.dp),
            color = TextMain,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
        )
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            StatPill(stringResource(R.string.on_time_prayers), onTimeCount, Green, Modifier.weight(1f))
            StatPill(stringResource(R.string.late_prayers), lateCount, Orange, Modifier.weight(1f))
            StatPill(stringResource(R.string.missed_prayers), missedCount, Red, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().padding(top = 7.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            StatPill(stringResource(R.string.mosque_prayers), mosqueCount, Cyan, Modifier.weight(1f))
            StatPill(stringResource(R.string.perfect_days), perfectDays, Amber, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            PercentCard(stringResource(R.string.weekly_consistency), weeklyConsistency, Modifier.weight(1f))
            PercentCard(stringResource(R.string.monthly_consistency), monthlyConsistency, Modifier.weight(1f))
        }
        AchievementsCard(
            R.string.achievements,
            listOf(7, 30, 100, 365, 730),
            maxOf(best, currentStreak),
            R.string.achievement_threshold_days,
        )
        val prayerHeatmap = heatmapDates(today).associateWith { date ->
            val statuses = byDate[date].orEmpty()
            val onTime = statuses.count { it.status == PrayerStatus.ON_TIME.name }
            when {
                onTime == PrayerRules.obligatoryPrayers.size -> 3
                onTime >= 3 -> 2
                statuses.any { it.status in setOf(PrayerStatus.ON_TIME.name, PrayerStatus.LATE.name, PrayerStatus.MISSED.name) } -> 1
                else -> 0
            }
        }
        ActivityHeatmap(
            title = stringResource(R.string.heatmap),
            levels = prayerHeatmap,
            today = today,
            onDayClick = { date ->
                scope.launch {
                    selectedSunnah = repository.sunnahPrayersOn(date)
                    selectedDay = date
                }
            },
        )
        selectedDay?.let { day ->
            val duhaDone = selectedSunnah.firstOrNull { it.prayer == DUHA_KEY }?.completedAt
            val tahajjudDone = selectedSunnah.firstOrNull { it.prayer == TAHAJJUD_KEY }?.completedAt
            DayHistoryDialog(
                date = day,
                records = byDate[day].orEmpty(),
                onDismiss = { selectedDay = null },
                sunnah = listOf(
                    DaySunnahItem(
                        name = stringResource(R.string.sunnah_duha),
                        detail = duhaDone?.let { stringResource(R.string.sunnah_done_at, it.substring(11, 16)) },
                        done = duhaDone != null,
                    ),
                    DaySunnahItem(
                        name = stringResource(R.string.sunnah_tahajjud),
                        detail = tahajjudDone?.let { stringResource(R.string.sunnah_done_at, it.substring(11, 16)) },
                        done = tahajjudDone != null,
                    ),
                ),
            )
        }
    }
}

private fun heatmapDates(today: LocalDate): List<LocalDate> {
    val first = java.time.YearMonth.from(today).minusMonths(11).atDay(1)
    return datesBetween(first, today)
}

private fun datesBetween(first: LocalDate, last: LocalDate): List<LocalDate> {
    if (last.isBefore(first)) return emptyList()
    val dates = mutableListOf<LocalDate>()
    var current = first
    while (!current.isAfter(last)) {
        dates += current
        current = current.plusDays(1)
    }
    return dates
}

@Composable
private fun DonationStreakTab(
    repository: PrayerRepository,
    timezone: String,
    schedule: PrayerSchedule?,
    today: LocalDate,
    revision: Int,
    clockTick: Int,
    onOpenSupportDeveloper: () -> Unit,
    onChanged: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var validDates by remember { mutableStateOf<Set<LocalDate>>(emptySet()) }
    var existing by remember { mutableStateOf<DonationRecord?>(null) }
    var history by remember { mutableStateOf<List<DonationRecord>>(emptyList()) }
    var message by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(today, revision) {
        validDates = repository.allValidDonationDates().filter { it <= today }.toSet()
        existing = repository.donation(today)
        history = repository.recentDonations()
    }
    val week = PrayerRules.weeklyDayConsistency(validDates, today)
    val month = PrayerRules.rollingDayConsistency(validDates, today, 30)
    val timeWindow = schedule?.let { "${it.subuh}–${it.syuruk}" }
    val zone = remember(timezone) { ZoneId.of(timezone) }
    val now = remember(clockTick, zone) { LocalDateTime.now(zone) }
    val current = when {
        today in validDates -> consecutiveDays(validDates, today)
        schedule != null && now.isBefore(LocalDateTime.of(today, LocalTime.parse(schedule.syuruk))) ->
            consecutiveDays(validDates, today)
        else -> 0
    }
    val validNow = schedule?.let {
        PrayerRules.isWithinDonationWindow(
            LocalDateTime.of(today, LocalTime.parse(it.subuh)),
            LocalDateTime.of(today, LocalTime.parse(it.syuruk)),
            now,
        )
    } ?: false
    val outsideWindowMessage = stringResource(R.string.outside_donation_window)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 10.dp)) {
        MetricCard(stringResource(R.string.donation_streak), current, bestConsecutive(validDates), stringResource(R.string.current_streak_value, current), stringResource(R.string.best_value, bestConsecutive(validDates)))
        Card(Modifier.fillMaxWidth().padding(top = 8.dp), colors = CardDefaults.cardColors(containerColor = CardBg), border = BorderStroke(1.dp, LineColor), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(13.dp)) {
                Text(stringResource(R.string.donation_window), color = Muted, fontSize = 11.sp)
                Text(timeWindow ?: "--:--", Modifier.padding(top = 3.dp), color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (existing?.valid == true) stringResource(R.string.recorded_today)
                    else if (validNow) stringResource(R.string.record) + " · " + stringResource(R.string.eligible)
                    else stringResource(R.string.outside_donation_window),
                    Modifier.padding(top = 4.dp),
                    color = if (validNow || existing?.valid == true) Green else Muted,
                    fontSize = 12.sp,
                )
                Button(
                    onClick = {
                        val nowRecord = LocalDateTime.now(zone).withNano(0)
                        scope.launch {
                            val within = schedule?.let {
                                PrayerRules.isWithinDonationWindow(
                                    LocalDateTime.of(today, LocalTime.parse(it.subuh)),
                                    LocalDateTime.of(today, LocalTime.parse(it.syuruk)),
                                    nowRecord,
                                )
                            } ?: false
                            if (within) {
                                repository.putDonation(DonationRecord(today.toString(), nowRecord.toString(), true))
                                message = null
                                onChanged()
                            } else message = outsideWindowMessage
                        }
                    },
                    enabled = validNow && existing?.valid != true,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Pink, contentColor = OnPink, disabledContainerColor = FieldBg, disabledContentColor = Muted),
                    shape = RoundedCornerShape(12.dp),
                ) { Text(stringResource(R.string.record_donation)) }
                Spacer(Modifier.height(8.dp))
                DonationInfoButton(onOpenSupportDeveloper = onOpenSupportDeveloper)
                message?.let { Text(it, color = Red, fontSize = 11.sp) }
            }
        }
        Text(stringResource(R.string.sedekah_subuh) + " · " + stringResource(R.string.statistics), Modifier.padding(top = 16.dp, bottom = 6.dp), color = TextMain, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            StatPill(stringResource(R.string.current_streak), current, Amber, Modifier.weight(1f))
            StatPill(stringResource(R.string.best), bestConsecutive(validDates), Violet, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().padding(top = 7.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            StatPill(stringResource(R.string.total), validDates.size, Green, Modifier.weight(1f))
            PercentCard(stringResource(R.string.weekly_consistency), week, Modifier.weight(1f))
        }
        PercentCard(stringResource(R.string.monthly_consistency), month, Modifier.fillMaxWidth().padding(top = 7.dp))
        AchievementsCard(R.string.achievements, listOf(7, 30, 100, 365, 730), maxOf(current, bestConsecutive(validDates)), R.string.achievement_threshold_days)
        var selectedDay by remember { mutableStateOf<LocalDate?>(null) }
        var selectedDonation by remember { mutableStateOf<DonationRecord?>(null) }
        ActivityHeatmap(
            title = stringResource(R.string.heatmap),
            levels = heatmapDates(today).associateWith { date ->
                when {
                    date in validDates -> 3
                    date.isBefore(today) -> 1
                    else -> 0
                }
            },
            today = today,
            onDayClick = { date ->
                scope.launch {
                    selectedDonation = repository.donation(date)
                    selectedDay = date
                }
            },
        )
        selectedDay?.let { day ->
            val rec = selectedDonation
            DayDetailDialog(
                date = day,
                rows = listOf(
                    DayDetailRow(
                        title = stringResource(R.string.dd_donation_title),
                        subtitle = shortTimeOf(rec?.recordedAt)?.let { stringResource(R.string.dd_recorded_at, it) },
                        label = when {
                            rec == null -> stringResource(R.string.dh_no_record)
                            rec.valid -> stringResource(R.string.dd_recorded)
                            else -> stringResource(R.string.dd_outside_window)
                        },
                        color = when {
                            rec == null -> null
                            rec.valid -> Green
                            else -> Orange
                        },
                    ),
                ),
                onDismiss = { selectedDay = null },
            )
        }
        Text(stringResource(R.string.sedekah_history), Modifier.padding(top = 16.dp, bottom = 6.dp), color = TextMain, fontWeight = FontWeight.Bold)
        HistoryCard(empty = history.isEmpty()) {
            history.forEach { donation ->
                HistoryLine(
                    donation.date,
                    stringResource(R.string.donation_window) + " · " + donation.recordedAt.substringAfter('T').take(5),
                    if (donation.valid) stringResource(R.string.valid) else stringResource(R.string.invalid),
                )
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun HistoryCard(summary: String? = null, empty: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        border = BorderStroke(1.dp, LineColor),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(Modifier.padding(12.dp)) {
            summary?.let { Text(it, color = Muted, fontSize = 12.sp) }
            Column(
                Modifier
                    .padding(top = 6.dp)
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (empty) {
                    Text(stringResource(R.string.history_empty), Modifier.padding(vertical = 8.dp), color = Muted, fontSize = 12.sp)
                } else {
                    content()
                }
            }
        }
    }
}
@Composable
private fun FastStreakTab(
    repository: PrayerRepository,
    today: LocalDate,
    revision: Int,
    onChanged: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    var completed by remember { mutableStateOf<Set<LocalDate>>(emptySet()) }
    var recorded by remember { mutableStateOf<FastRecord?>(null) }
    var history by remember { mutableStateOf<List<FastRecord>>(emptyList()) }
    LaunchedEffect(today, revision) {
        completed = repository.completedFastDates(today)
        recorded = repository.fast(today)
        history = repository.recentFasts()
    }
    val eligible = PrayerRules.sunnahFastEligible(today)
    val current = fastStreak(completed, today)
    val next = PrayerRules.nextEligibleFast(today)
    val hijri = PrayerRules.hijriDate(today)
    val firstTrackedDate = completed.minOrNull() ?: today
    val eligibleSinceTracking = datesBetween(firstTrackedDate, today).count(PrayerRules::sunnahFastEligible)
    val completionRate = if (eligibleSinceTracking == 0) 0.0 else {
        completed.count { it >= firstTrackedDate && it <= today } * 100.0 / eligibleSinceTracking
    }
    val monthlyFasts = completed.count { java.time.YearMonth.from(it) == java.time.YearMonth.from(today) }
    val yearlyFasts = completed.count { it.year == today.year }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 10.dp)) {
        MetricCard(stringResource(R.string.fast_streak), current, bestFastStreak(completed, today), stringResource(R.string.current_streak_value, current), stringResource(R.string.best_value, bestFastStreak(completed, today)))
        Card(Modifier.fillMaxWidth().padding(top = 8.dp), colors = CardDefaults.cardColors(containerColor = CardBg), border = BorderStroke(1.dp, LineColor), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(14.dp)) {
                Text(stringResource(R.string.fast_today), color = Muted, fontSize = 12.sp)
                Text(today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale)), Modifier.padding(top = 3.dp), color = TextMain, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.hijri_date, hijri.day, hijri.month, hijri.year), Modifier.padding(top = 3.dp), color = Pink, fontSize = 12.sp)
                Text(
                    if (eligible) stringResource(R.string.eligible_fast_message) else stringResource(R.string.not_eligible_fast_message),
                    Modifier.padding(top = 7.dp),
                    color = if (eligible) Green else Muted,
                    fontSize = 12.sp,
                )
                if (recorded != null) Text(stringResource(R.string.fast_recorded), Modifier.padding(top = 4.dp), color = Green, fontSize = 12.sp)
                Button(
                    onClick = {
                        scope.launch {
                            repository.putFast(FastRecord(today.toString(), if (hijri.day in 13..15) "AYYAMUL_BIDH" else "WEEKLY", true))
                            onChanged()
                        }
                    },
                    enabled = eligible && recorded == null,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Pink, contentColor = OnPink, disabledContainerColor = FieldBg, disabledContentColor = Muted),
                    shape = RoundedCornerShape(12.dp),
                ) { Text(stringResource(R.string.record_fast)) }
                Text(stringResource(R.string.next_fast) + ": " + next, Modifier.padding(top = 10.dp), color = Muted, fontSize = 12.sp)
            }
        }
        Text(stringResource(R.string.puasa_sunnah) + " · " + stringResource(R.string.statistics), Modifier.padding(top = 16.dp, bottom = 6.dp), color = TextMain, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            StatPill(stringResource(R.string.current_streak), current, Violet, Modifier.weight(1f))
            StatPill(stringResource(R.string.best), bestFastStreak(completed, today), Amber, Modifier.weight(1f))
        }
        StatisticsPair(stringResource(R.string.monthly_fast_count), monthlyFasts, stringResource(R.string.yearly_fast_count), yearlyFasts)
        PercentCard(stringResource(R.string.completion_rate), completionRate, Modifier.fillMaxWidth().padding(top = 8.dp))
        AchievementsCard(R.string.achievements, listOf(4, 10, 25, 50, 100, 250), completed.size, R.string.achievement_threshold_total)
        var selectedDay by remember { mutableStateOf<LocalDate?>(null) }
        var selectedFast by remember { mutableStateOf<FastRecord?>(null) }
        ActivityHeatmap(
            title = stringResource(R.string.heatmap),
            levels = heatmapDates(today).associateWith { date ->
                when {
                    date in completed -> 3
                    date.isBefore(today) && PrayerRules.sunnahFastEligible(date) -> 1
                    else -> 0
                }
            },
            today = today,
            onDayClick = { date ->
                scope.launch {
                    selectedFast = repository.fast(date)
                    selectedDay = date
                }
            },
        )
        selectedDay?.let { day ->
            val rec = selectedFast
            val eligible = PrayerRules.sunnahFastEligible(day)
            DayDetailDialog(
                date = day,
                rows = listOf(
                    DayDetailRow(
                        title = stringResource(R.string.dd_fast_title),
                        subtitle = when (rec?.fastType) {
                            "AYYAMUL_BIDH" -> stringResource(R.string.dd_fast_bidh)
                            "WEEKLY" -> stringResource(R.string.dd_fast_weekly)
                            else -> null
                        },
                        label = when {
                            rec != null && rec.completed -> stringResource(R.string.dh_sunnah_done)
                            rec != null -> stringResource(R.string.dh_sunnah_missed)
                            !eligible -> stringResource(R.string.dd_fast_not_eligible)
                            day.isBefore(today) -> stringResource(R.string.dh_sunnah_missed)
                            else -> stringResource(R.string.dh_no_record)
                        },
                        color = when {
                            rec != null && rec.completed -> Green
                            rec != null || (eligible && day.isBefore(today)) -> Red
                            else -> null
                        },
                    ),
                ),
                onDismiss = { selectedDay = null },
            )
        }
        Text(stringResource(R.string.fasting_history), Modifier.padding(top = 16.dp, bottom = 6.dp), color = TextMain, fontWeight = FontWeight.Bold)
        HistoryCard(empty = history.isEmpty()) {
            history.forEach { fast ->
                val typeLabel = if (fast.fastType == "AYYAMUL_BIDH") stringResource(R.string.fast_type_ayy) else stringResource(R.string.fast_type_weekly)
                HistoryLine(fast.date, typeLabel, stringResource(R.string.completed))
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun RecitationStreakTab(
    repository: PrayerRepository,
    today: LocalDate,
    revision: Int,
    onChanged: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var highestPage by remember { mutableIntStateOf(0) }
    var latest by remember { mutableStateOf<RecitationRecord?>(null) }
    var dates by remember { mutableStateOf<Set<LocalDate>>(emptySet()) }
    var recent by remember { mutableStateOf<List<RecitationRecord>>(emptyList()) }
    var totalSessions by remember { mutableIntStateOf(0) }
    var surah by rememberSaveable { mutableStateOf("") }
    var ayah by rememberSaveable { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(today, revision) {
        highestPage = repository.highestPage()
        latest = repository.latestRecitation(today)
        dates = repository.allRecitationDates().filter { it <= today }.toSet()
        recent = repository.recentRecitations()
        totalSessions = repository.recitationCount()
    }
    // Isi Surah dan Ayat dengan bacaan terakhir yang tercatat, supaya tetap ada setelah tap, pindah tab, atau aplikasi dibuka ulang
    LaunchedEffect(latest) {
        latest?.let { record ->
            surah = record.surahNumber.toString()
            ayah = record.ayah.toString()
        }
    }
    val streak = consecutiveDays(dates, today)
    val best = bestConsecutive(dates)
    val weekly = PrayerRules.weeklyDayConsistency(dates, today)
    val weeklyDays = dates.count { it in today.minusDays(6)..today }
    val validSurah = surah.toIntOrNull()?.takeIf { it in 1..114 }
    val ayahCount = validSurah?.let(PrayerRules::surahAyahCount)
    val pages = validSurah?.let(PrayerRules::surahPageRange)
    val surahPageCache = remember { mutableStateMapOf<Int, List<Int>>() }
    val surahPages = validSurah?.let { surahPageCache[it] }
    val verseNumber = ayah.toIntOrNull()
    val derivedPage = if (surahPages != null && verseNumber != null) surahPages.getOrNull(verseNumber - 1) else null
    LaunchedEffect(validSurah) {
        val number = validSurah ?: return@LaunchedEffect
        if (surahPageCache[number] == null) {
            fetchSurahPages(number)?.let { surahPageCache[number] = it }
        }
    }
    val invalidPageMessage = stringResource(R.string.invalid_page)
    val invalidValuesMessage = stringResource(R.string.enter_reading_values)
    val invalidAyahMessage = stringResource(R.string.ayah_range_error, ayahCount ?: 0)
    val khatamText = "%.1f".format(PrayerRules.khatamPercent(highestPage)) + "%"
    val khatamFraction = (highestPage.toFloat() / PrayerRules.TOTAL_QURAN_PAGES).coerceIn(0f, 1f)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 10.dp)) {
        MetricCard(
            stringResource(R.string.tilawah_streak),
            streak,
            best,
            stringResource(R.string.current_streak_value, streak),
            stringResource(R.string.best_value, best),
        )
        // Input progres
        var showSurahPicker by remember { mutableStateOf(false) }
        Card(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            colors = CardDefaults.cardColors(containerColor = CardBg),
            border = BorderStroke(1.dp, LineColor),
            shape = RoundedCornerShape(20.dp),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(stringResource(R.string.record_progress), color = TextMain, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(stringResource(R.string.surah_number), Modifier.padding(top = 10.dp), color = Muted, fontSize = 12.sp)
                SurahSelector(selected = validSurah, onClick = { showSurahPicker = true })
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StepperField(
                        label = stringResource(R.string.ayah_number),
                        value = verseNumber,
                        min = 1,
                        max = ayahCount,
                        onValue = { ayah = it.toString() },
                        modifier = Modifier.weight(1f),
                    )
                    ReadOnlyField(
                        label = stringResource(R.string.page_number),
                        value = derivedPage?.toString() ?: "–",
                        modifier = Modifier.weight(1f),
                    )
                }
                pages?.let { Text(stringResource(R.string.page_range, it.first, it.last), Modifier.padding(top = 8.dp), color = Muted, fontSize = 11.sp) }
                ayahCount?.let { Text(stringResource(R.string.ayah_count_value, it), Modifier.padding(top = 2.dp), color = Muted, fontSize = 11.sp) }
                if (validSurah != null && surahPages == null) {
                    Text("Loading page data…", Modifier.padding(top = 2.dp), color = Muted, fontSize = 11.sp)
                }
                Button(
                    onClick = {
                        val surahNumber = surah.toIntOrNull()
                        val ayahNumber = ayah.toIntOrNull()
                        val pageNumber = derivedPage
                        val maximumAyahs = surahNumber?.let(PrayerRules::surahAyahCount)
                        if (surahNumber == null || ayahNumber == null || pageNumber == null || maximumAyahs == null) {
                            message = invalidValuesMessage
                        } else if (ayahNumber !in 1..maximumAyahs) {
                            message = invalidAyahMessage
                        } else if (pageNumber !in 1..PrayerRules.TOTAL_QURAN_PAGES) {
                            message = invalidPageMessage
                        } else {
                            scope.launch {
                                repository.putRecitation(RecitationRecord(date = today.toString(), surahNumber = surahNumber, ayah = ayahNumber, page = pageNumber))
                                message = null
                                onChanged()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp).padding(top = 12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Pink, contentColor = OnPink),
                    shape = RoundedCornerShape(14.dp),
                ) { Text(stringResource(R.string.record_progress), color = OnPink, fontWeight = FontWeight.Bold) }
                message?.let { Text(it, Modifier.padding(top = 4.dp), color = Red, fontSize = 11.sp) }
            }
        }
        if (showSurahPicker) {
            SurahPickerDialog(
                selected = validSurah,
                onSelect = { number ->
                    surah = number.toString()
                    ayah = "1"
                    showSurahPicker = false
                },
                onDismiss = { showSurahPicker = false },
            )
        }

        // Progres khatam
        Text(stringResource(R.string.khatam_progress), Modifier.padding(top = 16.dp, bottom = 6.dp), color = TextMain, fontWeight = FontWeight.Bold)
        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CardBg),
            border = BorderStroke(1.dp, LineColor),
            shape = RoundedCornerShape(20.dp),
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    Text(khatamText, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("$highestPage / ${PrayerRules.TOTAL_QURAN_PAGES}", color = Muted, fontSize = 12.sp)
                }
                Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(8.dp).background(FieldBg, RoundedCornerShape(999.dp))) {
                    Box(
                        Modifier
                            .fillMaxWidth(khatamFraction)
                            .fillMaxHeight()
                            .background(
                                Brush.horizontalGradient(listOf(Blue, Violet)),
                                RoundedCornerShape(999.dp),
                            ),
                    )
                }
                Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoLine(
                        stringResource(R.string.last_reading),
                        latest?.let { stringResource(R.string.reading_location, it.surahNumber, it.ayah, it.page) } ?: "-",
                    )
                    Text(stringResource(R.string.weekly_target_value, weeklyDays), color = Muted, fontSize = 12.sp)
                }
            }
        }

        // Statistik
        Text(
            stringResource(R.string.tilawah_quran) + " · " + stringResource(R.string.statistics),
            Modifier.padding(top = 16.dp, bottom = 6.dp),
            color = TextMain,
            fontWeight = FontWeight.Bold,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(stringResource(R.string.current_streak), streak.toString(), Amber, Modifier.weight(1f))
            StatTile(stringResource(R.string.best), best.toString(), Violet, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(stringResource(R.string.total_active_days), dates.size.toString(), Cyan, Modifier.weight(1f))
            StatTile(stringResource(R.string.total_sessions), totalSessions.toString(), TextMain, Modifier.weight(1f))
        }
        StatTile(stringResource(R.string.khatam_progress), khatamText, Pink, Modifier.fillMaxWidth().padding(top = 10.dp))
        PercentCard(stringResource(R.string.weekly_consistency), weekly, Modifier.fillMaxWidth().padding(top = 10.dp))

        // Achievements
        Text(stringResource(R.string.achievements), Modifier.padding(top = 16.dp, bottom = 6.dp), color = TextMain, fontWeight = FontWeight.Bold)
        listOf(30 to "Bronze", 150 to "Silver", 300 to "Gold", 604 to "Diamond").forEach { (threshold, name) ->
            val unlocked = highestPage >= threshold
            Card(
                Modifier.fillMaxWidth().padding(vertical = 3.dp),
                colors = CardDefaults.cardColors(containerColor = CardBg),
                border = BorderStroke(1.dp, LineColor),
                shape = RoundedCornerShape(16.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("$name ($threshold pages)", color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (unlocked) "Unlocked" else "Locked · $highestPage / $threshold",
                        color = if (unlocked) Green else Muted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Heatmap
        var selectedDay by remember { mutableStateOf<LocalDate?>(null) }
        var selectedSessions by remember { mutableStateOf<List<RecitationRecord>>(emptyList()) }
        ActivityHeatmap(
            title = stringResource(R.string.heatmap),
            levels = heatmapDates(today).associateWith { date ->
                when {
                    date in dates -> 3
                    date.isBefore(today) -> 1
                    else -> 0
                }
            },
            today = today,
            onDayClick = { date ->
                scope.launch {
                    selectedSessions = repository.recitationsOn(date)
                    selectedDay = date
                }
            },
        )
        selectedDay?.let { day ->
            val sessions = selectedSessions
            DayDetailDialog(
                date = day,
                rows = if (sessions.isEmpty()) {
                    listOf(DayDetailRow(stringResource(R.string.dd_quran_title), null, stringResource(R.string.dh_no_record), null))
                } else {
                    sessions.mapIndexed { index, session ->
                        DayDetailRow(
                            title = stringResource(R.string.dd_quran_surah_title, QURAN_SURAH_NAMES[session.surahNumber - 1]),
                            subtitle = stringResource(R.string.dd_quran_detail, session.ayah, session.page),
                            label = stringResource(R.string.dd_quran_session, index + 1),
                            color = Green,
                        )
                    }
                },
                onDismiss = { selectedDay = null },
            )
        }

        // Riwayat
        Text(stringResource(R.string.recitation_history), Modifier.padding(top = 16.dp, bottom = 6.dp), color = TextMain, fontWeight = FontWeight.Bold)
        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CardBg),
            border = BorderStroke(1.dp, LineColor),
            shape = RoundedCornerShape(14.dp),
        ) {
            Column(Modifier.padding(12.dp)) {
                Text(stringResource(R.string.session_summary, recent.count { it.date == today.toString() }, latest?.page ?: 0), color = Muted, fontSize = 12.sp)
                Column(
                    Modifier
                        .padding(top = 6.dp)
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    recent.forEach { entry ->
                        HistoryLine(
                            entry.date,
                            stringResource(R.string.reading_location, entry.surahNumber, entry.ayah, entry.page),
                            stringResource(R.string.recorded),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun MetricCard(title: String, current: Int, best: Int, currentLabel: String, bestLabel: String) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = CardBg), border = BorderStroke(1.dp, LineColor), shape = RoundedCornerShape(18.dp)) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Muted, fontSize = 12.sp)
                Text(stringResource(R.string.days_value, current), Modifier.padding(top = 4.dp), color = Pink, fontSize = 30.sp, fontWeight = FontWeight.Black)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(currentLabel, color = Pink, fontSize = 13.sp)
                Text(bestLabel, Modifier.padding(top = 3.dp), color = Muted, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun StatPill(title: String, count: Int, color: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = CardBg), border = BorderStroke(1.dp, LineColor), shape = RoundedCornerShape(13.dp)) {
        Column(Modifier.fillMaxWidth().padding(9.dp)) {
            Text(title, color = Muted, fontSize = 9.sp, maxLines = 1)
            Text(count.toString(), Modifier.padding(top = 3.dp), color = color, fontWeight = FontWeight.Black, fontSize = 24.sp)
        }
    }
}

@Composable
private fun StatTile(title: String, value: String, color: Color, modifier: Modifier) {
    Card(
        modifier,
        colors = CardDefaults.cardColors(containerColor = CardBg),
        border = BorderStroke(1.dp, LineColor),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(title, color = Muted, fontSize = 11.sp)
            Text(value, Modifier.padding(top = 4.dp), color = color, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String, valueColor: Color = TextMain) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Muted, fontSize = 13.sp)
        Text(value, color = valueColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun StatisticsPair(firstLabel: String, firstValue: Int, secondLabel: String, secondValue: Int) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        StatPill(firstLabel, firstValue, Cyan, Modifier.weight(1f))
        StatPill(secondLabel, secondValue, Pink, Modifier.weight(1f))
    }
}

@Composable
private fun HistoryLine(date: String, detail: String, status: String) {
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val formattedDate = LocalDate.parse(date).format(DateTimeFormatter.ofPattern("d MMM yyyy", locale))
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp)
            .background(CardBg, RoundedCornerShape(13.dp))
            .border(1.dp, LineColor, RoundedCornerShape(13.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(formattedDate, color = TextMain, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Text(detail, Modifier.padding(top = 2.dp), color = Muted, fontSize = 10.sp)
        }
        Text(status, Modifier.padding(start = 8.dp), color = Green, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PercentCard(title: String, percent: Double, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = CardBg), border = BorderStroke(1.dp, LineColor), shape = RoundedCornerShape(13.dp)) {
        Column(Modifier.padding(10.dp)) {
            Text(title, color = Muted, fontSize = 10.sp)
            Text(
                stringResource(
                    R.string.percent_value,
                    String.format(java.util.Locale.getDefault(), "%.1f", percent),
                ),
                Modifier.padding(top = 3.dp),
                color = Pink,
                fontWeight = FontWeight.Black,
                fontSize = 22.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun AchievementsCard(title: Int, thresholds: List<Int>, achieved: Int, format: Int) {
    Card(Modifier.fillMaxWidth().padding(top = 8.dp), colors = CardDefaults.cardColors(containerColor = CardBg), border = BorderStroke(1.dp, LineColor), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(10.dp)) {
            Text(stringResource(title), color = Muted, fontSize = 11.sp)
            Row(Modifier.fillMaxWidth().padding(top = 6.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                thresholds.forEach { threshold ->
                    val unlocked = achieved >= threshold
                    Text(
                        stringResource(format, threshold),
                        Modifier.background(if (unlocked) UnlockBg else FieldBg, RoundedCornerShape(10.dp)).padding(horizontal = 8.dp, vertical = 6.dp),
                        color = if (unlocked) Green else Muted,
                        fontSize = 10.sp,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun consecutiveDays(dates: Set<LocalDate>, today: LocalDate): Int {
    var cursor = if (today in dates) today else today.minusDays(1)
    var count = 0
    while (cursor in dates) {
        count++
        cursor = cursor.minusDays(1)
    }
    return count
}

private fun bestConsecutive(dates: Set<LocalDate>): Int {
    var best = 0
    var run = 0
    var previous: LocalDate? = null
    dates.sorted().forEach { date ->
        run = if (previous?.plusDays(1) == date) run + 1 else 1
        best = maxOf(best, run)
        previous = date
    }
    return best
}

private fun fastStreak(completed: Set<LocalDate>, today: LocalDate): Int {
    var cursor = if (PrayerRules.sunnahFastEligible(today) && today in completed) today else today.minusDays(1)
    var count = 0
    while (cursor.isAfter(today.minusYears(10))) {
        if (PrayerRules.sunnahFastEligible(cursor)) {
            if (cursor !in completed) break
            count++
        }
        cursor = cursor.minusDays(1)
    }
    return count
}

private fun bestFastStreak(completed: Set<LocalDate>, today: LocalDate): Int {
    var best = 0
    var run = 0
    var date = completed.minOrNull()?.minusDays(1) ?: today
    while (!date.isAfter(today)) {
        if (PrayerRules.sunnahFastEligible(date)) {
            if (date in completed) {
                run++
                best = maxOf(best, run)
            } else {
                run = 0
            }
        }
        date = date.plusDays(1)
    }
    return best
}

private fun currentPerfectPrayerStreak(
    dayStatuses: Map<LocalDate, Map<String, PrayerStatus?>>,
    today: LocalDate,
): Int {
    fun perfect(date: LocalDate) = dayStatuses[date]?.let(PrayerRules::perfectPrayerDay) == true
    var cursor = if (perfect(today)) today else today.minusDays(1)
    var count = 0
    while (perfect(cursor)) {
        count++
        cursor = cursor.minusDays(1)
    }
    return count
}

private fun bestPerfectPrayerStreak(dayStatuses: Map<LocalDate, List<PrayerRecord>>): Int {
    if (dayStatuses.isEmpty()) return 0
    val first = dayStatuses.keys.minOrNull() ?: return 0
    val last = dayStatuses.keys.maxOrNull() ?: return 0
    var best = 0
    var run = 0
    var date = first
    while (!date.isAfter(last)) {
        val statuses = dayStatuses[date].orEmpty().associate {
            it.prayer to runCatching { PrayerStatus.valueOf(it.status.orEmpty()) }.getOrNull()
        }
        if (PrayerRules.perfectPrayerDay(statuses)) {
            run++
            best = maxOf(best, run)
        } else run = 0
        date = date.plusDays(1)
    }
    return best
}

@Composable
fun streakTierColor(days: Int): Color = when {
    days <= 0 -> Muted
    days >= 200 -> Violet
    days >= 100 -> Pink
    days >= 30 -> Red
    days >= 10 -> Orange
    else -> Amber
}

@Composable
fun StreakFlame(color: Color, modifier: Modifier = Modifier.size(14.dp)) {
    Canvas(modifier) {
        val k = size.minDimension / 24f
        val path = Path().apply {
            moveTo(12f * k, 3f * k)
            cubicTo(13f * k, 6f * k, 16f * k, 8f * k, 16f * k, 12f * k)
            cubicTo(16f * k, 14.2f * k, 14.2f * k, 16f * k, 12f * k, 16f * k)
            cubicTo(9.8f * k, 16f * k, 8f * k, 14.2f * k, 8f * k, 12f * k)
            cubicTo(8f * k, 10f * k, 9f * k, 9f * k, 10f * k, 8f * k)
            cubicTo(10f * k, 10f * k, 11f * k, 11f * k, 12f * k, 11f * k)
            cubicTo(12f * k, 8f * k, 11f * k, 6f * k, 12f * k, 3f * k)
            close()
        }
        drawPath(path, color)
    }
}

@Composable
private fun SurahSelector(selected: Int?, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .background(FieldBg, RoundedCornerShape(14.dp))
            .border(1.dp, StrongLine, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            selected?.let { surahLabel(it) } ?: "Select surah",
            color = if (selected != null) TextMain else Muted,
            fontSize = 15.sp,
        )
        Text("▼", color = Pink, fontSize = 11.sp)
    }
}

@Composable
private fun StepperField(
    label: String,
    value: Int?,
    min: Int?,
    max: Int?,
    onValue: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val base = value ?: min
    val canDecrease = base != null && min != null && base > min
    val canIncrease = base != null && max != null && base < max
    var editing by remember { mutableStateOf(false) }
    Column(modifier) {
        Text(label, color = Muted, fontSize = 12.sp)
        Row(
            Modifier
                .padding(top = 6.dp)
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .background(FieldBg, RoundedCornerShape(14.dp))
                .border(1.dp, StrongLine, RoundedCornerShape(14.dp))
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StepButton("−", canDecrease) { onValue(base!! - 1) }
            Text(
                value?.toString() ?: "–",
                Modifier
                    .weight(1f)
                    .clickable(enabled = max != null) { editing = true },
                color = TextMain,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            StepButton("+", canIncrease) { onValue(base!! + 1) }
        }
    }
    if (editing) {
        NumberInputDialog(
            title = label,
            initial = value?.toString() ?: "",
            onConfirm = { typed ->
                typed.toIntOrNull()?.let { number ->
                    onValue(number.coerceIn(min ?: number, max ?: number))
                }
                editing = false
            },
            onDismiss = { editing = false },
        )
    }
}

@Composable
private fun StepButton(symbol: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, color = if (enabled) Pink else Muted, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ReadOnlyField(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, color = Muted, fontSize = 12.sp)
        Box(
            Modifier
                .padding(top = 6.dp)
                .fillMaxWidth()
                .height(50.dp)
                .background(FieldBg, RoundedCornerShape(14.dp))
                .border(1.dp, StrongLine, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(value, color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun NumberInputDialog(title: String, initial: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBg,
        title = { Text(title, color = TextMain) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.filter(Char::isDigit) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = TextStyle(color = TextMain, fontSize = 16.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextMain,
                    unfocusedTextColor = TextMain,
                    cursorColor = Pink,
                    focusedBorderColor = Pink,
                    unfocusedBorderColor = StrongLine,
                    focusedContainerColor = FieldBg,
                    unfocusedContainerColor = FieldBg,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }) { Text("OK", color = Pink, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Muted) }
        },
    )
}

@Composable
private fun SurahPickerDialog(selected: Int?, onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val keyword = query.trim()
    val filtered = QURAN_SURAH_NAMES.withIndex().filter { (index, name) ->
        keyword.isEmpty() || name.contains(keyword, ignoreCase = true) || (index + 1).toString() == keyword
    }
    Dialog(onDismissRequest = onDismiss) {
        Card(
            Modifier.fillMaxWidth().fillMaxHeight(0.85f),
            colors = CardDefaults.cardColors(containerColor = CardBg),
            border = BorderStroke(1.dp, LineColor),
            shape = RoundedCornerShape(20.dp),
        ) {
            Column(Modifier.fillMaxSize().padding(16.dp)) {
                Text(stringResource(R.string.surah_number), color = TextMain, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    singleLine = true,
                    placeholder = { Text("Search surah", color = Muted) },
                    shape = RoundedCornerShape(14.dp),
                    textStyle = TextStyle(color = TextMain, fontSize = 14.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextMain,
                        unfocusedTextColor = TextMain,
                        cursorColor = Pink,
                        focusedBorderColor = Pink,
                        unfocusedBorderColor = StrongLine,
                        focusedContainerColor = FieldBg,
                        unfocusedContainerColor = FieldBg,
                    ),
                )
                LazyColumn(
                    Modifier.fillMaxWidth().weight(1f).padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(filtered, key = { it.index }) { item ->
                        val number = item.index + 1
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(if (number == selected) NextRowBg else FieldBg, RoundedCornerShape(12.dp))
                                .clickable { onSelect(number) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            Text(
                                surahLabel(number),
                                color = if (number == selected) Pink else TextMain,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

private suspend fun fetchSurahPages(surahNumber: Int): List<Int>? = withContext(Dispatchers.IO) {
    runCatching {
        val connection = URL("https://api.alquran.cloud/v1/surah/$surahNumber").openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            Json { ignoreUnknownKeys = true }.parseToJsonElement(body)
                .jsonObject["data"]!!.jsonObject["ayahs"]!!.jsonArray
                .map { it.jsonObject["page"]!!.jsonPrimitive.int }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()
}

private fun surahLabel(number: Int): String = "%03d. %s".format(number, QURAN_SURAH_NAMES[number - 1])

private val QURAN_SURAH_NAMES = listOf(
    "Al-Fatihah", "Al-Baqarah", "Ali 'Imran", "An-Nisa", "Al-Ma'idah", "Al-An'am",
    "Al-A'raf", "Al-Anfal", "At-Taubah", "Yunus", "Hud", "Yusuf",
    "Ar-Ra'd", "Ibrahim", "Al-Hijr", "An-Nahl", "Al-Isra", "Al-Kahf",
    "Maryam", "Taha", "Al-Anbiya", "Al-Hajj", "Al-Mu'minun", "An-Nur",
    "Al-Furqan", "Asy-Syu'ara", "An-Naml", "Al-Qasas", "Al-'Ankabut", "Ar-Rum",
    "Luqman", "As-Sajdah", "Al-Ahzab", "Saba", "Fatir", "Ya-Sin",
    "As-Saffat", "Sad", "Az-Zumar", "Ghafir", "Fussilat", "Asy-Syura",
    "Az-Zukhruf", "Ad-Dukhan", "Al-Jasiyah", "Al-Ahqaf", "Muhammad", "Al-Fath",
    "Al-Hujurat", "Qaf", "Az-Zariyat", "At-Tur", "An-Najm", "Al-Qamar",
    "Ar-Rahman", "Al-Waqi'ah", "Al-Hadid", "Al-Mujadilah", "Al-Hasyr", "Al-Mumtahanah",
    "As-Saff", "Al-Jumu'ah", "Al-Munafiqun", "At-Tagabun", "At-Talaq", "At-Tahrim",
    "Al-Mulk", "Al-Qalam", "Al-Haqqah", "Al-Ma'arij", "Nuh", "Al-Jinn",
    "Al-Muzzammil", "Al-Muddassir", "Al-Qiyamah", "Al-Insan", "Al-Mursalat", "An-Naba",
    "An-Nazi'at", "'Abasa", "At-Takwir", "Al-Infitar", "Al-Mutaffifin", "Al-Insyiqaq",
    "Al-Buruj", "At-Tariq", "Al-A'la", "Al-Gasyiyah", "Al-Fajr", "Al-Balad",
    "Asy-Syams", "Al-Lail", "Ad-Duha", "Asy-Syarh", "At-Tin", "Al-'Alaq",
    "Al-Qadr", "Al-Bayyinah", "Az-Zalzalah", "Al-'Adiyat", "Al-Qari'ah", "At-Takasur",
    "Al-'Asr", "Al-Humazah", "Al-Fil", "Quraisy", "Al-Ma'un", "Al-Kausar",
    "Al-Kafirun", "An-Nasr", "Al-Lahab", "Al-Ikhlas", "Al-Falaq", "An-Nas",
)