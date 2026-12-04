package com.hanshar.prayertime

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle

/** Halaman yang dibuka dari bagian More di Pengaturan. */
enum class MorePage { FAQ, ABOUT, PRIVACY, TERMS, FEEDBACK, BUG, DONATE, SUPPORT }

private data class LegalSection(val title: Int, val paragraphs: List<Int>)

private val CardShape = RoundedCornerShape(20.dp)

private val FaqItems = listOf(
    R.string.faq_q1 to R.string.faq_a1,
    R.string.faq_q2 to R.string.faq_a2,
    R.string.faq_q3 to R.string.faq_a3,
    R.string.faq_q4 to R.string.faq_a4,
    R.string.faq_q5 to R.string.faq_a5,
    R.string.faq_q6 to R.string.faq_a6,
    R.string.faq_q7 to R.string.faq_a7,
    R.string.faq_q8 to R.string.faq_a8,
)

private val privacySections = listOf(
    LegalSection(R.string.privacy_s1_t, listOf(R.string.privacy_s1_p1)),
    LegalSection(R.string.privacy_s2_t, listOf(R.string.privacy_s2_p1)),
    LegalSection(R.string.privacy_s3_t, listOf(R.string.privacy_s3_p1)),
    LegalSection(R.string.privacy_s4_t, listOf(R.string.privacy_s4_p1, R.string.privacy_s4_p2, R.string.privacy_s4_p3)),
    LegalSection(R.string.privacy_s5_t, listOf(R.string.privacy_s5_p1)),
    LegalSection(R.string.privacy_s6_t, listOf(R.string.privacy_s6_p1)),
    LegalSection(R.string.privacy_s7_t, listOf(R.string.privacy_s7_p1, R.string.privacy_s7_p2, R.string.privacy_s7_p3)),
)

private val termsSections = listOf(
    LegalSection(R.string.terms_s1_t, listOf(R.string.terms_s1_p1)),
    LegalSection(R.string.terms_s2_t, listOf(R.string.terms_s2_p1)),
    LegalSection(R.string.terms_s3_t, listOf(R.string.terms_s3_p1)),
    LegalSection(R.string.terms_s4_t, listOf(R.string.terms_s4_p1)),
    LegalSection(R.string.terms_s5_t, listOf(R.string.terms_s5_p1)),
    LegalSection(R.string.terms_s6_t, listOf(R.string.terms_s6_p1)),
    LegalSection(R.string.terms_s7_t, listOf(R.string.terms_s7_p1, R.string.terms_s7_p2)),
    LegalSection(R.string.terms_s8_t, listOf(R.string.terms_s8_p1, R.string.terms_s8_p2)),
)

// ---------------------------------------------------------------------------
// Bagian More di halaman Pengaturan
// ---------------------------------------------------------------------------

@Composable
fun MoreSection(onOpen: (MorePage) -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(top = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column {
            Text(
                text = stringResource(R.string.more_title),
                fontSize = 24.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.Black,
                color = TextMain,
            )
            Text(
                text = stringResource(R.string.more_subtitle),
                modifier = Modifier.padding(top = 2.dp),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = Muted,
            )
        }

        MoreCard {
            MoreCardTitle(stringResource(R.string.more_support_group))
            // Belum ada layar untuk Share dan Rate (onClick kosong)
            MoreRow(Icons.Default.Share, stringResource(R.string.more_share), stringResource(R.string.more_share_sub)) { }
            MoreDivider()
            MoreRow(Icons.Default.Favorite, stringResource(R.string.more_support_dev), stringResource(R.string.more_support_dev_sub)) {
                onOpen(MorePage.DONATE)
            }
            MoreDivider()
            MoreRow(Icons.Default.Headset, stringResource(R.string.more_customer_support), stringResource(R.string.more_customer_support_sub)) {
                onOpen(MorePage.SUPPORT)
            }
            MoreDivider()
            MoreRow(Icons.Default.Star, stringResource(R.string.more_rate), stringResource(R.string.more_rate_sub)) { }
        }

        MoreCard {
            MoreCardTitle(stringResource(R.string.more_feedback_group))
            MoreRow(Icons.Default.ChatBubbleOutline, stringResource(R.string.more_send_feedback), null) { onOpen(MorePage.FEEDBACK) }
            MoreDivider()
            MoreRow(Icons.Default.BugReport, stringResource(R.string.more_report_bug), null) { onOpen(MorePage.BUG) }
            MoreDivider()
            MoreRow(Icons.Default.HelpOutline, stringResource(R.string.more_faq), null) { onOpen(MorePage.FAQ) }
            MoreDivider()
            MoreRow(Icons.Default.Info, stringResource(R.string.more_about), null) { onOpen(MorePage.ABOUT) }
            MoreDivider()
            MoreRow(Icons.Default.Security, stringResource(R.string.more_privacy), null) { onOpen(MorePage.PRIVACY) }
            MoreDivider()
            MoreRow(Icons.Default.Description, stringResource(R.string.more_terms), null) { onOpen(MorePage.TERMS) }
            MoreDivider()
            MoreRow(Icons.Default.History, stringResource(R.string.more_whats_new), null) { }
        }
    }
}

