package com.hanshar.prayertime

import android.app.Activity
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** Semua warna tema. Nilai gelap sama dengan warna lama aplikasi. */
data class HansharPalette(
    val screenBg: Color,
    val cardBg: Color,
    val fieldBg: Color,
    val line: Color,
    val muted: Color,
    val textMain: Color,
    val pink: Color,
    val onPink: Color,
    val green: Color,
    val amber: Color,
    val orange: Color,
    val red: Color,
    val syncBorder: Color,
    val heroBg: Color,
    val heroText: Color,
    val heroLabel: Color,
    val heroTime: Color,
    val nextRowBg: Color,
    val rowText: Color,
    val rowIcon: Color,
    val violet: Color,
    val cyan: Color,
    val blue: Color,
    val unlockBg: Color,
    val violetSoft: Color,
    val strongLine: Color,
    val softText: Color,
    val holiday: Color,
)

private val DarkPalette = HansharPalette(
    screenBg = Color(0xFF12112A),
    cardBg = Color(0xFF1C1A38),
    fieldBg = Color(0xFF26224A),
    line = Color(0xFF2F2B57),
    muted = Color(0xFFA6A0C8),
    textMain = Color(0xFFFFFFFF),
    pink = Color(0xFFF472B6),
    onPink = Color(0xFF12112A),
    green = Color(0xFF34D399),
    amber = Color(0xFFFBBF24),
    orange = Color(0xFFFB923C),
    red = Color(0xFFF87171),
    syncBorder = Color(0xFF5B4FA0),
    heroBg = Color(0xFF5D2A9F),
    heroText = Color(0xFFFFFFFF),
    heroLabel = Color(0xFFE9D5FF),
    heroTime = Color(0xFFF5D0FE),
    nextRowBg = Color(0xFF2A1F55),
    rowText = Color(0xFFC4BFE0),
    rowIcon = Color(0xFFC4BFE0),
    violet = Color(0xFFA78BFA),
    cyan = Color(0xFF22D3EE),
    blue = Color(0xFF60A5FA),
    unlockBg = Color(0xFF174B42),
    violetSoft = Color(0xFF4B4180),
    strongLine = Color(0xFF3A3466),
    softText = Color(0xFFE0DCF5),
    holiday = Color(0xFFEF4444),
)

private val LightPalette = HansharPalette(
    screenBg = Color(0xFFF6F4FB),
    cardBg = Color(0xFFFFFFFF),
    fieldBg = Color(0xFFF0ECF8),
    line = Color(0xFFE3DEEF),
    muted = Color(0xFF6B6683),
    textMain = Color(0xFF1C1A38),
    pink = Color(0xFFDB2777),
    onPink = Color(0xFFFFFFFF),
    green = Color(0xFF047857),
    amber = Color(0xFFB45309),
    orange = Color(0xFFC2410C),
    red = Color(0xFFDC2626),
    syncBorder = Color(0xFF5B4FA0),
    heroBg = Color(0xFF5D2A9F),
    heroText = Color(0xFFFFFFFF),
    heroLabel = Color(0xFFE9D5FF),
    heroTime = Color(0xFFF5D0FE),
    nextRowBg = Color(0xFFFCE7F3),
    rowText = Color(0xFF4B4766),
    rowIcon = Color(0xFF6B6683),
    violet = Color(0xFF7C3AED),
    cyan = Color(0xFF0891B2),
    blue = Color(0xFF2563EB),
    unlockBg = Color(0xFFD1FAE5),
    violetSoft = Color(0xFFDDD6FE),
    strongLine = Color(0xFFCFC7E3),
    softText = Color(0xFF4B4766),
    holiday = Color(0xFFDC2626),
)

val LocalHansharPalette = staticCompositionLocalOf { DarkPalette }

// Warna dipanggil sebagai properti biasa (ScreenBg, CardBg, ...), tetapi membaca tema aktif.
val ScreenBg: Color @Composable get() = LocalHansharPalette.current.screenBg
val CardBg: Color @Composable get() = LocalHansharPalette.current.cardBg
val FieldBg: Color @Composable get() = LocalHansharPalette.current.fieldBg
val LineColor: Color @Composable get() = LocalHansharPalette.current.line
val Border: Color @Composable get() = LocalHansharPalette.current.line
val Muted: Color @Composable get() = LocalHansharPalette.current.muted
val TextMain: Color @Composable get() = LocalHansharPalette.current.textMain
val Pink: Color @Composable get() = LocalHansharPalette.current.pink
val Green: Color @Composable get() = LocalHansharPalette.current.green
val Amber: Color @Composable get() = LocalHansharPalette.current.amber
val Orange: Color @Composable get() = LocalHansharPalette.current.orange
val Red: Color @Composable get() = LocalHansharPalette.current.red
val OnPink: Color @Composable get() = LocalHansharPalette.current.onPink
val RowText: Color @Composable get() = LocalHansharPalette.current.rowText
val NextRowBg: Color @Composable get() = LocalHansharPalette.current.nextRowBg
val SyncBorder: Color @Composable get() = LocalHansharPalette.current.syncBorder
val Violet: Color @Composable get() = LocalHansharPalette.current.violet
val Cyan: Color @Composable get() = LocalHansharPalette.current.cyan
val Blue: Color @Composable get() = LocalHansharPalette.current.blue
val UnlockBg: Color @Composable get() = LocalHansharPalette.current.unlockBg
val VioletSoft: Color @Composable get() = LocalHansharPalette.current.violetSoft
val StrongLine: Color @Composable get() = LocalHansharPalette.current.strongLine
val SoftText: Color @Composable get() = LocalHansharPalette.current.softText
val Holiday: Color @Composable get() = LocalHansharPalette.current.holiday

@Composable
fun HansharTheme(dark: Boolean, content: @Composable () -> Unit) {
    val palette = if (dark) DarkPalette else LightPalette
    val scheme = if (dark) {
        darkColorScheme(
            primary = palette.pink,
            background = palette.screenBg,
            surface = palette.cardBg,
            onBackground = palette.textMain,
            onSurface = palette.textMain,
            onPrimary = palette.onPink,
            onSecondary = palette.onPink,
        )
    } else {
        lightColorScheme(
            primary = palette.pink,
            background = palette.screenBg,
            surface = palette.cardBg,
            onBackground = palette.textMain,
            onSurface = palette.textMain,
            onPrimary = palette.onPink,
            onSecondary = palette.onPink,
        )
    }
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        window.statusBarColor = palette.screenBg.toArgb()
        window.navigationBarColor = palette.screenBg.toArgb()
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }
    CompositionLocalProvider(LocalHansharPalette provides palette) {
        MaterialTheme(colorScheme = scheme) {
            CompositionLocalProvider(LocalContentColor provides palette.textMain, content = content)
        }
    }
}