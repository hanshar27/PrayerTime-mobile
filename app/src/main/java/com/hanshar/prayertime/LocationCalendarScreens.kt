package com.hanshar.prayertime

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import kotlinx.serialization.SerializationException
import java.io.IOException
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import kotlinx.serialization.json.JsonPrimitive
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.foundation.layout.heightIn

private val hijriMonthNames = listOf(
    "Muharram", "Safar", "Rabiul Awal", "Rabiul Akhir",
    "Jumadil Awal", "Jumadil Akhir", "Rajab", "Sya'ban",
    "Ramadan", "Syawal", "Dzulkaidah", "Dzulhijjah",
)

private fun hijriMonthName(month: Int): String = hijriMonthNames[(month - 1).coerceIn(0, 11)]

/** Contoh: "Jumadil Awal – Jumadil Akhir 1448 H". */
private fun hijriMonthRangeLabel(first: HijriDate, last: HijriDate): String = when {
    first.month == last.month && first.year == last.year ->
        "${hijriMonthName(first.month)} ${first.year} H"
    first.year == last.year ->
        "${hijriMonthName(first.month)} – ${hijriMonthName(last.month)} ${last.year} H"
    else ->
        "${hijriMonthName(first.month)} ${first.year} – ${hijriMonthName(last.month)} ${last.year} H"
}

@Composable
private fun LocLabeled(label: String, content: @Composable () -> Unit) {
    Column {
        Text(label, color = Muted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 6.dp))
        content()
    }
}

@Composable
private fun LocBox(
    borderColor: Color = StrongLine,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(FieldBg, RoundedCornerShape(14.dp))
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        content = content,
    )
}

