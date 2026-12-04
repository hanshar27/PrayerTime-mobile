@file:OptIn(ExperimentalLayoutApi::class)

package com.hanshar.prayertime

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Kontak dan rekening donasi. Ubah di sini saja jika ada yang berganti. */
object SupportInfo {
    const val EMAIL = "hanshar2702@gmail.com"
    const val BANK_NAME = "BCA"
    const val BANK_ACCOUNT = "7751720649"
    const val BANK_ACCOUNT_NAME = "MUHAMMAD RAYHAN ALFARUQI"
    const val GOPAY_NUMBER = "08990255092"
    const val GOPAY_NAME = "Hanshar"
    const val GOPAY_TOPUP_CODE = "7000108990255092"
}

// ---------------------------------------------------------------- helpers

private fun actionDeviceInfo(context: Context): String {
    val version = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    } catch (e: Exception) {
        null
    } ?: "unknown"
    return "App version: $version\n" +
            "Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n" +
            "Device: ${Build.MANUFACTURER} ${Build.MODEL}"
}

/** Membuka aplikasi email dengan draf ke SupportInfo.EMAIL. Mengembalikan false jika tidak ada aplikasi email. */
private fun actionComposeEmail(context: Context, subject: String, body: String): Boolean {
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:")
        putExtra(Intent.EXTRA_EMAIL, arrayOf(SupportInfo.EMAIL))
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}

private fun actionToast(context: Context, text: String) {
    Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
}

private fun actionCopyText(context: Context, label: String, text: String, copiedMessage: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    // Android 13+ sudah menampilkan konfirmasi sistem sendiri.
    if (Build.VERSION.SDK_INT < 33) actionToast(context, copiedMessage)
}

// ---------------------------------------------------------------- shared UI

@Composable
private fun ActionPage(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(ScreenBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(44.dp)
                    .background(CardBg, CircleShape)
                    .border(1.dp, LineColor, CircleShape)
            ) {
                Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.more_back), tint = TextMain)
            }
            Text(title, color = TextMain, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        content()
    }
}

@Composable
private fun ActionIntro(text: String) {
    Text(text, color = Muted, fontSize = 14.sp, lineHeight = 21.sp)
}

@Composable
private fun ActionSectionLabel(text: String) {
    Text(text, color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun ActionChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    Text(
        text = label,
        color = if (selected) Pink else TextMain,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(shape)
            .background(if (selected) Pink.copy(alpha = 0.16f) else Color.Transparent)
            .border(1.dp, if (selected) Pink else LineColor, shape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    )
}

@Composable
private fun ActionChipGroup(title: String, options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ActionSectionLabel(title)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEachIndexed { index, label ->
                ActionChoiceChip(label, index == selected) { onSelect(index) }
            }
        }
    }
}

@Composable
private fun ActionLabeledField(label: String, value: String, onChange: (String) -> Unit, hint: String, minHeight: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ActionSectionLabel(label)
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight.dp),
            placeholder = { Text(hint, color = Muted, fontSize = 14.sp) },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Pink,
                unfocusedBorderColor = LineColor,
                focusedContainerColor = CardBg,
                unfocusedContainerColor = CardBg,
                focusedTextColor = TextMain,
                unfocusedTextColor = TextMain,
                cursorColor = Pink
            )
        )
    }
}

@Composable
private fun ActionCheckRow(checked: Boolean, onChange: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CardBg)
            .border(1.dp, LineColor, shape)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(checkedColor = Pink, checkmarkColor = OnPink, uncheckedColor = LineColor)
        )
        Column {
            Text(stringResource(R.string.fb_include_info), color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.fb_include_info_sub), color = Muted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun ActionMailNote() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(Icons.Default.Email, contentDescription = null, tint = Muted, modifier = Modifier.size(18.dp))
        Text(stringResource(R.string.fb_mail_note, SupportInfo.EMAIL), color = Muted, fontSize = 12.sp, lineHeight = 17.sp)
    }
}

@Composable
private fun ActionPrimaryButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Pink, contentColor = OnPink)
    ) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun OutlineActionButton(text: String, icon: ImageVector?, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Pink),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Pink)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Box(Modifier.size(8.dp))
        }
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ActionIconBadge(icon: ImageVector) {
    Box(
        Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Pink.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = Pink)
    }
}

