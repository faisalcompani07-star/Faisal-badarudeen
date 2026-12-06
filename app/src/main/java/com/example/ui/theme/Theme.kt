package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class DiaryExtendedColors(
    val bgBase: Color,
    val bgMeshA: Color,
    val bgMeshB: Color,
    val bgMeshC: Color,
    val diaryPaper: Color,
    val diaryPaperStrong: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val inkPrimary: Color,
    val inkMuted: Color,
    val ruledLine: Color,
    val marginLine: Color,
    val accentTeal: Color,
    val ribbonColor: Color,
    val spineShadow: Color,
    val isDark: Boolean
)

val LocalDiaryColors = staticCompositionLocalOf {
    DiaryExtendedColors(
        bgBase = LightBgBase,
        bgMeshA = LightBgMeshTeal,
        bgMeshB = LightBgMeshIndigo,
        bgMeshC = LightBgMeshLavender,
        diaryPaper = LightDiaryPaper,
        diaryPaperStrong = LightDiaryPaperStrong,
        glassSurface = LightGlassSurface,
        glassBorder = LightGlassBorder,
        inkPrimary = LightInkPrimary,
        inkMuted = LightInkMuted,
        ruledLine = LightRuledLine,
        marginLine = LightMarginLine,
        accentTeal = LightAccentTeal,
        ribbonColor = LightAccentTeal,
        spineShadow = LightSpineShadow,
        isDark = false
    )
}

private val LightColorScheme = lightColorScheme(
    primary = LightAccentTeal,
    onPrimary = Color.White,
    secondary = Color(0xFF0D9488),
    onSecondary = Color.White,
    background = LightBgBase,
    onBackground = LightInkPrimary,
    surface = LightDiaryPaperStrong,
    onSurface = LightInkPrimary,
    surfaceVariant = LightGlassSurface,
    onSurfaceVariant = LightInkMuted,
    outline = LightGlassBorder
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkAccentTeal,
    onPrimary = Color.White,
    secondary = DarkAccentTealBright,
    onSecondary = Color(0xFF042F2E),
    background = DarkBgBase,
    onBackground = DarkInkPrimary,
    surface = DarkDiaryPaperStrong,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkGlassSurface,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkGlassBorder
)

@Composable
fun DinacharyamTheme(
    darkTheme: Boolean,
    isMalayalam: Boolean,
    content: @Composable () -> Unit
) {
    val extendedColors = if (darkTheme) {
        DiaryExtendedColors(
            bgBase = DarkBgBase,
            bgMeshA = DarkBgMeshTeal,
            bgMeshB = DarkBgMeshNavy,
            bgMeshC = DarkBgMeshPlum,
            diaryPaper = DarkDiaryPaper,
            diaryPaperStrong = DarkDiaryPaperStrong,
            glassSurface = DarkGlassSurface,
            glassBorder = DarkGlassBorder,
            inkPrimary = DarkInkPrimary,
            inkMuted = DarkInkMuted,
            ruledLine = DarkRuledLine,
            marginLine = DarkMarginLine,
            accentTeal = DarkAccentTealBright,
            ribbonColor = DarkAccentTeal,
            spineShadow = DarkSpineShadow,
            isDark = true
        )
    } else {
        DiaryExtendedColors(
            bgBase = LightBgBase,
            bgMeshA = LightBgMeshTeal,
            bgMeshB = LightBgMeshIndigo,
            bgMeshC = LightBgMeshLavender,
            diaryPaper = LightDiaryPaper,
            diaryPaperStrong = LightDiaryPaperStrong,
            glassSurface = LightGlassSurface,
            glassBorder = LightGlassBorder,
            inkPrimary = LightInkPrimary,
            inkMuted = LightInkMuted,
            ruledLine = LightRuledLine,
            marginLine = LightMarginLine,
            accentTeal = LightAccentTeal,
            ribbonColor = LightAccentTeal,
            spineShadow = LightSpineShadow,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalDiaryColors provides extendedColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = buildDiaryTypography(isMalayalam),
            content = content
        )
    }
}
