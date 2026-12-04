package com.hanshar.prayertime

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** Lembaga donasi di popup "Donation info". Ubah daftar di sini saja. */
private data class DonationOrg(val initial: String, val name: String, val desc: Int, val url: String)

private val DonationOrgs = listOf(
    DonationOrg("KP", "Kasih Palestina", R.string.don_org_kasih_palestina, "https://kasihpalestina.com"),
    DonationOrg("TZ", "Taman Zakat", R.string.don_org_taman_zakat, "https://tamanzakat.org/program/kemanusiaan"),
    DonationOrg("LM", "LAZISMU", R.string.don_org_lazismu, "https://donasi.lazismu.org/bantupalestina"),
    DonationOrg("MA", "Mizan Amanah", R.string.don_org_mizan_amanah, "https://donasi.mizanamanah.org/#berbagi"),
    DonationOrg("ZP", "Zakatpedia", R.string.don_org_zakatpedia, "https://zakatpedia.com/programs?category=&sort=asc&branch_slug="),
    DonationOrg("MY", "Mitra Yatim", R.string.don_org_mitra_yatim, "https://mitrayatim.com/donasi/"),
    DonationOrg("NU", "NU Care-LAZISNU", R.string.don_org_nucare, "https://www.nucare.id"),
)

private fun openDonationUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: ActivityNotFoundException) {
        // Tidak ada browser: abaikan.
    }
}

/**
 * Tombol "Donation info" di kartu Sedekah Subuh window, beserta popup-nya.
 * Letakkan tepat di bawah tombol "Record sedekah".
 */
@Composable
fun DonationInfoButton(onOpenSupportDeveloper: () -> Unit) {
    var showDialog by rememberSaveable { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)

    Row(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(shape)
            .border(1.dp, Pink, shape)
            .clickable(role = Role.Button) { showDialog = true },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Default.Info, contentDescription = null, tint = Pink, modifier = Modifier.size(18.dp))
        Box(Modifier.size(8.dp))
        Text(stringResource(R.string.don_info_button), color = Pink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }

    if (showDialog) {
        DonationInfoDialog(
            onDismiss = { showDialog = false },
            onOpenSupportDeveloper = {
                showDialog = false
                onOpenSupportDeveloper()
            },
        )
    }
}

@Composable
private fun DonationInfoDialog(onDismiss: () -> Unit, onOpenSupportDeveloper: () -> Unit) {
    val context = LocalContext.current
    // Dialog membuat window sendiri yang kembali ke bahasa sistem. Bawa context/configuration
    // yang sudah dilokalkan (bahasa dari Settings) ke dalam Dialog.
    val configuration = LocalConfiguration.current
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CompositionLocalProvider(LocalContext provides context, LocalConfiguration provides configuration) {
            DonationInfoDialogContent(context, onDismiss, onOpenSupportDeveloper)
        }
    }
}

@Composable
private fun DonationInfoDialogContent(context: Context, onDismiss: () -> Unit, onOpenSupportDeveloper: () -> Unit) {
    run {
        val dialogShape = RoundedCornerShape(24.dp)
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .clip(dialogShape)
                .background(CardBg)
                .border(1.dp, LineColor, dialogShape)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Pink.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Favorite, contentDescription = null, tint = Pink, modifier = Modifier.size(22.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.don_title), color = TextMain, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                    Text(stringResource(R.string.don_intro), color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
                }
            }

            // Support the Developer (paling atas)
            val devShape = RoundedCornerShape(16.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .clip(devShape)
                    .background(Pink.copy(alpha = 0.12f))
                    .border(1.dp, Pink.copy(alpha = 0.55f), devShape)
                    .clickable(role = Role.Button, onClick = onOpenSupportDeveloper)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Pink),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Favorite, contentDescription = null, tint = OnPink, modifier = Modifier.size(18.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.more_support_dev), color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.don_dev_sub), color = Muted, fontSize = 12.sp)
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Pink, modifier = Modifier.size(18.dp))
            }

            // Daftar lembaga: 5 baris terlihat, sisanya di-scroll
            val listShape = RoundedCornerShape(16.dp)
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 284.dp)
                    .clip(listShape)
                    .background(ScreenBg)
                    .border(1.dp, LineColor, listShape)
                    .verticalScroll(rememberScrollState()),
            ) {
                DonationOrgs.forEachIndexed { index, org ->
                    if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(LineColor))
                    DonationOrgRow(org) { openDonationUrl(context, org.url) }
                }
            }

            // Catatan
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Default.Home, contentDescription = null, tint = Muted, modifier = Modifier.padding(top = 2.dp).size(16.dp))
                Text(stringResource(R.string.don_note), color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
            }

            // Tombol Close
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Pink)
                    .clickable(role = Role.Button, onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.don_close), color = OnPink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun DonationOrgRow(org: DonationOrg, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Violet.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(org.initial, color = Violet, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(org.name, color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(stringResource(org.desc), color = Muted, fontSize = 12.sp)
        }
        Icon(Icons.Default.OpenInNew, contentDescription = null, tint = Muted, modifier = Modifier.size(16.dp))
    }
}