@Composable
private fun ActionInfoCard(highlight: Boolean, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CardBg)
            .border(1.dp, if (highlight) Pink.copy(alpha = 0.45f) else LineColor, shape)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content
    )
}

@Composable
private fun ActionInfoField(label: String, value: String, big: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = Muted, fontSize = 12.sp)
        Text(
            value,
            color = TextMain,
            fontSize = if (big) 26.sp else 16.sp,
            fontWeight = if (big) FontWeight.ExtraBold else FontWeight.SemiBold
        )
    }
}

// ---------------------------------------------------------------- screens

@Composable
fun FeedbackScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var type by rememberSaveable { mutableStateOf(0) }
    var message by rememberSaveable { mutableStateOf("") }
    var includeInfo by rememberSaveable { mutableStateOf(true) }
    val typeLabels = listOf(
        stringResource(R.string.fb_type_suggestion),
        stringResource(R.string.fb_type_compliment),
        stringResource(R.string.fb_type_other)
    )
    val typeNames = listOf("Suggestion", "Compliment", "Other")
    val subject = stringResource(R.string.fb_mail_subject)
    val emptyMessage = stringResource(R.string.fb_empty)
    val noMailApp = stringResource(R.string.no_email_app)
    val copied = stringResource(R.string.copied_toast)

    ActionPage(stringResource(R.string.fb_title), onBack) {
        ActionIntro(stringResource(R.string.fb_intro))
        ActionChipGroup(stringResource(R.string.fb_type), typeLabels, type) { type = it }
        ActionLabeledField(stringResource(R.string.fb_message), message, { message = it }, stringResource(R.string.fb_message_hint), 180)
        ActionCheckRow(includeInfo) { includeInfo = it }
        ActionMailNote()
        ActionPrimaryButton(stringResource(R.string.fb_send)) {
            if (message.isBlank()) {
                actionToast(context, emptyMessage)
            } else {
                val body = buildString {
                    append("Type: ${typeNames[type]}\n\n")
                    append(message.trim())
                    if (includeInfo) append("\n\n---\n${actionDeviceInfo(context)}")
                }
                if (!actionComposeEmail(context, subject, body)) {
                    actionCopyText(context, "Email", SupportInfo.EMAIL, copied)
                    actionToast(context, noMailApp)
                }
            }
        }
    }
}

@Composable
fun BugReportScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var area by rememberSaveable { mutableStateOf(0) }
    var what by rememberSaveable { mutableStateOf("") }
    var steps by rememberSaveable { mutableStateOf("") }
    var includeInfo by rememberSaveable { mutableStateOf(true) }
    val areaLabels = listOf(
        stringResource(R.string.nav_home),
        stringResource(R.string.nav_location),
        stringResource(R.string.nav_calendar),
        stringResource(R.string.nav_streak),
        stringResource(R.string.nav_settings),
        stringResource(R.string.bug_area_adzan)
    )
    val areaNames = listOf("Home", "Location", "Calendar", "Streak", "Settings", "Adzan")
    val subject = stringResource(R.string.bug_mail_subject)
    val emptyMessage = stringResource(R.string.bug_empty)
    val noMailApp = stringResource(R.string.no_email_app)
    val copied = stringResource(R.string.copied_toast)

    ActionPage(stringResource(R.string.bug_title), onBack) {
        ActionIntro(stringResource(R.string.bug_intro))
        ActionChipGroup(stringResource(R.string.bug_where), areaLabels, area) { area = it }
        ActionLabeledField(stringResource(R.string.bug_what), what, { what = it }, stringResource(R.string.bug_what_hint), 110)
        ActionLabeledField(stringResource(R.string.bug_steps), steps, { steps = it }, stringResource(R.string.bug_steps_hint), 90)
        ActionCheckRow(includeInfo) { includeInfo = it }
        ActionMailNote()
        ActionPrimaryButton(stringResource(R.string.bug_send)) {
            if (what.isBlank()) {
                actionToast(context, emptyMessage)
            } else {
                val body = buildString {
                    append("Area: ${areaNames[area]}\n\n")
                    append("What happened:\n${what.trim()}")
                    if (steps.isNotBlank()) append("\n\nSteps to reproduce:\n${steps.trim()}")
                    if (includeInfo) append("\n\n---\n${actionDeviceInfo(context)}")
                }
                if (!actionComposeEmail(context, subject, body)) {
                    actionCopyText(context, "Email", SupportInfo.EMAIL, copied)
                    actionToast(context, noMailApp)
                }
            }
        }
    }
}

