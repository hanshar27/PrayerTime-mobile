package com.hanshar.prayertime

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Satu baris sholat sunnah di popup. done=false berarti terlewat. */
data class DaySunnahItem(val name: String, val detail: String?, val done: Boolean)

/**
 * Popup riwayat satu hari (dibuka dari ketukan kotak heatmap).
 * records = catatan sholat wajib pada tanggal itu (boleh kosong).
 */
@Composable
fun DayHistoryDialog(
    date: LocalDate,
    records: List<PrayerRecord>,
    onDismiss: () -> Unit,
    sunnah: List<DaySunnahItem> = emptyList(),
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    // Dialog membuat window sendiri: bawa context/configuration (bahasa) ke dalamnya.
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CompositionLocalProvider(LocalContext provides context, LocalConfiguration provides configuration) {
            DayHistoryContent(date, records, sunnah, onDismiss)
        }
    }
}

private fun hhmm(value: String?): String? = value?.takeIf { it.length >= 16 }?.substring(11, 16)

@Composable
private fun DayHistoryContent(date: LocalDate, records: List<PrayerRecord>, sunnah: List<DaySunnahItem>, onDismiss: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val shape = RoundedCornerShape(24.dp)
    val onTime = records.count { it.status == PrayerStatus.ON_TIME.name }
    val late = records.count { it.status == PrayerStatus.LATE.name }
    val missed = records.count { it.status == PrayerStatus.MISSED.name }

    Column(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(CardBg)
            .border(1.dp, LineColor, shape)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header: tanggal, hari, tahun
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                Modifier
                    .widthIn(min = 52.dp).heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Pink.copy(alpha = 0.16f)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(date.dayOfMonth.toString(), color = Pink, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Text(date.format(DateTimeFormatter.ofPattern("MMM", locale)).uppercase(locale), color = Pink, fontSize = 10.sp)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", locale)),
                    color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold,
                )
                Text(date.year.toString(), color = Muted, fontSize = 12.sp)
            }
        }

        // Ringkasan
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SummaryBox(stringResource(R.string.dh_on_time), onTime, Green, Modifier.weight(1f))
            SummaryBox(stringResource(R.string.dh_late), late, Orange, Modifier.weight(1f))
            SummaryBox(stringResource(R.string.dh_missed), missed, Red, Modifier.weight(1f))
        }

        // Daftar (bisa di-scroll)
        Column(Modifier.fillMaxWidth().heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
            PrayerRules.obligatoryPrayers.forEachIndexed { index, prayer ->
                if (index > 0) Divider1()
                val record = records.firstOrNull { it.prayer == prayer }
                val status = record?.let { runCatching { PrayerStatus.valueOf(it.status.orEmpty()) }.getOrNull() }
                val scheduled = hhmm(record?.scheduledAt)
                val marked = hhmm(record?.completedAt)
                val subtitle = when {
                    record == null -> stringResource(R.string.dh_no_record)
                    scheduled != null && marked != null -> stringResource(R.string.dh_schedule_marked, scheduled, marked)
                    scheduled != null -> stringResource(R.string.dh_schedule_only, scheduled)
                    else -> ""
                }
                val label = when (status) {
                    PrayerStatus.ON_TIME -> stringResource(R.string.dh_on_time)
                    PrayerStatus.LATE -> stringResource(R.string.dh_late)
                    PrayerStatus.MISSED -> stringResource(R.string.dh_missed)
                    else -> "-"
                }
                val color = when (status) {
                    PrayerStatus.ON_TIME -> Green
                    PrayerStatus.LATE -> Orange
                    PrayerStatus.MISSED -> Red
                    else -> null
                }
                HistoryRow(prayerName(prayer), subtitle, label, color, record?.mosque == true)
            }
            if (sunnah.isNotEmpty()) {
                Text(
                    stringResource(R.string.dh_sunnah),
                    Modifier.padding(top = 12.dp, bottom = 2.dp),
                    color = Pink, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                )
                sunnah.forEachIndexed { index, item ->
                    if (index > 0) Divider1()
                    HistoryRow(
                        item.name,
                        item.detail.orEmpty(),
                        if (item.done) stringResource(R.string.dh_sunnah_done) else stringResource(R.string.dh_sunnah_missed),
                        if (item.done) Green else Red,
                        false,
                    )
                }
            }
        }

        // Tutup
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Pink)
                .clickable(role = Role.Button, onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(R.string.dh_close), color = OnPink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun Divider1() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(LineColor))
}

@Composable
private fun SummaryBox(label: String, count: Int, color: Color, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ScreenBg)
            .padding(10.dp),
    ) {
        Text(label, color = Muted, fontSize = 11.sp)
        Text(count.toString(), color = color, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun HistoryRow(title: String, subtitle: String, label: String, color: Color?, mosque: Boolean) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                if (mosque) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.dh_mosque),
                        Modifier
                            .border(1.dp, Cyan, RoundedCornerShape(999.dp))
                            .padding(horizontal = 8.dp, vertical = 1.dp),
                        color = Cyan, fontSize = 11.sp,
                    )
                }
            }
            if (subtitle.isNotEmpty()) Text(subtitle, color = Muted, fontSize = 12.sp)
        }
        Box(
            Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(color ?: FieldBg)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(label, color = if (color != null) OnPink else Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}