@Composable
fun MoreFooter() {
    Text(
        text = stringResource(R.string.more_footer),
        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
        textAlign = TextAlign.Center,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Bold,
        color = Pink,
    )
}

// ---------------------------------------------------------------------------
// Halaman detail: FAQ, About, Privacy, Terms, Feedback, Bug, Donasi, Dukungan
// ---------------------------------------------------------------------------

@Composable
fun MoreSubPage(page: MorePage, onBack: () -> Unit, onOpen: (MorePage) -> Unit) {
    when (page) {
        MorePage.FAQ -> FaqPage(onBack)
        MorePage.ABOUT -> AboutPage(onBack, onOpen)
        MorePage.PRIVACY -> LegalPage(R.string.privacy_title, R.string.privacy_updated, privacySections, onBack)
        MorePage.TERMS -> LegalPage(R.string.terms_title, R.string.terms_updated, termsSections, onBack)
        MorePage.FEEDBACK -> FeedbackScreen(onBack)
        MorePage.BUG -> BugReportScreen(onBack)
        MorePage.DONATE -> SupportDeveloperScreen(onBack)
        MorePage.SUPPORT -> CustomerSupportScreen(onBack, onOpenFaq = { onOpen(MorePage.FAQ) })
    }
}

@Composable
private fun FaqPage(onBack: () -> Unit) {
    SubPageScaffold(stringResource(R.string.faq_title), onBack) {
        Text(
            text = stringResource(R.string.faq_intro),
            fontSize = 14.sp,
            lineHeight = 21.sp,
            color = Muted,
        )
        MoreCard {
            FaqItems.forEachIndexed { index, (question, answer) ->
                if (index > 0) MoreDivider()
                FaqItem(
                    question = stringResource(question),
                    answer = stringResource(answer),
                    initiallyExpanded = index == 0,
                )
            }
        }
    }
}

@Composable
private fun FaqItem(question: String, answer: String, initiallyExpanded: Boolean) {
    var expanded by rememberSaveable(question) { mutableStateOf(initiallyExpanded) }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clickable { expanded = !expanded }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = question,
                modifier = Modifier.weight(1f),
                fontSize = 15.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.Bold,
                color = TextMain,
            )
            Icon(
                Icons.Default.ExpandMore,
                contentDescription = null,
                tint = Muted,
                modifier = Modifier.size(20.dp).rotate(if (expanded) 180f else 0f),
            )
        }
        if (expanded) {
            Text(
                text = answer,
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                fontSize = 14.sp,
                lineHeight = 22.sp,
                color = SoftText,
            )
        }
    }
}

