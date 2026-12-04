package com.hanshar.prayertime

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private val SyncIntervalOptions = listOf(1, 3, 6, 12)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onChooseAudio: () -> Unit,
    onAllowExactAlarm: () -> Unit,
    onEnableNotifications: () -> Unit,
    onOpenMore: (MorePage) -> Unit,
) {
    var showSyncDialog by remember { mutableStateOf(false) }
    var showHijriDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    // Nilai slider saat digeser; disimpan ke DataStore saat jari dilepas
    var volumeDrag by remember(settings.volume) { mutableStateOf(settings.volume.toFloat()) }

    val languageLabel = if (settings.language == "id") {
        stringResource(R.string.set_lang_indonesian)
    } else {
        stringResource(R.string.set_lang_english)
    }
    val themeLabel = if (settings.theme == "light") {
        stringResource(R.string.set_theme_light)
    } else {
        stringResource(R.string.set_theme_dark)
    }
    val adzanLabel = if (settings.audioTreeUri == null) {
        stringResource(R.string.set_adzan_default)
    } else {
        stringResource(R.string.set_adzan_custom)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(ScreenBg)
            .padding(start = 20.dp, top = 20.dp, end = 20.dp),
    ) {
        // Judul di kiri, keterangan pembuat di kanan (sejajar dengan judul, ukuran lebih kecil)
        Row(
            Modifier.fillMaxWidth().padding(top = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.set_title),
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextMain,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Person, contentDescription = null, tint = RowText, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(6.dp))
                Column {
                    Text(
                        text = stringResource(R.string.set_created_by).lowercase(),
                        fontSize = 10.sp,
                        lineHeight = 11.sp,
                        color = Muted,
                    )
                    Text(
                        text = "Hanshar",
                        fontSize = 13.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        color = Pink,
                    )
                }
            }
        }

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 110.dp),
        ) {
            // ---- Appearance and language
            SetSectionTitle(stringResource(R.string.set_section_appearance), 6.dp)
            SetCard {
                SetItemRow(stringResource(R.string.set_language), onClick = { showLanguageDialog = true }) {
                    SetValue(languageLabel)
                }
                SetDivider()
                SetItemRow(stringResource(R.string.set_theme), onClick = { showThemeDialog = true }) {
                    SetValue(themeLabel)
                }
            }

            // ---- Schedule data
            SetSectionTitle(stringResource(R.string.set_section_schedule), 20.dp)
            SetCard {
                SetItemRow(stringResource(R.string.set_api_provider)) {
                    SetValue(stringResource(R.string.set_api_provider_short))
                }
                SetDivider()
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(stringResource(R.string.set_api_base_url), fontSize = 12.sp, color = Muted)
                    Spacer(Modifier.height(4.dp))
                    Text("https://api.myquran.com/v1/sholat", fontSize = 14.sp, color = TextMain)
                }
                SetDivider()
                SetItemRow(stringResource(R.string.set_sync_interval), onClick = { showSyncDialog = true }) {
                    SetValue(syncLabel(settings.syncIntervalHours))
                }
            }

            // ---- Notifications and audio
            SetSectionTitle(stringResource(R.string.set_section_notifications), 20.dp)
            SetCard {
                SetItemRow(stringResource(R.string.set_enable_notifications)) {
                    SetSwitch(settings.notificationsEnabled) { on ->
                        onUpdate { it.copy(notificationsEnabled = on) }
                        if (on) onEnableNotifications()
                    }
                }
                SetDivider()
                SetItemRow(stringResource(R.string.set_enable_audio)) {
                    SetSwitch(settings.audioEnabled) { on ->
                        onUpdate { it.copy(audioEnabled = on) }
                    }
                }
                SetDivider()
                SetItemRow(stringResource(R.string.set_mute_audio)) {
                    SetSwitch(settings.muted) { on ->
                        onUpdate { it.copy(muted = on) }
                    }
                }
                SetDivider()
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(stringResource(R.string.set_volume), fontSize = 15.sp, color = TextMain)
                        Text(
                            text = "${volumeDrag.roundToInt()}%",
                            fontSize = 13.sp,
                            color = RowText,
                        )
                    }
                    Slider(
                        value = volumeDrag,
                        onValueChange = { volumeDrag = it },
                        onValueChangeFinished = {
                            val newVolume = volumeDrag.roundToInt()
                            onUpdate { it.copy(volume = newVolume) }
                        },
                        valueRange = 0f..100f,
                        modifier = Modifier.fillMaxWidth(),
                        colors = SliderDefaults.colors(
                            thumbColor = Pink,
                            activeTrackColor = Pink,
                            inactiveTrackColor = StrongLine,
                        ),
                    )
                }
                SetDivider()
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(stringResource(R.string.set_adzan_audio), fontSize = 15.sp, color = TextMain)
                        Text(
                            text = adzanLabel,
                            fontSize = 12.sp,
                            color = Muted,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Box(
                        Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, SyncBorder, RoundedCornerShape(12.dp))
                            .clickable(onClick = onChooseAudio)
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            stringResource(R.string.set_choose),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextMain,
                        )
                    }
                }
                SetDivider()
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Text(stringResource(R.string.set_per_prayer), fontSize = 15.sp, color = TextMain)
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PrayerRules.allPrayerTimes.forEach { name ->
                            PrayerChip(
                                name = name,
                                on = name in settings.enabledPrayers,
                            ) {
                                onUpdate { s ->
                                    s.copy(
                                        enabledPrayers = if (name in s.enabledPrayers) {
                                            s.enabledPrayers - name
                                        } else {
                                            s.enabledPrayers + name
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ---- Background and info
            SetSectionTitle(stringResource(R.string.set_section_background), 20.dp)
            SetCard {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Text(stringResource(R.string.set_background_sync), fontSize = 15.sp, color = TextMain)
                    Text(
                        text = stringResource(R.string.set_background_desc),
                        modifier = Modifier.padding(top = 4.dp),
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = Muted,
                    )
                    Spacer(Modifier.height(12.dp))
                    // Tombol ini tidak ada di desain, tetapi dibutuhkan agar adzan tepat waktu
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(FieldBg)
                            .border(1.dp, LineColor, RoundedCornerShape(12.dp))
                            .clickable(onClick = onAllowExactAlarm),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            stringResource(R.string.set_allow_exact_alarms),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextMain,
                        )
                    }
                }
            }
            // ---- Calendar (sesuai mockup)
            SetSectionTitle(stringResource(R.string.set_section_calendar), 20.dp)
            SetCard {
                SetItemRow(stringResource(R.string.set_hijri_short), onClick = { showHijriDialog = true }) {
                    SetValue(hijriLabel(settings.hijriAdjustDays))
                }
            }

            // ---- More (FAQ, About, Privacy, Terms ada di MainActivity)
            MoreSection(onOpen = onOpenMore)
            MoreFooter()
        }
    }

    if (showSyncDialog) {
        SetOptionDialog(
            title = stringResource(R.string.set_sync_interval),
            options = SyncIntervalOptions.map { it to syncLabel(it) },
            selected = settings.syncIntervalHours,
            onSelect = { hours ->
                onUpdate { it.copy(syncIntervalHours = hours) }
                showSyncDialog = false
            },
            onDismiss = { showSyncDialog = false },
        )
    }
    if (showHijriDialog) {
        SetOptionDialog(
            title = stringResource(R.string.set_hijri_adjust),
            options = listOf(-1, 0, 1).map { it to hijriLabel(it) },
            selected = settings.hijriAdjustDays,
            onSelect = { days ->
                onUpdate { it.copy(hijriAdjustDays = days) }
                showHijriDialog = false
            },
            onDismiss = { showHijriDialog = false },
        )
    }

    if (showThemeDialog) {
        SetOptionDialog(
            title = stringResource(R.string.set_theme),
            options = listOf(
                "dark" to stringResource(R.string.set_theme_dark),
                "light" to stringResource(R.string.set_theme_light),
            ),
            selected = if (settings.theme == "light") "light" else "dark",
            onSelect = { value ->
                onUpdate { it.copy(theme = value) }
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false },
        )
    }
    if (showLanguageDialog) {
        SetOptionDialog(
            title = stringResource(R.string.set_language),
            options = listOf(
                "en" to stringResource(R.string.set_lang_english),
                "id" to stringResource(R.string.set_lang_indonesian),
            ),
            selected = if (settings.language == "id") "id" else "en",
            onSelect = { code ->
                onUpdate { it.copy(language = code) }
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false },
        )
    }
}

