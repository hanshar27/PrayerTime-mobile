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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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

/** Satu baris di popup riwayat. color null = abu-abu (netral). */
data class DayDetailRow(
    val title: String,
    val subtitle: String?,
    val label: String,
    val color: Color?,
)

/** Ambil HH:mm dari string tanggal-waktu ISO (yyyy-MM-ddTHH:mm...). Null kalau kosong. */
fun shortTimeOf(value: String?): String? = value?.takeIf { it.length >= 16 }?.substring(11, 16)

/** Popup riwayat satu hari untuk tab Sedekah, Puasa Sunnah, dan Tilawah Quran. */
@Composable
fun DayDetailDialog(
    date: LocalDate,
    rows: List<DayDetailRow>,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    // Dialog membuat window sendiri: bawa context/configuration (bahasa) ke dalamnya.
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CompositionLocalProvider(LocalContext provides context, LocalConfiguration provides configuration) {
            DayDetailContent(date, rows, onDismiss)
        }
    }
}

@Composable
private fun DayDetailContent(date: LocalDate, rows: List<DayDetailRow>, onDismiss: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val shape = RoundedCornerShape(24.dp)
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
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                Modifier
                    .widthIn(min = 52.dp)
                    .heightIn(min = 52.dp)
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

        Column(Modifier.fillMaxWidth().heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
            rows.forEachIndexed { index, row ->
                if (index > 0) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(LineColor))
                }
                DayDetailLine(row)
            }
        }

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
private fun DayDetailLine(row: DayDetailRow) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(row.title, color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            if (!row.subtitle.isNullOrEmpty()) {
                Text(row.subtitle, color = Muted, fontSize = 12.sp)
            }
        }
        Box(
            Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(row.color ?: FieldBg)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                row.label,
                color = if (row.color != null) OnPink else Muted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}