@Composable
private fun AboutPage(onBack: () -> Unit, onOpen: (MorePage) -> Unit) {
    val context = LocalContext.current
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull() ?: "1.0.0"
    }

    SubPageScaffold(stringResource(R.string.about_title), onBack) {
        MoreCard {
            Column(
                Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(ScreenBg)
                        .border(1.dp, LineColor, RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    MoonLogo(Modifier.size(56.dp))
                }
                Text(
                    text = stringResource(R.string.about_app_name),
                    fontSize = 22.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Black,
                    color = TextMain,
                )
                Text(
                    text = stringResource(R.string.about_tagline),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = Muted,
                )
                Box(
                    Modifier
                        .clip(RoundedCornerShape(percent = 50))
                        .background(Violet.copy(alpha = 0.16f))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.about_version, version),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = VioletSoft,
                    )
                }
            }
        }

        MoreCard {
            Text(
                text = stringResource(R.string.about_description),
                modifier = Modifier.padding(16.dp),
                fontSize = 14.sp,
                lineHeight = 22.sp,
                color = SoftText,
            )
        }

        MoreCard {
            MoreCardTitle(stringResource(R.string.about_inside))
            Column(
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FeatureLine(stringResource(R.string.about_f1_title), stringResource(R.string.about_f1_text))
                FeatureLine(stringResource(R.string.about_f2_title), stringResource(R.string.about_f2_text))
                FeatureLine(stringResource(R.string.about_f3_title), stringResource(R.string.about_f3_text))
                FeatureLine(stringResource(R.string.about_f4_title), stringResource(R.string.about_f4_text))
                FeatureLine(stringResource(R.string.about_f5_title), stringResource(R.string.about_f5_text))
            }
        }

        MoreCard {
            MoreCardTitle(stringResource(R.string.about_dev_title))
            Column(
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.more_footer),
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextMain,
                )
                Text(
                    text = stringResource(R.string.about_email),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = Muted,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillButton(stringResource(R.string.more_privacy), Modifier.weight(1f)) { onOpen(MorePage.PRIVACY) }
            PillButton(stringResource(R.string.more_terms), Modifier.weight(1f)) { onOpen(MorePage.TERMS) }
        }

        Text(
            text = stringResource(R.string.about_copyright),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = Muted,
        )
    }
}

@Composable
private fun LegalPage(title: Int, updated: Int, sections: List<LegalSection>, onBack: () -> Unit) {
    SubPageScaffold(stringResource(title), onBack) {
        Box(
            Modifier
                .clip(RoundedCornerShape(percent = 50))
                .background(Violet.copy(alpha = 0.16f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text(
                text = stringResource(updated),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold,
                color = VioletSoft,
            )
        }

        MoreCard {
            MoreCardTitle(stringResource(R.string.legal_toc))
            Column(
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                sections.forEach { section ->
                    Text(
                        text = stringResource(section.title),
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = Pink,
                    )
                }
            }
        }

        sections.forEachIndexed { index, section ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${index + 1}. " + stringResource(section.title),
                    fontSize = 17.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextMain,
                )
                section.paragraphs.forEach { paragraph ->
                    Text(
                        text = stringResource(paragraph),
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        color = SoftText,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Komponen pendukung
// ---------------------------------------------------------------------------

@Composable
private fun SubPageScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().background(ScreenBg)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, top = 12.dp, end = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.more_back), tint = TextMain)
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = title,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextMain,
            )
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
}

@Composable
private fun MoreCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(CardBg)
            .border(1.dp, LineColor, CardShape),
        content = content,
    )
}

@Composable
private fun MoreCardTitle(text: String) {
    Text(
        text = text.uppercase(),
        modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 6.dp),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        color = Violet,
    )
}

@Composable
private fun MoreRow(icon: ImageVector, title: String, subtitle: String?, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Violet, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextMain,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = Muted,
                )
            }
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Muted, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun MoreDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(LineColor))
}

@Composable
private fun FeatureLine(title: String, text: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Default.Check, contentDescription = null, tint = Pink, modifier = Modifier.size(18.dp))
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(title) }
                append(" ")
                append(text)
            },
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = TextMain,
        )
    }
}

@Composable
private fun PillButton(text: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(CardBg)
            .border(1.dp, LineColor, RoundedCornerShape(percent = 50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = TextMain,
        )
    }
}

/** Logo bulan sabit dan bintang, digambar langsung agar tidak perlu aset tambahan. */
@Composable
private fun MoonLogo(modifier: Modifier) {
    // Warna dibaca di luar lambda Canvas karena getter tema adalah @Composable
    val bg = ScreenBg
    val pink = Pink
    Canvas(modifier) {
        val s = size.minDimension / 64f
        drawCircle(
            brush = Brush.linearGradient(listOf(Color(0xFFF9A8D4), Color(0xFFDB2777))),
            radius = 24f * s,
            center = Offset(30f * s, 34f * s),
        )
        drawCircle(color = bg, radius = 20f * s, center = Offset(42f * s, 26f * s))
        drawCircle(color = pink, radius = 3f * s, center = Offset(52f * s, 14f * s))
    }
}