@Composable
private fun syncLabel(hours: Int): String =
    if (hours == 1) {
        stringResource(R.string.set_sync_one_hour)
    } else {
        stringResource(R.string.set_sync_hours, hours)
    }

@Composable
private fun <T> SetOptionDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBg,
        title = {
            Text(title, color = TextMain, fontWeight = FontWeight.Bold)
        },
        text = {
            Column {
                options.forEach { (value, label) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { onSelect(value) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = value == selected,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(
                                selectedColor = Pink,
                                unselectedColor = Muted,
                            ),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(label, fontSize = 15.sp, color = TextMain)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.set_close), color = Pink)
            }
        },
    )
}

@Composable
private fun SetSectionTitle(text: String, topPadding: Dp) {
    Text(
        text = text.uppercase(),
        modifier = Modifier.padding(top = topPadding, bottom = 8.dp),
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        color = Muted,
    )
}

@Composable
private fun SetCard(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CardBg)
            .border(1.dp, LineColor, shape),
        content = content,
    )
}

@Composable
private fun SetDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(LineColor))
}

@Composable
private fun SetItemRow(
    label: String,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit,
) {
    val base = Modifier.fillMaxWidth().heightIn(min = 54.dp)
    Row(
        modifier = (if (onClick != null) base.clickable(onClick = onClick) else base)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, Modifier.weight(1f), fontSize = 15.sp, color = TextMain)
        trailing()
    }
}

@Composable
private fun SetValue(text: String) {
    Text("$text ›", fontSize = 14.sp, color = RowText)
}

@Composable
private fun SetSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        modifier = Modifier.scale(0.88f),
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = Pink,
            checkedBorderColor = Pink,
            uncheckedThumbColor = Muted,
            uncheckedTrackColor = FieldBg,
            uncheckedBorderColor = SyncBorder,
        ),
    )
}

@Composable
private fun PrayerChip(name: String, on: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(percent = 50)
    Box(
        Modifier
            .heightIn(min = 32.dp)
            .clip(shape)
            .background(if (on) Pink else FieldBg)
            .border(1.dp, if (on) Pink else LineColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = name,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (on) OnPink else Muted,
        )
    }
}
@Composable
private fun hijriLabel(days: Int): String =
    if (days == 0) stringResource(R.string.set_hijri_zero) else stringResource(R.string.set_hijri_days, days)