@Composable
fun SupportDeveloperScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val copied = stringResource(R.string.copied_toast)

    ActionPage(stringResource(R.string.dev_title), onBack) {
        ActionIntro(stringResource(R.string.dev_intro))

        ActionInfoCard(highlight = true) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionIconBadge(Icons.Default.AccountBalance)
                Text(stringResource(R.string.dev_bank_title), color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            ActionInfoField(stringResource(R.string.dev_bank_label), SupportInfo.BANK_NAME)
            ActionInfoField(stringResource(R.string.dev_account_number), SupportInfo.BANK_ACCOUNT, big = true)
            ActionInfoField(stringResource(R.string.dev_account_name), SupportInfo.BANK_ACCOUNT_NAME)
            OutlineActionButton(stringResource(R.string.dev_copy_account), Icons.Default.ContentCopy) {
                actionCopyText(context, "Account number", SupportInfo.BANK_ACCOUNT, copied)
            }
        }

        ActionInfoCard(highlight = false) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionIconBadge(Icons.Default.AccountBalanceWallet)
                Column {
                    Text(stringResource(R.string.dev_gopay_title), color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.dev_gopay_sub), color = Muted, fontSize = 12.sp)
                }
            }
            ActionInfoField(stringResource(R.string.dev_phone), SupportInfo.GOPAY_NUMBER, big = true)
            ActionInfoField(stringResource(R.string.dev_account_name), SupportInfo.GOPAY_NAME)
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(stringResource(R.string.dev_from_bank), color = Muted, fontSize = 12.sp)
                Text(SupportInfo.GOPAY_TOPUP_CODE, color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.dev_from_bank_note), color = Muted, fontSize = 12.sp, lineHeight = 17.sp)
            }
            OutlineActionButton(stringResource(R.string.dev_copy_phone), Icons.Default.ContentCopy) {
                actionCopyText(context, "GoPay number", SupportInfo.GOPAY_NUMBER, copied)
            }
        }

        Text(stringResource(R.string.dev_note), color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
    }
}

@Composable
fun CustomerSupportScreen(onBack: () -> Unit, onOpenFaq: () -> Unit) {
    val context = LocalContext.current
    val subject = stringResource(R.string.more_email_subject)
    val noMailApp = stringResource(R.string.no_email_app)
    val copied = stringResource(R.string.copied_toast)

    ActionPage(stringResource(R.string.cs_title), onBack) {
        ActionIntro(stringResource(R.string.cs_intro))

        ActionInfoCard(highlight = true) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionIconBadge(Icons.Default.Email)
                Text(stringResource(R.string.cs_email_title), color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            ActionInfoField(stringResource(R.string.cs_email_label), SupportInfo.EMAIL)
            ActionPrimaryButton(stringResource(R.string.cs_email_us)) {
                if (!actionComposeEmail(context, subject, "")) {
                    actionCopyText(context, "Email", SupportInfo.EMAIL, copied)
                    actionToast(context, noMailApp)
                }
            }
            OutlineActionButton(stringResource(R.string.cs_copy_email), null) {
                actionCopyText(context, "Email", SupportInfo.EMAIL, copied)
            }
        }

        val faqShape = RoundedCornerShape(16.dp)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(faqShape)
                .background(CardBg)
                .border(1.dp, LineColor, faqShape)
                .clickable(role = Role.Button, onClick = onOpenFaq)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ActionIconBadge(Icons.Default.HelpOutline)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.cs_faq), color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.cs_faq_sub), color = Muted, fontSize = 12.sp)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Muted)
        }

        Text(stringResource(R.string.cs_tip), color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
    }
}