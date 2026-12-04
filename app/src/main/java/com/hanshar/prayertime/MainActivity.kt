package com.hanshar.prayertime

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip

enum class ScreenTab { HOME, LOCATION, CALENDAR, STREAK, SETTINGS }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val systemDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = systemDensity.density,
                    fontScale = minOf(systemDensity.fontScale, 1.2f),
                ),
            ) {
                HansharApp()
            }
        }
    }
}

@Composable
private fun HansharApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember { PrayerRepository(context) }
    val settingsStore = remember { SettingsStore(context) }
    var settings by remember { mutableStateOf(AppSettings()) }
    var screen by rememberSaveable { mutableStateOf(ScreenTab.HOME) }
    // Halaman detail dari bagian More di Pengaturan (null = tampilkan Pengaturan)
    var morePage by rememberSaveable { mutableStateOf<MorePage?>(null) }
    var dashboardMonth by remember { mutableStateOf<MonthLoad?>(null) }
    var yesterdaySchedule by remember { mutableStateOf<PrayerSchedule?>(null) }
    var tomorrowSchedule by remember { mutableStateOf<PrayerSchedule?>(null) }
    var calendarMonth by remember { mutableStateOf(YearMonth.now()) }
    var calendarLoad by remember { mutableStateOf<MonthLoad?>(null) }
    var selectedDateText by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var exactAlarmDialog by rememberSaveable { mutableStateOf(false) }
    var localToday by remember { mutableStateOf(LocalDate.now(ZoneId.of(settings.timezone))) }
    var dataLoaded by remember { mutableStateOf(false) }
    val localizedContext = remember(settings.language, context) { context.withAppLocale(settings.language) }
    val localizedConfiguration = remember(localizedContext) { localizedContext.resources.configuration }

    fun loadSchedule(month: YearMonth, force: Boolean, dashboard: Boolean) {
        scope.launch {
            val result = repository.loadMonth(settings.cityId, month, force)
            if (dashboard) dashboardMonth = result else calendarLoad = result
            statusMessage = result.error
            if (result.schedules.isNotEmpty()) PrayerScheduler.reschedule(context)
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        scope.launch {
            val previousInterval = settings.syncIntervalHours
            val previousHijri = settings.hijriAdjustDays
            settings = settingsStore.update(transform)
            if (previousInterval != settings.syncIntervalHours) {
                (context.applicationContext as PrayerTimeApplication).enqueueSync(settings.syncIntervalHours.toLong())
            }
            if (previousHijri != settings.hijriAdjustDays) {
                // Tanggal hari besar Islam bergeser, jadi event tahun sekitar dibuat ulang
                val eventRepository = CalendarEventRepository(context)
                val year = LocalDate.now(ZoneId.of(settings.timezone)).year
                for (y in year - 1..year + 1) {
                    runCatching {
                        eventRepository.loadYear(y, force = true, hijriAdjustDays = settings.hijriAdjustDays)
                    }
                }
            }
            PrayerScheduler.reschedule(context)
        }
    }

    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) statusMessage = localizedContext.getString(R.string.notification_permission_denied)
    }
    val exactPermission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        scope.launch { PrayerScheduler.reschedule(context) }
    }
    val audioFolderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            updateSettings { it.copy(audioTreeUri = uri.toString()) }
        }
    }

    LaunchedEffect(Unit) {
        settings = settingsStore.read()
        val month = YearMonth.now(ZoneId.of(settings.timezone))
        localToday = LocalDate.now(ZoneId.of(settings.timezone))
        dashboardMonth = repository.loadMonth(settings.cityId, month, force = true)
        calendarMonth = month
        calendarLoad = dashboardMonth
        PrayerScheduler.reschedule(context)
        dataLoaded = true
    }
    LaunchedEffect(calendarMonth, settings.cityId, dataLoaded, dashboardMonth) {
        if (!dataLoaded) return@LaunchedEffect
        val currentMonth = YearMonth.from(localToday)
        if (calendarMonth == currentMonth && dashboardMonth != null) {
            calendarLoad = dashboardMonth
        } else {
            calendarLoad = repository.loadMonth(settings.cityId, calendarMonth, force = true)
        }
    }
    LaunchedEffect(settings.timezone, settings.cityId) {
        while (true) {
            val month = YearMonth.now(ZoneId.of(settings.timezone))
            localToday = LocalDate.now(ZoneId.of(settings.timezone))
            if (dashboardMonth?.schedules?.containsKey(localToday) != true) {
                dashboardMonth = repository.loadMonth(settings.cityId, month)
            }
            delay(60_000)
        }
    }
    LaunchedEffect(settings.cityId, localToday, dashboardMonth) {
        val schedules = dashboardMonth?.schedules ?: return@LaunchedEffect
        val yesterday = localToday.minusDays(1)
        val tomorrow = localToday.plusDays(1)
        yesterdaySchedule = schedules[yesterday]
        tomorrowSchedule = schedules[tomorrow]
        val currentMonth = YearMonth.from(localToday)
        if (yesterdaySchedule == null && YearMonth.from(yesterday) != currentMonth) {
            yesterdaySchedule = repository.loadMonth(settings.cityId, YearMonth.from(yesterday)).schedules[yesterday]
        }
        if (tomorrowSchedule == null && YearMonth.from(tomorrow) != currentMonth) {
            tomorrowSchedule = repository.loadMonth(settings.cityId, YearMonth.from(tomorrow)).schedules[tomorrow]
        }
    }

    // Tombol Kembali sistem menutup halaman More dulu, baru keluar dari Pengaturan
    BackHandler(enabled = screen == ScreenTab.SETTINGS && morePage != null) { morePage = null }

    // Tema mengikuti pilihan di Pengaturan. Default gelap.
    HansharTheme(dark = settings.theme != "light") {
        CompositionLocalProvider(
            androidx.compose.ui.platform.LocalContext provides localizedContext,
            androidx.compose.ui.platform.LocalConfiguration provides localizedConfiguration,
        ) {
            Column(Modifier.fillMaxSize().background(ScreenBg).windowInsetsPadding(WindowInsets.systemBars)) {
                Column(Modifier.weight(1f)) {
                    when (screen) {
                        ScreenTab.HOME -> DashboardScreen(
                            settings = settings,
                            load = dashboardMonth,
                            yesterdaySchedule = yesterdaySchedule,
                            tomorrowSchedule = tomorrowSchedule,
                            message = statusMessage,
                            onSync = { loadSchedule(YearMonth.from(localToday), true, true) },
                        )
                        ScreenTab.LOCATION -> LocationScreen(settings, repository) { city, province, timezone ->
                            scope.launch {
                                settings = settingsStore.update {
                                    it.copy(cityId = city.id, city = city.name, province = province, timezone = timezone)
                                }
                                val today = LocalDate.now(ZoneId.of(timezone))
                                localToday = today
                                val month = YearMonth.from(today)
                                calendarMonth = month
                                selectedDateText = today.toString()
                                dashboardMonth = repository.loadMonth(city.id, month, force = true)
                                calendarLoad = dashboardMonth
                                dataLoaded = true
                                (context.applicationContext as PrayerTimeApplication).enqueueSync(settings.syncIntervalHours.toLong())
                                PrayerScheduler.reschedule(context)
                                screen = ScreenTab.HOME
                            }
                        }
                        ScreenTab.CALENDAR -> CalendarScreen(
                            city = settings.city,
                            month = calendarMonth,
                            selectedDate = LocalDate.parse(selectedDateText),
                            load = calendarLoad,
                            timezone = settings.timezone,
                            hijriAdjustDays = settings.hijriAdjustDays,
                            onMonth = {
                                calendarMonth = it
                                val oldDate = LocalDate.parse(selectedDateText)
                                selectedDateText = it.atDay(minOf(oldDate.dayOfMonth, it.lengthOfMonth())).toString()
                            },
                            onSelect = { selectedDateText = it.toString() },
                            onRetry = { loadSchedule(calendarMonth, true, false) },
                        )
                        ScreenTab.STREAK -> StreakScreen(
                            onOpenSupportDeveloper = { morePage = MorePage.DONATE; screen = ScreenTab.SETTINGS },
                            repository = repository,
                            settings = settings,
                            todaySchedule = dashboardMonth?.schedules?.get(localToday),
                            tomorrowSubuh = dashboardMonth?.schedules?.get(localToday.plusDays(1))?.subuh,
                        )
                        ScreenTab.SETTINGS -> {
                            val page = morePage
                            if (page == null) {
                                SettingsScreen(
                                    settings = settings,
                                    onUpdate = ::updateSettings,
                                    onChooseAudio = { audioFolderPicker.launch(null) },
                                    onAllowExactAlarm = {
                                        exactAlarmDialog = false
                                        exactPermission.launch(PrayerScheduler.exactAlarmSettingsIntent(context))
                                    },
                                    onEnableNotifications = {
                                        if (Build.VERSION.SDK_INT >= 33) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        if (Build.VERSION.SDK_INT >= 31 && !PrayerScheduler.canScheduleExact(context)) exactAlarmDialog = true
                                    },
                                    onOpenMore = { morePage = it },
                                )
                            } else {
                                MoreSubPage(
                                    page = page,
                                    onBack = { morePage = null },
                                    onOpen = { morePage = it },
                                )
                            }
                        }
                    }
                }
                BottomNavigation(screen) {
                    morePage = null
                    screen = it
                }
            }

            if (exactAlarmDialog) {
                AlertDialog(
                    onDismissRequest = { exactAlarmDialog = false },
                    title = { Text(stringResource(R.string.allow_exact_alarms)) },
                    text = { Text(stringResource(R.string.exact_alarm_reason)) },
                    confirmButton = {
                        TextButton(onClick = {
                            exactAlarmDialog = false
                            exactPermission.launch(PrayerScheduler.exactAlarmSettingsIntent(context))
                        }) { Text(stringResource(R.string.allow_exact_alarms)) }
                    },
                    dismissButton = { TextButton(onClick = { exactAlarmDialog = false }) { Text(stringResource(R.string.cancel)) } },
                    containerColor = CardBg,
                )
            }
        }
    }
}

@Composable
private fun BottomNavigation(selected: ScreenTab, onSelect: (ScreenTab) -> Unit) {
    val items = listOf(
        Triple(ScreenTab.HOME, R.string.nav_home, Icons.Default.Home),
        Triple(ScreenTab.LOCATION, R.string.nav_location, Icons.Default.LocationOn),
        Triple(ScreenTab.CALENDAR, R.string.nav_calendar, Icons.Default.CalendarMonth),
        Triple(ScreenTab.STREAK, R.string.nav_streak, Icons.Default.Whatshot),
        Triple(ScreenTab.SETTINGS, R.string.nav_settings, Icons.Default.Settings),
    )
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            .background(CardBg, RoundedCornerShape(22.dp))
            .border(1.dp, LineColor, RoundedCornerShape(22.dp))
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { (tab, label, icon) ->
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelect(tab) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(icon, contentDescription = stringResource(label), tint = if (selected == tab) Pink else Muted, modifier = Modifier.size(22.dp))
                Text(
                    stringResource(label),
                    color = if (selected == tab) Pink else Muted,
                    fontSize = with(LocalDensity.current) { 10.dp.toSp() },
                    fontWeight = if (selected == tab) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}