@Composable
fun CalendarScreen(
    city: String,
    month: YearMonth,
    selectedDate: LocalDate,
    load: MonthLoad?,
    timezone: String,
    hijriAdjustDays: Int,
    onMonth: (YearMonth) -> Unit,
    onSelect: (LocalDate) -> Unit,
    onRetry: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val eventRepository = remember { CalendarEventRepository(context) }
    var showNational by remember { mutableStateOf(true) }
    var showIslamic by remember { mutableStateOf(true) }
    var showSunnah by remember { mutableStateOf(true) }
    var eventLoad by remember { mutableStateOf<CalendarEventLoad?>(null) }
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val zone = remember(timezone) { ZoneId.of(timezone) }
    val today = LocalDate.now(zone)
    val schedule = load?.schedules?.get(selectedDate)
    LaunchedEffect(month.year, hijriAdjustDays) {
        eventLoad = eventRepository.loadYear(month.year, hijriAdjustDays = hijriAdjustDays)
    }
    val monthEvents = eventLoad?.events.orEmpty().filter {
        YearMonth.from(LocalDate.parse(it.eventDate)) == month
    }.filter {
        when (it.category) {
            "National Holiday" -> showNational
            "Islamic Holiday" -> showIslamic
            "Sunnah Fast" -> showSunnah
            else -> false
        }
    }
    val selectedEvents = monthEvents.filter { it.eventDate == selectedDate.toString() }
    val upcomingEvents = monthEvents
        .filter { LocalDate.parse(it.eventDate) >= if (month == YearMonth.from(today)) today else month.atDay(1) }
    val offset = month.atDay(1).dayOfWeek.value % 7
    val cells: List<LocalDate?> = (0 until offset).map { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    val hijriFirst = PrayerRules.hijriDate(month.atDay(1), hijriAdjustDays)
    val hijriLast = PrayerRules.hijriDate(month.atEndOfMonth(), hijriAdjustDays)
    val selectedHijri = PrayerRules.hijriDate(selectedDate, hijriAdjustDays)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.prayer_calendar), color = TextMain, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text(city, color = Muted, fontSize = 12.sp)
        }
        Text(stringResource(R.string.calendar_subtitle), Modifier.padding(top = 4.dp), color = Muted, fontSize = 13.sp)

        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
                .height(56.dp)
                .background(CardBg, RoundedCornerShape(18.dp))
                .border(1.dp, LineColor, RoundedCornerShape(18.dp))
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CalNavButton("‹") { onMonth(month.minusMonths(1)) }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale)), color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(hijriMonthRangeLabel(hijriFirst, hijriLast), color = Pink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            CalNavButton("›") { onMonth(month.plusMonths(1)) }
        }

        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CalFilterChip(stringResource(R.string.national), Holiday, showNational) { showNational = !showNational }
            CalFilterChip(stringResource(R.string.islamic), Green, showIslamic) { showIslamic = !showIslamic }
            CalFilterChip(stringResource(R.string.sunnah), Violet, showSunnah) { showSunnah = !showSunnah }
        }

        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            upcomingEvents.forEach { event ->
                val date = LocalDate.parse(event.eventDate)
                val daysUntil = java.time.temporal.ChronoUnit.DAYS.between(today, date).toInt()
                EventCard(
                    event = event,
                    dateLabel = when {
                        daysUntil == 0 -> stringResource(R.string.today_event)
                        daysUntil > 0 -> pluralStringResource(R.plurals.upcoming_in_days, daysUntil, daysUntil, date.format(DateTimeFormatter.ofPattern("d MMM", locale)))
                        else -> date.format(DateTimeFormatter.ofPattern("d MMM", locale))
                    },
                    accent = if (daysUntil == 0) Pink else calendarMarkerColor(event),
                    highlight = daysUntil == 0,
                    hijriAdjustDays = hijriAdjustDays,
                    onClick = { onSelect(date) },
                )
            }
        }
        eventLoad?.error?.let {
            Text(stringResource(R.string.calendar_events_failed, it), Modifier.padding(top = 6.dp), color = Orange, fontSize = 10.sp)
        }

        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .background(CardBg, RoundedCornerShape(22.dp))
                .border(1.dp, LineColor, RoundedCornerShape(22.dp))
                .padding(12.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(R.string.sunday_short, R.string.monday_short, R.string.tuesday_short, R.string.wednesday_short, R.string.thursday_short, R.string.friday_short, R.string.saturday_short).forEach {
                    Text(stringResource(it), Modifier.weight(1f), color = Muted, textAlign = TextAlign.Center, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            cells.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (week + List(7 - week.size) { null }).forEach { date ->
                        CalDayCell(
                            date = date,
                            hijri = date?.let { PrayerRules.hijriDate(it, hijriAdjustDays) },
                            selected = date == selectedDate,
                            marker = monthEvents.firstOrNull { it.eventDate == date?.toString() },
                            onClick = { date?.let(onSelect) },
                        )
                    }
                }
            }
        }

        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .background(CardBg, RoundedCornerShape(22.dp))
                .border(1.dp, LineColor, RoundedCornerShape(22.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Text(selectedDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", locale)), color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                if (selectedDate == today) {
                    Text(
                        stringResource(R.string.today),
                        Modifier.background(Pink, RoundedCornerShape(999.dp)).padding(horizontal = 8.dp, vertical = 3.dp),
                        color = OnPink,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Text(
                "${selectedHijri.day} ${hijriMonthName(selectedHijri.month)} ${selectedHijri.year} H",
                Modifier.padding(top = 2.dp),
                color = Pink,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            selectedEvents.forEach { event ->
                Text(calendarEventName(event, hijriAdjustDays), Modifier.padding(top = 4.dp), color = calendarMarkerColor(event), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(12.dp))
            if (schedule == null) {
                Text(stringResource(R.string.no_schedule_retry), color = Muted, fontSize = 12.sp)
                TextButton(onClick = onRetry) { Text(stringResource(R.string.retry), color = Pink) }
            } else {
                listOf("Subuh", "Syuruk", "Dzuhur", "Ashar", "Maghrib", "Isya").chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { name ->
                            Column(
                                Modifier
                                    .weight(1f)
                                    .background(FieldBg, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                            ) {
                                Text(prayerName(name), color = Muted, fontSize = 11.sp)
                                Text(schedule.asMap()[name] ?: "--:--", color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(84.dp))
    }
}

@Composable
private fun CalNavButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .background(FieldBg, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = TextMain, fontSize = 18.sp)
    }
}

@Composable
private fun CalFilterChip(label: String, color: Color, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .heightIn(min = 32.dp)
            .background(if (selected) color.copy(alpha = 0.12f) else FieldBg, RoundedCornerShape(999.dp))
            .border(1.dp, if (selected) color else LineColor, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(7.dp).background(color, CircleShape))
        Text(label, color = TextMain, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun RowScope.CalDayCell(
    date: LocalDate?,
    hijri: HijriDate?,
    selected: Boolean,
    marker: CalendarEvent?,
    onClick: () -> Unit,
) {
    val background = when {
        date == null -> Color.Transparent
        selected -> Pink
        else -> FieldBg
    }
    val isHijriFirstDay = hijri?.day == 1 && !selected
    Box(
        Modifier
            .weight(1f)
            .heightIn(min = 50.dp)
            .background(background, RoundedCornerShape(12.dp))
            .then(if (isHijriFirstDay) Modifier.border(1.dp, Pink, RoundedCornerShape(12.dp)) else Modifier)
            .clickable(enabled = date != null, onClick = onClick),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier.padding(top = 6.dp, bottom = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                date?.dayOfMonth?.toString().orEmpty(),
                color = if (selected) OnPink else TextMain,
                fontSize = 14.sp,
                lineHeight = 15.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            )
            if (hijri != null) {
                Text(
                    hijri.day.toString(),
                    Modifier.padding(top = 2.dp),
                    color = if (selected) OnPink else Muted,
                    fontSize = 10.sp,
                    lineHeight = 11.sp,
                )
            }
            Box(
                Modifier
                    .padding(top = 3.dp)
                    .size(5.dp)
                    .background(
                        when {
                            marker == null -> Color.Transparent
                            selected -> OnPink
                            else -> calendarMarkerColor(marker)
                        },
                        CircleShape,
                    ),
            )
        }
    }
}
@Composable
private fun EventCard(
    event: CalendarEvent,
    dateLabel: String,
    accent: Color,
    highlight: Boolean,
    hijriAdjustDays: Int,
    onClick: () -> Unit,
) {
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .width(170.dp)
            .clip(shape)
            .background(if (highlight) NextRowBg else CardBg)
            .border(1.dp, LineColor, shape)
            .drawWithContent {
                drawContent()
                clipRect(right = 3.dp.toPx()) {
                    drawRoundRect(color = accent, cornerRadius = CornerRadius(16.dp.toPx()))
                }
            }
            .clickable(onClick = onClick)
            .padding(start = 15.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
    ) {
        Text(dateLabel.uppercase(locale), color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(calendarEventName(event, hijriAdjustDays), Modifier.padding(top = 2.dp), color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
    }
}

@Composable
private fun calendarMarkerColor(event: CalendarEvent): Color = when (event.category) {
    "National Holiday" -> Holiday
    "Islamic Holiday" -> Green
    else -> Violet
}

@Composable
private fun calendarEventName(event: CalendarEvent, hijriAdjustDays: Int = 0): String {
    if (!event.source.startsWith("generated")) return event.eventName
    val hijriDay = PrayerRules.hijriDate(LocalDate.parse(event.eventDate), hijriAdjustDays).day
    return when (event.eventName) {
        "Tahun Baru Islam" -> stringResource(R.string.event_new_year)
        "Puasa Tasu'a" -> stringResource(R.string.event_tasua)
        "Puasa Asyura" -> stringResource(R.string.event_ashura)
        "Maulid Nabi Muhammad SAW" -> stringResource(R.string.event_mawlid)
        "Isra Mikraj" -> stringResource(R.string.event_isra_miraj)
        "Nisfu Sya'ban" -> stringResource(R.string.event_nisfu_shaban)
        "Awal Ramadhan" -> stringResource(R.string.event_ramadan)
        "Idul Fitri" -> stringResource(R.string.event_eid_fitr)
        "Puasa Arafah" -> stringResource(R.string.event_arafah)
        "Idul Adha" -> stringResource(R.string.event_eid_adha)
        "Puasa Syawal" -> stringResource(R.string.event_shawwal_fast, hijriDay)
        "Puasa Ayyamul Bidh" -> stringResource(R.string.event_ayyamul_bidh, hijriDay)
        "Puasa Senin" -> stringResource(R.string.event_monday_fast)
        "Puasa Kamis" -> stringResource(R.string.event_thursday_fast)
        "Tahun Baru Masehi" -> stringResource(R.string.event_gregorian_new_year)
        "Hari Buruh Internasional" -> stringResource(R.string.event_labor_day)
        "Hari Lahir Pancasila" -> stringResource(R.string.event_pancasila_day)
        "Hari Kemerdekaan Republik Indonesia" -> stringResource(R.string.event_independence_day)
        "Hari Raya Natal" -> stringResource(R.string.event_christmas)
        else -> event.eventName
    }
}

@Composable
private fun calendarEventDescription(event: CalendarEvent, hijriAdjustDays: Int = 0): String {
    if (!event.source.startsWith("generated")) return event.description
    val hijriDay = PrayerRules.hijriDate(LocalDate.parse(event.eventDate), hijriAdjustDays).day
    return when (event.eventName) {
        "Tahun Baru Islam" -> stringResource(R.string.event_new_year_description)
        "Puasa Tasu'a" -> stringResource(R.string.event_tasua_description)
        "Puasa Asyura" -> stringResource(R.string.event_ashura_description)
        "Maulid Nabi Muhammad SAW" -> stringResource(R.string.event_mawlid_description)
        "Isra Mikraj" -> stringResource(R.string.event_isra_miraj_description)
        "Nisfu Sya'ban" -> stringResource(R.string.event_nisfu_shaban_description)
        "Awal Ramadhan" -> stringResource(R.string.event_ramadan_description)
        "Idul Fitri" -> stringResource(R.string.event_eid_fitr_description)
        "Puasa Arafah" -> stringResource(R.string.event_arafah_description)
        "Idul Adha" -> stringResource(R.string.event_eid_adha_description)
        "Puasa Syawal" -> stringResource(R.string.event_shawwal_description)
        "Puasa Ayyamul Bidh" -> stringResource(R.string.event_ayyamul_bidh_description, hijriDay)
        "Puasa Senin" -> stringResource(R.string.event_monday_description)
        "Puasa Kamis" -> stringResource(R.string.event_thursday_description)
        else -> calendarEventName(event, hijriAdjustDays)
    }
}